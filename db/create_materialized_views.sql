-- db/create_materialized_views.sql
-- Materialized views and indexes to accelerate reporting queries derived from view_order_goods_statistic
-- Postgres

-- Daily-level materialized view (used to roll up into months or support near-real-time aggregates)
CREATE MATERIALIZED VIEW IF NOT EXISTS mv_vogs_daily AS
SELECT
  date_trunc('day', order_time)::date AS day,
  customer_manager_id,
  customer_manager_name,
  dealer_id,
  dealer_name,
  goods_id,
  goods_name,
  SUM(COALESCE(net_sale_amount,0)) AS day_revenue,
  SUM(COALESCE(num,0)) AS day_order_qty,
  SUM(COALESCE(out_num,0)) AS day_out_qty,
  SUM(COALESCE(invoice_amount,0)) AS day_invoiced_amount,
  SUM(COALESCE(invoice_count,0)) AS day_invoiced_count
FROM view_order_goods_statistic
GROUP BY day, customer_manager_id, customer_manager_name, dealer_id, dealer_name, goods_id, goods_name;

-- Unique index to support REFRESH MATERIALIZED VIEW CONCURRENTLY
CREATE UNIQUE INDEX IF NOT EXISTS mv_vogs_daily_uq ON mv_vogs_daily (day, customer_manager_id, dealer_id, goods_id);

-- Auxiliary indexes
CREATE INDEX IF NOT EXISTS idx_mv_vogs_daily_day ON mv_vogs_daily(day);
CREATE INDEX IF NOT EXISTS idx_mv_vogs_daily_sales ON mv_vogs_daily(customer_manager_id, day);
CREATE INDEX IF NOT EXISTS idx_mv_vogs_daily_dealer ON mv_vogs_daily(dealer_id, day);
CREATE INDEX IF NOT EXISTS idx_mv_vogs_daily_goods ON mv_vogs_daily(goods_id, day);

-- Monthly-level materialized view (direct monthly aggregation)
CREATE MATERIALIZED VIEW IF NOT EXISTS mv_vogs_monthly AS
SELECT
  to_char(date_trunc('month', order_time),'YYYY-MM') AS month,
  customer_manager_id,
  customer_manager_name,
  dealer_id,
  dealer_name,
  SUM(COALESCE(net_sale_amount,0)) AS month_revenue,
  SUM(COALESCE(num,0)) AS month_order_qty,
  SUM(COALESCE(out_num,0)) AS month_out_qty
FROM view_order_goods_statistic
GROUP BY month, customer_manager_id, customer_manager_name, dealer_id, dealer_name;

CREATE UNIQUE INDEX IF NOT EXISTS mv_vogs_monthly_uq ON mv_vogs_monthly (month, customer_manager_id, dealer_id);
CREATE INDEX IF NOT EXISTS idx_mv_vogs_monthly_month ON mv_vogs_monthly(month);
CREATE INDEX IF NOT EXISTS idx_mv_vogs_monthly_sales ON mv_vogs_monthly(customer_manager_id, month);

-- Optional: materialized view for uninvoiced shipped orders (daily snapshot)
CREATE MATERIALIZED VIEW IF NOT EXISTS mv_uninvoiced_shipped_daily AS
SELECT
  date_trunc('day', order_time)::date AS day,
  order_id,
  order_oid,
  dealer_id,
  dealer_name,
  customer_manager_id,
  customer_manager_name,
  SUM(COALESCE(out_num,0)) AS shipped_qty,
  SUM(COALESCE(out_amount,0)) AS shipped_amount,
  SUM(COALESCE(invoice_count,0)) AS invoice_count,
  SUM(COALESCE(invoice_amount,0)) AS invoice_amount,
  MAX(order_time) AS last_order_time
FROM view_order_goods_statistic v
WHERE (COALESCE(v.out_num,0) > 0 OR v.goods_status IN (3,4) OR v.status IN (4,5))
  AND (COALESCE(v.invoice_count,0) = 0 OR COALESCE(v.invoice_amount,0) = 0)
GROUP BY day, order_id, order_oid, dealer_id, dealer_name, customer_manager_id, customer_manager_name;

CREATE UNIQUE INDEX IF NOT EXISTS mv_uninvoiced_shipped_daily_uq ON mv_uninvoiced_shipped_daily (day, order_id);
CREATE INDEX IF NOT EXISTS idx_mv_uninvoiced_shipped_day ON mv_uninvoiced_shipped_daily(day);
CREATE INDEX IF NOT EXISTS idx_mv_uninvoiced_shipped_sales ON mv_uninvoiced_shipped_daily(customer_manager_id, day);

-- Notes:
-- 1) Refresh strategy: use REFRESH MATERIALIZED VIEW CONCURRENTLY mv_vogs_daily (requires unique index)
-- 2) Schedule daily/ hourly refresh depending on timeliness requirements (pg_cron or external cron)
