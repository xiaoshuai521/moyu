-- sql/pending_shipments.sql
SELECT v.order_id, v.order_oid, v.order_goods_id, v.goods_name, v.num AS ordered_qty,
       COALESCE(v.out_num,0) AS shipped_qty,
       COALESCE(v.after_num,0) AS returned_qty,
       COALESCE(v.lock_num,0) AS locked_qty,
       (v.num - COALESCE(v.out_num,0) - COALESCE(v.after_num,0) - COALESCE(v.lock_num,0)) AS pending_qty
FROM view_order_goods_statistic v
WHERE (v.num - COALESCE(v.out_num,0) - COALESCE(v.after_num,0) - COALESCE(v.lock_num,0)) > 0
  AND v.order_time BETWEEN :date_from AND :date_to
ORDER BY pending_qty DESC
LIMIT :limit;
