#!/usr/bin/env bash
# Forced command kunci SSH deploy CI di server dev (~/.ssh/authorized_keys):
#   command="/home/deployer/annisa-service/deploy-dev.sh",no-port-forwarding,no-X11-forwarding,no-agent-forwarding,no-pty ssh-ed25519 ...
# Hanya menerima "<nomor-run>": menarik image annisa-online-service:<nomor-run> dari Amazon ECR Jakarta,
# membackup database, mengganti TAG_NUMBER di .env, docker compose up -d, menunggu /actuator/health = 200,
# dan kembali ke image sebelumnya bila tidak sehat (migrasi Flyway TIDAK dibatalkan; pulihkan dari backup bila perlu).
set -Eeuo pipefail

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
AWS_REGION="ap-southeast-3"
ECR_REPOSITORY="annisa-online-service"
HEALTH_URL="http://localhost:8098/actuator/health"
HEALTH_TIMEOUT=240
KEEP_IMAGES=5
KEEP_BACKUPS=10

read -r TAG extra <<<"${SSH_ORIGINAL_COMMAND:-${1:-}}"
if [[ -n "${extra:-}" || ! "${TAG:-}" =~ ^[0-9]{1,9}$ ]]; then
  echo "Perintah ditolak. Format: <nomor-run>" >&2
  exit 2
fi

cd "$APP_DIR"
log() { printf '%s %s\n' "$(date -Is)" "$*" | tee -a deploy.log >&2; }

exec 9>.deploy.lock
flock -w 600 9 || { echo "Deploy lain masih berjalan." >&2; exit 3; }
trap '' HUP

# Profil AWS CLI "persislabs" bila tersedia di server; selain itu kredensial default.
if grep -qx persislabs <<<"$(aws configure list-profiles 2>/dev/null)"; then export AWS_PROFILE=persislabs; fi
ACCOUNT="$(aws sts get-caller-identity --query Account --output text)"
REGISTRY="$ACCOUNT.dkr.ecr.$AWS_REGION.amazonaws.com"
IMAGE_REPO="$REGISTRY/$ECR_REPOSITORY"
aws ecr get-login-password --region "$AWS_REGION" | docker login --username AWS --password-stdin "$REGISTRY" >/dev/null

PREV_REPO="$(sed -n 's/^REPOSITORY_ECR_URL=//p' .env)"
PREV_TAG="$(sed -n 's/^TAG_NUMBER=//p' .env)"
log "mulai $ECR_REPOSITORY:$TAG (sebelumnya $PREV_REPO:$PREV_TAG)"
docker pull -q "$IMAGE_REPO:$TAG" >/dev/null

TS="$(date +%Y%m%d%H%M%S)"
DB_NAME="$(sed -n 's/^DB_NAME=//p' .env)"
mkdir -p backup && chmod 700 backup
BACKUP="backup/$DB_NAME-$TS-pre-$TAG.sql.gz"
mysqldump --single-transaction --routines --triggers --no-tablespaces "$DB_NAME" | gzip >"$BACKUP"
chmod 600 "$BACKUP"
log "backup DB $BACKUP"

wait_healthy() {
  local deadline=$((SECONDS + HEALTH_TIMEOUT))
  sleep 10
  while ((SECONDS < deadline)); do
    [[ "$(curl -s -o /dev/null -m 5 -w '%{http_code}' "$HEALTH_URL")" == 200 ]] && return 0
    sleep 5
  done
  return 1
}

cp -p .env ".env.bak-$TS"
sed -i -E "s#^REPOSITORY_ECR_URL=.*#REPOSITORY_ECR_URL=$IMAGE_REPO#; s#^TAG_NUMBER=.*#TAG_NUMBER=$TAG#" .env
docker compose up -d >/dev/null 2>&1
if wait_healthy; then
  log "SUKSES $ECR_REPOSITORY:$TAG sehat"
else
  log "GAGAL $ECR_REPOSITORY:$TAG tidak sehat dalam ${HEALTH_TIMEOUT}s, kembali ke $PREV_REPO:$PREV_TAG"
  docker compose logs --no-color --tail 60 2>&1 | grep -v 'DB: ' | tail -40 >&2 || true
  cp -p ".env.bak-$TS" .env
  docker compose up -d >/dev/null 2>&1
  if wait_healthy; then log "ROLLBACK sehat"; else log "ROLLBACK juga tidak sehat, perlu dicek manual"; fi
  exit 1
fi

# Simpan beberapa image, backup DB dan .env terakhir
docker images "$IMAGE_REPO" --format '{{.Tag}}' | grep -E '^[0-9]+$' | sort -rn | tail -n +$((KEEP_IMAGES + 1)) |
  while read -r old; do [[ "$old" == "$TAG" ]] || docker rmi "$IMAGE_REPO:$old" >/dev/null 2>&1 || true; done
find backup -name '*.sql.gz' -printf '%T@ %p\n' | sort -rn | tail -n +$((KEEP_BACKUPS + 1)) | cut -d' ' -f2- | xargs -r rm -f
find . -maxdepth 1 -name '.env.bak-*' -printf '%T@ %p\n' | sort -rn | tail -n +$((KEEP_BACKUPS + 1)) | cut -d' ' -f2- | xargs -r rm -f
echo "$ECR_REPOSITORY:$TAG berjalan"
