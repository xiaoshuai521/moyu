package com.example.order.service.impl;

import com.example.order.dto.OrderQueryRequest;
import com.example.order.dto.OrderQueryResponse;
import com.example.order.dto.NlpResult;
import com.example.order.nlp.NlpClient;
import com.example.order.repo.OrderViewRepository;
import com.example.order.rule.RuleEngine;
import com.example.order.rule.RuleMatch;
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
    private final NlpClient nlpClient;
    private final AnalyticsService analyticsService;
    private final HintValidator hintValidator;
    private final AuditService auditService;

    public OrderQueryServiceImpl(RuleEngine ruleEngine,
                                 OrderViewRepository orderViewRepo,
                                 NlpClient nlpClient,
                                 AnalyticsService analyticsService,
                                 HintValidator hintValidator,
                                 AuditService auditService) {
        this.ruleEngine = ruleEngine;
        this.orderViewRepo = orderViewRepo;
        this.nlpClient = nlpClient;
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

                // Default to aggregate/detail based on dimension
                String dim = p.getOrDefault("dimension", "revenue").toString();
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

        // 3. NLP service fallback
        var nlp = nlpClient.classifyAndExtract(request.getQuery(), request.getContext());
        audit.put("nlp", Map.of("intent", nlp.getIntent(), "confidence", nlp.getConfidence(), "slots", nlp.getSlots()));
        audit.put("route", "nlp_fallback");
        auditService.recordAudit(audit);

        if (nlp.isPreciseIntent()) {
            return orderViewRepo.executeIntentSql(nlp, request);
        }

        // 4. RAG / fallback - not implemented
        OrderQueryResponse resp = new OrderQueryResponse();
        resp.setRequestId(request.getRequestId());
        resp.setQuery(request.getQuery());
        resp.setResolvedIntent(Map.of("name", "unknown", "confidence", 0.0));
        resp.setAnswer(Map.of("text", "当前问题需要更详细的处理（RAG 未实现），已记录，稍后扩展。"));
        resp.setAudit(Map.of("executed_by", "nlp_fallback", "timestamp", Instant.now().toString()));
        return resp;
    }
}
