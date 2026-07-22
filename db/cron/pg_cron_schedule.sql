-- db/cron/pg_cron_schedule.sql
-- Example pg_cron job schedules to refresh materialized views.
-- Requires the pg_cron extension installed and configured in Postgres.

-- Refresh mv_vogs_daily every hour at minute 5
SELECT cron.schedule('refresh_mv_vogs_daily', '5 * * * *', $$REFRESH MATERIALIZED VIEW CONCURRENTLY mv_vogs_daily$$);

-- Refresh mv_uninvoiced_shipped_daily every 15 minutes
SELECT cron.schedule('refresh_mv_uninvoiced_shipped', '*/15 * * * *', $$REFRESH MATERIALIZED VIEW CONCURRENTLY mv_uninvoiced_shipped_daily$$);

-- Refresh mv_vogs_monthly daily at 03:10
SELECT cron.schedule('refresh_mv_vogs_monthly', '10 3 * * *', $$REFRESH MATERIALIZED VIEW CONCURRENTLY mv_vogs_monthly$$);

-- To remove a job:
-- SELECT cron.unschedule(job_id);
