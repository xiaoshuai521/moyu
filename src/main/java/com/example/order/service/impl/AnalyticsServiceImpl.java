package com.example.order.service.impl;

import com.example.order.dto.OrderQueryRequest;
import com.example.order.dto.OrderQueryResponse;
import com.example.order.dto.Evidence;
import com.example.order.mapper.OrderAnalyticsMapper;
import com.example.order.service.AnalyticsService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {

    private final OrderAnalyticsMapper mapper;
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter YM  = DateTimeFormatter.ofPattern("yyyy-MM");

    public AnalyticsServiceImpl(OrderAnalyticsMapper mapper) {
        this.mapper = mapper;
    }

    private Map<String,Object> buildParams(OrderQueryRequest req) {
        Map<String,Object> params = new HashMap<>();
        // parse and default times
        String start = req.getHints() != null && req.getHints().get("startTime") != null ? req.getHints().get("startTime").toString() : null;
        String end = req.getHints() != null && req.getHints().get("endTime") != null ? req.getHints().get("endTime").toString() : null;
        String dim = req.getHints() != null && req.getHints().get("dimension") != null ? req.getHints().get("dimension").toString() : null;
        String sub = req.getHints() != null && req.getHints().get("subDimension") != null ? req.getHints().get("subDimension").toString() : null;

        if (!StringUtils.hasText(start)) start = "1900-01-01 00:00:00";
        if (!StringUtils.hasText(end)) end = "2099-12-31 23:59:59";
        params.put("startTime", start);
        params.put("endTime", end);
        params.put("dimension", dim == null ? "revenue" : dim);
        params.put("subDimension", sub);

        // pagination defaults
        params.put("limit", req.getHints() != null && req.getHints().get("limit") != null ? req.getHints().get("limit") : 50);
        params.put("offset", req.getHints() != null && req.getHints().get("offset") != null ? req.getHints().get("offset") : 0);

        // mapping names to ids if provided
        if (req.getHints() != null && req.getHints().get("dealerName") != null) {
            var d = mapper.lookupDealerByName(req.getHints().get("dealerName").toString());
            if (d != null && d.get("dealer_id") != null) params.put("dealerId", d.get("dealer_id"));
        }
        if (req.getHints() != null && req.getHints().get("goodsName") != null) {
            var g = mapper.lookupGoodsByName(req.getHints().get("goodsName").toString());
            if (g != null && g.get("goods_id") != null) params.put("goodsId", g.get("goods_id"));
        }
        if (req.getHints() != null && req.getHints().get("salesName") != null) {
            var e = mapper.lookupEmployeeByName(req.getHints().get("salesName").toString());
            if (e != null && e.get("employee_id") != null) params.put("salesId", e.get("employee_id"));
            else params.put("salesName", req.getHints().get("salesName").toString());
        }

        // pass through orderId if present
        if (req.getHints() != null && req.getHints().get("orderId") != null) {
            params.put("orderId", req.getHints().get("orderId").toString());
        }

        return params;
    }

    @Override
    public OrderQueryResponse aggregate(OrderQueryRequest req) {
        Map<String,Object> params = buildParams(req);
        var rows = mapper.aggregateByDimension(Map.of("params", params));
        OrderQueryResponse resp = new OrderQueryResponse();
        resp.setRequestId(req.getRequestId());
        resp.setQuery(req.getQuery());
        if (rows != null && !rows.isEmpty()) {
            resp.setData(Map.of("summary", rows.get(0)));
            // create evidence from top N rows by calling detail (limited)
            params.put("limit", 3);
            params.put("offset", 0);
            var details = mapper.queryOrderDetail(Map.of("params", params));
            List<Evidence> ev = details.stream().limit(3).map(r -> {
                String id = String.format("order:%s:goods:%s", r.getOrDefault("order_id",""), r.getOrDefault("order_goods_id",""));
                String snippet = String.format("oid:%s, goods:%s, num:%s, out_num:%s, net_sale_amount:%s, invoice_count:%s", r.getOrDefault("order_oid",""), r.getOrDefault("goods_name",""), r.getOrDefault("num",""), r.getOrDefault("out_num",""), r.getOrDefault("net_sale_amount",""), r.getOrDefault("invoice_count",""));
                String link = "/erp/order/" + r.getOrDefault("order_id","");
                return new Evidence(id, "order_row", snippet, link, 1.0);
            }).collect(Collectors.toList());
            resp.setEvidence(ev);
        } else {
            resp.setData(Map.of("summary", Map.of("metric_value", 0)));
            resp.setEvidence(Collections.emptyList());
        }
        resp.setAnswer(Map.of("text", "聚合完成", "format", req.getResponseFormat()));
        resp.setAudit(Map.of("executed_by", "aggregate", "timestamp", LocalDateTime.now().format(DTF)));
        return resp;
    }

    @Override
    public OrderQueryResponse ranking(OrderQueryRequest req) {
        Map<String,Object> params = buildParams(req);
        var rows = mapper.rankingBySubDimension(Map.of("params", params));
        OrderQueryResponse resp = new OrderQueryResponse();
        resp.setRequestId(req.getRequestId());
        resp.setQuery(req.getQuery());
        resp.setData(Map.of("ranking", rows));
        resp.setAnswer(Map.of("text", "排名查询完成", "format", req.getResponseFormat()));
        resp.setAudit(Map.of("executed_by", "ranking", "timestamp", LocalDateTime.now().format(DTF)));
        return resp;
    }

    @Override
    public OrderQueryResponse detail(OrderQueryRequest req) {
        Map<String,Object> params = buildParams(req);
        var rows = mapper.queryOrderDetail(Map.of("params", params));
        OrderQueryResponse resp = new OrderQueryResponse();
        resp.setRequestId(req.getRequestId());
        resp.setQuery(req.getQuery());
        resp.setData(Map.of("rows", rows));
        resp.setAnswer(Map.of("text", String.format("查询到 %d 行明细", rows.size()), "format", req.getResponseFormat()));
        resp.setAudit(Map.of("executed_by", "detail", "timestamp", LocalDateTime.now().format(DTF)));
        return resp;
    }

    @Override
    public OrderQueryResponse uninvoicedShipped(OrderQueryRequest req) {
        Map<String,Object> params = buildParams(req);
        // If user provided months, compute start/end
        if (req.getHints() != null && req.getHints().get("months") != null) {
            int months = Integer.parseInt(req.getHints().get("months").toString());
            LocalDate start = LocalDate.now().minusMonths(months-1).withDayOfMonth(1);
            LocalDate end = LocalDate.now().plusMonths(1).withDayOfMonth(1);
            String startStr = start.atStartOfDay().format(DTF);
            String endStr = end.atStartOfDay().format(DTF);
            params.put("startTime", startStr);
            params.put("endTime", endStr);
        }

        // Try MV-backed unimvoiced shipped first
        var mvRows = mapper.uninvoicedShippedFromDailyMV(Map.of("params", params));
        List<Map<String,Object>> rows = mvRows != null && !mvRows.isEmpty() ? mvRows : mapper.uninvoicedShipped(Map.of("params", params));

        OrderQueryResponse resp = new OrderQueryResponse();
        resp.setRequestId(req.getRequestId());
        resp.setQuery(req.getQuery());
        resp.setData(Map.of("rows", rows, "total", rows == null ? 0 : rows.size()));
        resp.setAnswer(Map.of("text", String.format("查询到 %d 条已出库未开票记录", rows == null ? 0 : rows.size()), "format", req.getResponseFormat()));
        resp.setAudit(Map.of("executed_by", "uninvoiced_shipped", "timestamp", LocalDateTime.now().format(DTF)));
        return resp;
    }

    @Override
    public OrderQueryResponse salesByMonth(OrderQueryRequest req) {
        Map<String,Object> params = new HashMap<>();
        int months = 3;
        if (req.getHints() != null && req.getHints().get("months") != null) {
            try { months = Integer.parseInt(req.getHints().get("months").toString()); } catch(Exception ignore){}
        }
        // compute startDate = first day of (months-1) months ago, time 00:00:00
        LocalDate start = LocalDate.now().minusMonths(months-1).withDayOfMonth(1);
        LocalDate end = LocalDate.now().plusMonths(1).withDayOfMonth(1); // exclusive
        String startStr = start.atStartOfDay().format(DTF);
        String endStr = end.atStartOfDay().format(DTF);
        params.put("startDate", startStr);
        params.put("endDate", endStr);
        // month strings for mv_vogs_monthly
        String startMonth = start.format(YM);
        String endMonth = end.minusDays(1).format(YM);
        params.put("startMonth", startMonth);
        params.put("endMonth", endMonth);

        // optional filters
        if (req.getHints() != null && req.getHints().get("dealerName") != null) {
            var d = mapper.lookupDealerByName(req.getHints().get("dealerName").toString());
            if (d != null && d.get("dealer_id") != null) params.put("dealerId", d.get("dealer_id"));
        }
        if (req.getHints() != null && req.getHints().get("goodsName") != null) {
            var g = mapper.lookupGoodsByName(req.getHints().get("goodsName").toString());
            if (g != null && g.get("goods_id") != null) params.put("goodsId", g.get("goods_id"));
        }

        // Try monthly MV first
        var mvRows = mapper.salesByMonthFromMonthlyMV(Map.of("params", params));
        List<Map<String,Object>> rows;
        if (mvRows != null && !mvRows.isEmpty()) {
            rows = mvRows;
        } else {
            // fallback to daily MV aggregation
            var mvDailyRows = mapper.salesByMonthFromDailyMV(Map.of("params", params));
            if (mvDailyRows != null && !mvDailyRows.isEmpty()) rows = mvDailyRows;
            else rows = mapper.salesByMonth(Map.of("params", params));
        }

        OrderQueryResponse resp = new OrderQueryResponse();
        resp.setRequestId(req.getRequestId());
        resp.setQuery(req.getQuery());
        resp.setData(Map.of("months", months, "rows", rows));
        resp.setAnswer(Map.of("text", String.format("返回近 %d 个月按月聚合的销售数据", months), "format", req.getResponseFormat()));
        resp.setAudit(Map.of("executed_by", "sales_by_month", "timestamp", LocalDateTime.now().format(DTF)));
        return resp;
    }
}
