package com.example.order.service.impl;

import com.example.order.dto.OrderQueryRequest;
import com.example.order.dto.OrderQueryResponse;
import com.example.order.rule.RuleEngine;
import com.example.order.rule.RuleMatch;
import com.example.order.repo.OrderViewRepository;
import com.example.order.service.AnalyticsService;
import com.example.order.service.AuditService;
import com.example.order.service.OrderQueryService;
import com.example.order.validator.HintValidator;
import com.example.order.validator.ValidationResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Service
public class OrderQueryServiceImpl implements OrderQueryService {

    private final RuleEngine ruleEngine;
    private final OrderViewRepository orderViewRepo;
    private final AnalyticsService analyticsService;
    private final HintValidator hintValidator;
    private final AuditService auditService;

    public OrderQueryServiceImpl(RuleEngine ruleEngine,
                                 OrderViewRepository orderViewRepo,
                                 AnalyticsService analyticsService,
                                 HintValidator hintValidator,
                                 AuditService auditService) {
        this.ruleEngine = ruleEngine;
        this.orderViewRepo = orderViewRepo;
        this.analyticsService = analyticsService;
        this.hintValidator = hintValidator;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public OrderQueryResponse handleQuery(OrderQueryRequest request) {
        Map<String,Object> hints = request.getHints();
        Map<String,Object> audit = new HashMap<>();
        audit.put("requestId", request.getRequestId());
        audit.put("query", request.getQuery());
        audit.put("receivedHints", hints);
        audit.put("timestamp", Instant.now().toString());

        // 1. If hints from OpenClaw are present, validate & possibly accept them first
        if (hints != null && !hints.isEmpty()) {
            ValidationResult vr = hintValidator.validate(hints);
            audit.put("hints_validation", Map.of("accepted", vr.isAccepted(), "reason", vr.getReason(), "confidence", vr.getConfidence()));
            if (vr.isAccepted()) {
                // Use sanitized params to route
                Map<String,Object> p = vr.getSanitizedParams();
                // If orderId present do direct template lookup (exact order)
                if (p.get("orderId") != null) {
                    // execute order_by_order_oid template
                    audit.put("route", "hints_order_direct");
                    auditService.recordAudit(audit);
                    return orderViewRepo.executeTemplate("sql/order_by_order_oid.sql", Map.of("order_oid", p.get("orderId"), "limit", p.getOrDefault("limit",200)), request);
                }

                // If subDimension present -> ranking
                if (p.get("subDimension") != null) {
                    audit.put("route", "hints_ranking");
                    auditService.recordAudit(audit);
                    return analyticsService.ranking(request);
                }

                // Map specific custom dimensions to analytics methods
                String dim = p.getOrDefault("dimension", "revenue").toString();
                if ("uninvoiced_shipments".equals(dim)) {
                    audit.put("route", "hints_uninvoiced_shipped");
                    auditService.recordAudit(audit);
                    return analyticsService.uninvoicedShipped(request);
                }
                if ("sales_by_month".equals(dim)) {
                    audit.put("route", "hints_sales_by_month");
                    auditService.recordAudit(audit);
                    return analyticsService.salesByMonth(request);
                }

                // Default to aggregate/detail based on dimension
                audit.put("route", "hints_aggregate_or_detail");
                auditService.recordAudit(audit);
                if ("summary".equals(dim)) {
                    return analyticsService.aggregate(request);
                } else {
                    return analyticsService.aggregate(request);
                }
            } else {
                audit.put("route", "hints_rejected");
                auditService.recordAudit(audit);
                // fallthrough to normal flow
            }
        }

        // 2. Rule engine (fast path)
        RuleMatch match = ruleEngine.match(request.getQuery(), request.getHints());
        if (match.isMatched()) {
            audit.put("route", "rule_engine");
            auditService.recordAudit(audit);
            return orderViewRepo.executeTemplate(match.getTemplateName(), match.getParams(), request);
        }

        // 3. NLP removed: fallback to ask user for clarification / unknown
        OrderQueryResponse resp = new OrderQueryResponse();
        resp.setRequestId(request.getRequestId());
        resp.setQuery(request.getQuery());
        resp.setResolvedIntent(Map.of("name", "unknown", "confidence", 0.0));
        resp.setAnswer(Map.of("text", "未能匹配到已知规则或提示。请提供更多条件（时间范围 / 客户 / 销售姓名 / 维度），或明确您是要查看排名/汇总/明细。"));
        resp.setAudit(Map.of("executed_by", "no_match_needs_clarification", "timestamp", Instant.now().toString()));
        return resp;
    }
}
