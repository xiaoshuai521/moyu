# README for materialized views

This directory contains SQL scripts to create materialized views and indexes that accelerate reporting and ranking queries derived from view_order_goods_statistic.

Why materialized views?
- view_order_goods_statistic is a view (virtual) and cannot be directly indexed.
- Common aggregations (monthly sales per sales person, top-k rankings, uninvoiced shipped lists) can be pre-aggregated into materialized views to improve query performance.

Files
- create_materialized_views.sql: Creates mv_vogs_daily, mv_vogs_monthly, and mv_uninvoiced_shipped_daily, plus necessary indexes.

Refresh strategy
- For near-real-time: refresh mv_vogs_daily hourly and mv_uninvoiced_shipped_daily every 15-30 minutes.
- For daily reports: refresh once per night (e.g., 02:00) using CONCURRENTLY.

Examples
- Refresh a view concurrently (recommended when you need the view to remain queryable):
  REFRESH MATERIALIZED VIEW CONCURRENTLY mv_vogs_daily;

- Manual refresh (locks the view):
  REFRESH MATERIALIZED VIEW mv_vogs_daily;

Scheduling
- pg_cron example (if installed):
  SELECT cron.schedule('refresh_mv_vogs_daily','0 * * * *', $$REFRESH MATERIALIZED VIEW CONCURRENTLY mv_vogs_daily$$);

- External cron example (server):
  */15 * * * * psql -h <host> -U <user> -d <db> -c "REFRESH MATERIALIZED VIEW CONCURRENTLY mv_uninvoiced_shipped_daily;"

