-- sql/order_by_order_oid.sql
SELECT *
FROM view_order_goods_statistic v
WHERE v.order_oid = :order_oid
ORDER BY v.order_time DESC
LIMIT :limit;
