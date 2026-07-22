# db/cron/README.md

This directory contains example scripts and pg_cron scheduling SQL to refresh the materialized views created in ../create_materialized_views.sql.

Options

1) Use pg_cron (recommended if available)
- Install pg_cron on your Postgres instance (postgres extension). On many managed services pg_cron is provided or can be enabled.
- Run the SQL in pg_cron_schedule.sql as a superuser to schedule periodic refreshes.

Example (psql):
  psql -h <host> -U <superuser> -d <db> -f db/cron/pg_cron_schedule.sql

2) Use a server-side cron job that calls the provided refresh script (refresh_mv.sh)
- Place db/cron/refresh_mv.sh on a server that can reach the Postgres DB (e.g., bastion or app server).
- Make it executable:
    chmod +x db/cron/refresh_mv.sh
- Add a crontab entry (example):
    # Refresh daily MV every hour at minute 5
    5 * * * * /opt/db-scripts/refresh_mv.sh db-host 5432 your_db your_user >> /var/log/mv_refresh/refresh_mv.log 2>&1

- For 15-minute refresh of uninvoiced shipped:
    */15 * * * * /opt/db-scripts/refresh_mv.sh db-host 5432 your_db your_user >> /var/log/mv_refresh/refresh_mv.log 2>&1

Notes & Best Practices
- Use REFRESH MATERIALIZED VIEW CONCURRENTLY to avoid blocking reads; this requires a UNIQUE index on the materialized view (scripts in db/create_materialized_views.sql create those indexes).
- Monitor runtime and impact: refreshing large MVs can be IO/CPU heavy. Test refresh duration on staging data to pick acceptable frequency.
- If you cannot use CONCURRENTLY (older Postgres or missing unique index), consider using a maintenance window and REFRESH without CONCURRENTLY.
- Ensure the user running refresh_mv.sh has appropriate DB permissions (CONNECT + EXECUTE + SELECT on involved objects).
- Logs: the provided script writes to /var/log/mv_refresh by default; adjust LOG_DIR if needed.

Rollback
- To unschedule pg_cron jobs, use cron.unschedule(job_id) or remove entries via pg_cron UI.
- For server cron, remove the crontab entries.

