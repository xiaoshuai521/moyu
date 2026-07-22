package com.example.order.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface OrderAnalyticsMapper {

    // Aggregate metric by time range and optional filters
    List<Map<String, Object>> aggregateByDimension(@Param("params") Map<String, Object> params);

    // Ranking by subDimension (sales/dealer/goods)
    List<Map<String, Object>> rankingBySubDimension(@Param("params") Map<String, Object> params);

    // Query order detail (with pagination)
    List<Map<String, Object>> queryOrderDetail(@Param("params") Map<String, Object> params);

    // Lookup helpers: map names to ids (exact or top match)
    Map<String, Object> lookupDealerByName(@Param("name") String name);
    Map<String, Object> lookupGoodsByName(@Param("name") String name);
    Map<String, Object> lookupEmployeeByName(@Param("name") String name);

    // New: Uninvoiced shipped orders
    List<Map<String, Object>> uninvoicedShipped(@Param("params") Map<String, Object> params);

    // New: Sales aggregated by month per sales person
    List<Map<String, Object>> salesByMonth(@Param("params") Map<String, Object> params);

    // New MV-backed queries
    List<Map<String, Object>> salesByMonthFromMonthlyMV(@Param("params") Map<String, Object> params);
    List<Map<String, Object>> salesByMonthFromDailyMV(@Param("params") Map<String, Object> params);

    // MV-backed uninvoiced shipped
    List<Map<String, Object>> uninvoicedShippedFromDailyMV(@Param("params") Map<String, Object> params);
}
