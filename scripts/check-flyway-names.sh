#!/usr/bin/env bash
# Memastikan semua migrasi Flyway memakai format Vx_DDMMYYYY_HHMM__DESCRIPTION.sql
# (x = nomor urut, tanggal & jam valid, DESCRIPTION huruf besar/angka/underscore)
# dan tidak ada nomor versi + tanggal + jam yang sama.
set -euo pipefail

DIR="${1:-src/main/resources/db/migration}"
status=0
declare -A seen=()

while IFS= read -r -d '' path; do
  name="$(basename "$path")"
  if [[ ! "$name" =~ ^V([0-9]+)_([0-9]{2})([0-9]{2})([0-9]{4})_([0-9]{2})([0-9]{2})__[A-Z0-9_]+\.sql$ ]]; then
    echo "::error file=$path::Nama migrasi tidak sesuai format Vx_DDMMYYYY_HHMM__DESCRIPTION.sql: $name"
    status=1
    continue
  fi
  dd=${BASH_REMATCH[2]} mm=${BASH_REMATCH[3]} hh=${BASH_REMATCH[5]} mi=${BASH_REMATCH[6]}
  if ((10#$dd < 1 || 10#$dd > 31 || 10#$mm < 1 || 10#$mm > 12 || 10#$hh > 23 || 10#$mi > 59)); then
    echo "::error file=$path::Tanggal/jam tidak valid di nama migrasi: $name"
    status=1
  fi
  version="${name%%__*}"
  if [[ -n "${seen[$version]:-}" ]]; then
    echo "::error file=$path::Versi $version dipakai lebih dari sekali (${seen[$version]})"
    status=1
  fi
  seen[$version]="$name"
done < <(find "$DIR" -type f -name '*.sql' -print0)

if ((status == 0)); then
  echo "Semua ${#seen[@]} migrasi Flyway sesuai format Vx_DDMMYYYY_HHMM__DESCRIPTION.sql"
fi
exit $status
