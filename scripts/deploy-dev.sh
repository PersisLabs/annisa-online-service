#!/usr/bin/env bash
# Forced command kunci SSH deploy CI di server dev (~/.ssh/authorized_keys):
#   command="/home/deployer/annisa-service/deploy-dev.sh",no-port-forwarding,no-X11-forwarding,no-agent-forwarding,no-pty ssh-ed25519 ...
# Menerima "<nomor-run>" sebagai perintah dan env aplikasi (baris KEY=VALUE) lewat stdin dari GitHub Actions.
# Secrets & variabel disimpan di GitHub environment "dev", TIDAK di .env server: env hanya ditulis sementara ke
# /dev/shm (RAM), dipakai docker compose untuk membuat container, lalu dihapus saat skrip selesai.
# Alur: tarik image annisa-online-service:<nomor-run> dari Amazon ECR Jakarta, backup database, docker compose up -d,
# tunggu /actuator/health = 200, dan kembali ke image sebelumnya bila tidak sehat
# (migrasi Flyway TIDAK dibatalkan; pulihkan dari backup bila perlu).
set -Eeuo pipefail

APP_DIR="$(cd "$(dirname "$0")" && pwd)"
AWS_REGION="ap-southeast-3"
ECR_REPOSITORY="annisa-online-service"
HEALTH_URL="http://localhost:8098/actuator/health"
HEALTH_TIMEOUT=240
KEEP_IMAGES=5
KEEP_BACKUPS=10
WAJIB=(APP_NAME DB_HOST DB_PORT DB_NAME DB_USERNAME DB_PASSWORD JWT_SECRET)

read -r TAG extra <<<"${SSH_ORIGINAL_COMMAND:-${1:-}}"
if [[ -n "${extra:-}" || ! "${TAG:-}" =~ ^[0-9]{1,9}$ ]]; then
  echo "Perintah ditolak. Format: <nomor-run>, env aplikasi lewat stdin" >&2
  exit 2
fi
if [[ -t 0 ]]; then
  echo "Env aplikasi wajib dikirim lewat stdin (dijalankan dari GitHub Actions)." >&2
  exit 2
fi

cd "$APP_DIR"
log() { printf '%s %s\n' "$(date -Is)" "$*" | tee -a deploy.log >&2; }

exec 9>.deploy.lock
flock -w 600 9 || { echo "Deploy lain masih berjalan." >&2; exit 3; }
trap '' HUP

umask 077
ENV_FILE="$(mktemp -p /dev/shm annisa-service-env.XXXXXX)"
MYCNF="$(mktemp -p /dev/shm annisa-service-my.XXXXXX)"
trap 'rm -f "$ENV_FILE" "$MYCNF"' EXIT
tr -d '\r' >"$ENV_FILE"
env_get() { sed -n "s/^$1=//p" "$ENV_FILE" | tail -1; }
for k in "${WAJIB[@]}"; do
  [[ -n "$(env_get "$k")" ]] || { echo "Env $k tidak dikirim dari GitHub Actions (environment dev)." >&2; exit 4; }
done
APP_NAME="$(env_get APP_NAME)"
DB_NAME="$(env_get DB_NAME)"
printf '[client]\nhost=%s\nport=%s\nuser=%s\npassword=%s\n' \
  "$(env_get DB_HOST)" "$(env_get DB_PORT)" "$(env_get DB_USERNAME)" "$(env_get DB_PASSWORD)" >"$MYCNF"

# Profil AWS CLI "persislabs" bila tersedia di server; selain itu kredensial default.
if grep -qx persislabs <<<"$(aws configure list-profiles 2>/dev/null)"; then export AWS_PROFILE=persislabs; fi
ACCOUNT="$(aws sts get-caller-identity --query Account --output text)"
REGISTRY="$ACCOUNT.dkr.ecr.$AWS_REGION.amazonaws.com"
IMAGE_REPO="$REGISTRY/$ECR_REPOSITORY"
aws ecr get-login-password --region "$AWS_REGION" | docker login --username AWS --password-stdin "$REGISTRY" >/dev/null

PREV_IMAGE="$(docker inspect -f '{{.Config.Image}}' "$APP_NAME" 2>/dev/null || true)"
log "mulai $ECR_REPOSITORY:$TAG (sebelumnya ${PREV_IMAGE:-belum ada})"
docker pull -q "$IMAGE_REPO:$TAG" >/dev/null

TS="$(date +%Y%m%d%H%M%S)"
mkdir -p backup && chmod 700 backup
BACKUP="backup/$DB_NAME-$TS-pre-$TAG.sql.gz"
mysqldump --defaults-extra-file="$MYCNF" --single-transaction --routines --triggers --no-tablespaces "$DB_NAME" | gzip >"$BACKUP"
chmod 600 "$BACKUP"
log "backup DB $BACKUP"

export APP_ENV_FILE="$ENV_FILE"
compose() { docker compose --env-file "$ENV_FILE" "$@"; }
jalankan() {
  export REPOSITORY_ECR_URL="${1%:*}" TAG_NUMBER="${1##*:}"
  compose up -d >/dev/null 2>&1
}
wait_healthy() {
  local deadline=$((SECONDS + HEALTH_TIMEOUT))
  sleep 10
  while ((SECONDS < deadline)); do
    [[ "$(curl -s -o /dev/null -m 5 -w '%{http_code}' "$HEALTH_URL")" == 200 ]] && return 0
    sleep 5
  done
  return 1
}

jalankan "$IMAGE_REPO:$TAG"
if wait_healthy; then
  log "SUKSES $ECR_REPOSITORY:$TAG sehat"
else
  compose logs --no-color --tail 60 2>&1 | grep -v 'DB: ' | tail -40 >&2 || true
  if [[ -n "$PREV_IMAGE" ]]; then
    log "GAGAL $ECR_REPOSITORY:$TAG tidak sehat dalam ${HEALTH_TIMEOUT}s, kembali ke $PREV_IMAGE"
    jalankan "$PREV_IMAGE"
    if wait_healthy; then log "ROLLBACK sehat"; else log "ROLLBACK juga tidak sehat, perlu dicek manual"; fi
  else
    log "GAGAL $ECR_REPOSITORY:$TAG tidak sehat dan belum ada versi sebelumnya"
  fi
  exit 1
fi

# Simpan beberapa image dan backup DB terakhir
docker images "$IMAGE_REPO" --format '{{.Tag}}' | grep -E '^[0-9]+$' | sort -rn | tail -n +$((KEEP_IMAGES + 1)) |
  while read -r old; do [[ "$old" == "$TAG" ]] || docker rmi "$IMAGE_REPO:$old" >/dev/null 2>&1 || true; done
find backup -name '*.sql.gz' -printf '%T@ %p\n' | sort -rn | tail -n +$((KEEP_BACKUPS + 1)) | cut -d' ' -f2- | xargs -r rm -f
echo "$ECR_REPOSITORY:$TAG berjalan"
