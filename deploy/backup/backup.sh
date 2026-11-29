#!/bin/bash
# Backup do MySQL (serviço financialbank-backup do compose.coolify.yml).
#  - Todo dia, na hora BACKUP_HOUR (horário do servidor), grava /backups/financialbank-AAAA-MM-DD_HHMM.sql.gz
#  - Apaga os backups com mais de BACKUP_KEEP_DAYS dias.
#  - "backup.sh agora" faz um backup na hora e sai (para usar antes de uma atualização).
#
# A senha vai pela variável MYSQL_PWD, não pela linha de comando (que aparece no "ps").
set -euo pipefail
umask 077

DB_HOST="${BACKUP_DB_HOST:-mysql}"
HOUR="${BACKUP_HOUR:-3}"
KEEP="${BACKUP_KEEP_DAYS:-14}"
export MYSQL_PWD="$CHAVE_SQL_PASSWORD"

dump() {
  local file
  file="/backups/financialbank-$(date +%Y-%m-%d_%H%M).sql.gz"
  # --single-transaction: cópia consistente sem travar as tabelas (InnoDB).
  if mysqldump -h "$DB_HOST" -u "$CHAVE_SQL_USER" --single-transaction --no-tablespaces "$CHAVE_SQL_DB" \
      | gzip > "$file.tmp"; then
    mv "$file.tmp" "$file"
    echo "Backup gravado: $file ($(du -h "$file" | cut -f1))"
  else
    rm -f "$file.tmp"
    echo "Backup FALHOU" >&2
    return 1
  fi
  find /backups -name 'financialbank-*.sql.gz' -mtime +"$KEEP" -delete
}

if [ "${1:-}" = "agora" ]; then
  dump
  exit
fi

echo "Backup diário às ${HOUR}h, guardando ${KEEP} dias."
while true; do
  now=$(date +%s)
  next=$(date -d "today ${HOUR}:00" +%s)
  if [ "$next" -le "$now" ]; then
    next=$(date -d "tomorrow ${HOUR}:00" +%s)
  fi
  sleep $((next - now))
  dump || true
done
