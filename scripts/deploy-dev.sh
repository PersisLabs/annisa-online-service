#!/usr/bin/env bash
# Deploy annisa-online-service di server dev. Dipanggil lewat SSH forced command dari workflow "CD Dev":
#   tar -cz app.jar Dockerfile | ssh deployer@<server> <commit-sha>
# Kunci deploy di ~/.ssh/authorized_keys dibatasi ke skrip ini:
#   command="$HOME/annisa-service/deploy-dev.sh",no-port-forwarding,no-X11-forwarding,no-agent-forwarding,no-pty ssh-ed25519 ...
#
# Langkah: bangun image bertag SHA -> backup DB -> ganti TAG_NUMBER di .env -> docker compose up -d
# -> tunggu /actuator/health 200 -> bila gagal, kembali ke image sebelumnya (migrasi Flyway TIDAK dibatalkan;
# pulihkan dari backup DB bila perlu).
set -Eeuo pipefail

APP_DIR="${APP_DIR:-$HOME/annisa-service}"
IMAGE="annisa-online-service"
HEALTH_URL="${HEALTH_URL:-http://localhost:8098/actuator/health}"
HEALTH_TIMEOUT="${HEALTH_TIMEOUT:-240}"
KEEP_IMAGES=5
KEEP_BACKUPS=10

log() { printf '%s [deploy] %s\n' "$(date '+%F %T')" "$*" | tee -a "$APP_DIR/deploy.log" >&2; }

TAG="${SSH_ORIGINAL_COMMAND:-${1:-}}"
if [[ ! "$TAG" =~ ^[0-9a-f]{7,40}$ ]]; then
  echo "Argumen harus SHA commit (7-40 heksadesimal)." >&2
  exit 2
fi
TAG="${TAG:0:7}"

exec 9>"$APP_DIR/.deploy.lock"
flock -n 9 || { echo "Deploy lain sedang berjalan." >&2; exit 3; }

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

# Paket dari stdin: app.jar + Dockerfile
tar -xz -C "$WORK" -f - app.jar Dockerfile
[[ -s "$WORK/app.jar" && -s "$WORK/Dockerfile" ]] || { echo "Paket tidak lengkap." >&2; exit 4; }
unzip -tqq "$WORK/app.jar" >/dev/null || { echo "app.jar rusak." >&2; exit 4; }

# Mulai sini tetap jalan walau koneksi SSH workflow terputus.
trap '' HUP
cd "$APP_DIR"
TS="$(date +%Y%m%d%H%M%S)"
PREV_TAG="$(sed -n 's/^TAG_NUMBER=//p' .env)"
PREV_REPO="$(sed -n 's/^REPOSITORY_ECR_URL=//p' .env)"
log "mulai $TAG (sebelumnya ${PREV_REPO}:${PREV_TAG})"

docker build -q --pull --build-arg JAR_FILE=app.jar \
  --label org.opencontainers.image.revision="$TAG" \
  --label org.opencontainers.image.source=https://github.com/PersisLabs/annisa-online-service \
  -t "$IMAGE:$TAG" "$WORK" >/dev/null
log "image $IMAGE:$TAG siap"

# Backup DB sebelum migrasi Flyway (kredensial dari ~/.my.cnf)
DB_NAME="$(sed -n 's/^DB_NAME=//p' .env)"
mkdir -p backup && chmod 700 backup
mysqldump --single-transaction --routines --triggers --no-tablespaces "$DB_NAME" | gzip >"backup/$DB_NAME-$TS-pre-$TAG.sql.gz"
chmod 600 "backup/$DB_NAME-$TS-pre-$TAG.sql.gz"
log "backup DB backup/$DB_NAME-$TS-pre-$TAG.sql.gz"

set_image() {
  sed -i -E "s#^REPOSITORY_ECR_URL=.*#REPOSITORY_ECR_URL=$1#; s#^TAG_NUMBER=.*#TAG_NUMBER=$2#" .env
  docker compose up -d --remove-orphans >/dev/null 2>&1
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

cp -p .env ".env.bak-$TS"
set_image "$IMAGE" "$TAG"
if wait_healthy; then
  log "SUKSES $IMAGE:$TAG sehat"
else
  log "GAGAL $IMAGE:$TAG tidak sehat dalam ${HEALTH_TIMEOUT}s; log terakhir:"
  docker compose logs --no-color --tail 60 2>&1 | grep -vE 'DB: ' | tail -40 >&2 || true
  log "rollback ke ${PREV_REPO}:${PREV_TAG}"
  cp -p ".env.bak-$TS" .env
  docker compose up -d >/dev/null 2>&1
  if wait_healthy; then log "rollback sehat"; else log "rollback JUGA tidak sehat, perlu dicek manual"; fi
  exit 1
fi

# Bersih-bersih: simpan beberapa image, backup DB dan .env terakhir
docker images "$IMAGE" --format '{{.CreatedAt}}\t{{.Tag}}' | sort -r | awk -F'\t' -v keep="$KEEP_IMAGES" -v cur="$TAG" \
  'NR>keep && $2!=cur {print $2}' | while read -r old; do docker rmi "$IMAGE:$old" >/dev/null 2>&1 || true; done
ls -1t backup/*.sql.gz 2>/dev/null | tail -n +$((KEEP_BACKUPS + 1)) | xargs -r rm -f
ls -1t .env.bak-* 2>/dev/null | tail -n +$((KEEP_BACKUPS + 1)) | xargs -r rm -f
