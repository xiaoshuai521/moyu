#!/bin/bash
# db/cron/refresh_mv.sh
# Simple shell script to refresh materialized views in Postgres using psql.
# Usage: ./refresh_mv.sh <DB_HOST> <DB_PORT> <DB_NAME> <DB_USER>

set -euo pipefail

DB_HOST=${1:-localhost}
DB_PORT=${2:-5432}
DB_NAME=${3:-your_db}
DB_USER=${4:-your_user}
LOG_DIR=${5:-/var/log/mv_refresh}

mkdir -p "$LOG_DIR"
TS=$(date +"%Y%m%d_%H%M%S")
LOG_FILE="$LOG_DIR/refresh_mv_${TS}.log"

PSQL="psql -h $DB_HOST -p $DB_PORT -U $DB_USER -d $DB_NAME -v ON_ERROR_STOP=1 -q -A -t"

echo "[$(date +'%Y-%m-%d %H:%M:%S')] Starting MV refresh" | tee -a "$LOG_FILE"

# Order of refresh: daily -> monthly -> uninvoiced (you can tune order)
# Use CONCURRENTLY where supported and when unique index exists
REFRESH_CMD() {
  local sql=$1
  echo "---- Refreshing: $sql" | tee -a "$LOG_FILE"
  $PSQL -c "$sql" 2>&1 | tee -a "$LOG_FILE"
}

# Refresh daily (concurrent)
REFRESH_CMD "REFRESH MATERIALIZED VIEW CONCURRENTLY mv_vogs_daily;"
# Refresh monthly (concurrent)
REFRESH_CMD "REFRESH MATERIALIZED VIEW CONCURRENTLY mv_vogs_monthly;"
# Refresh uninvoiced shipped (concurrent)
REFRESH_CMD "REFRESH MATERIALIZED VIEW CONCURRENTLY mv_uninvoiced_shipped_daily;"

echo "[$(date +'%Y-%m-%d %H:%M:%S')] MV refresh completed" | tee -a "$LOG_FILE"

exit 0
