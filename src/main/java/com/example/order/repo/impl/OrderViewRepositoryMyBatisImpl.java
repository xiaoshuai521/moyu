package com.example.order.repo.impl;

import com.example.order.dto.*;
import com.example.order.mapper.OrderViewMapper;
import com.example.order.repo.OrderViewRepository;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.stream.Collectors;

@Repository
public class OrderViewRepositoryMyBatisImpl implements OrderViewRepository {

    private final OrderViewMapper mapper;

    public OrderViewRepositoryMyBatisImpl(OrderViewMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public OrderQueryResponse executeTemplate(String templateName, Map<String, Object> params, OrderQueryRequest req) {
        if ("sql/order_by_order_oid.sql".equals(templateName)) {
            String orderOid = Objects.toString(params.get("order_oid"), null);
            Integer limit = (Integer) params.getOrDefault("limit", 200);
            List<Map<String,Object>> rows = mapper.findByOrderOid(orderOid, limit);
            OrderQueryResponse resp = new OrderQueryResponse();
            resp.setRequestId(req.getRequestId());
            resp.setQuery(req.getQuery());
            resp.setData(Map.of("rows", rows));
            List<Evidence> ev = rows.stream().limit(3).map(r -> {
                String id = String.format("order:%s:goods:%s", r.getOrDefault("order_id",""), r.getOrDefault("order_goods_id",""));
                String snippet = String.format("oid:%s, goods:%s, num:%s, out_num:%s", r.getOrDefault("order_oid",""),
                        r.getOrDefault("goods_name",""), r.getOrDefault("num",""), r.getOrDefault("out_num",""));
                String link = "/erp/order/" + r.getOrDefault("order_id","");
                return new Evidence(id, "order_row", snippet, link, 1.0);
            }).collect(Collectors.toList());
            resp.setEvidence(ev);
            resp.setGeneratedSql(Map.of("sql", "SELECT * FROM view_order_goods_statistic ...", "executable", true));
            resp.setAudit(Map.of("executed_by", "sql", "timestamp", new Date().toString()));
            resp.setConfidence(0.98);
            Map<String,Object> answer = Map.of("text", String.format("查询到 %d 行结果（示例 %d 行）", rows.size(), ev.size()), "format", req.getResponseFormat());
            resp.setAnswer(answer);
            return resp;
        }
        throw new UnsupportedOperationException("template not handled: " + templateName);
    }

    @Override
    public OrderQueryResponse executeIntentSql(NlpResult nlp, OrderQueryRequest req) {
        Map<String,Object> params = nlp.getSlots() == null ? new HashMap<>() : nlp.getSlots();
        return executeTemplate("sql/order_by_order_oid.sql", params, req);
    }
}
