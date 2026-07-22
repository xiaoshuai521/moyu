package com.example.order.service.impl;

import com.example.order.dto.*;
import com.example.order.nlp.NlpClient;
import com.example.order.repo.OrderViewRepository;
import com.example.order.rule.RuleEngine;
import com.example.order.rule.RuleMatch;
import com.example.order.service.OrderQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class OrderQueryServiceImpl implements OrderQueryService {

    private final RuleEngine ruleEngine;
    private final OrderViewRepository orderViewRepo;
    private final NlpClient nlpClient;

    public OrderQueryServiceImpl(RuleEngine ruleEngine, OrderViewRepository orderViewRepo, NlpClient nlpClient) {
        this.ruleEngine = ruleEngine;
        this.orderViewRepo = orderViewRepo;
        this.nlpClient = nlpClient;
    }

    @Override
    @Transactional(readOnly = true)
    public OrderQueryResponse handleQuery(OrderQueryRequest request) {
        RuleMatch match = ruleEngine.match(request.getQuery(), request.getHints());
        if (match.isMatched()) {
            return orderViewRepo.executeTemplate(match.getTemplateName(), match.getParams(), request);
        }

        var nlp = nlpClient.classifyAndExtract(request.getQuery(), request.getContext());
        if (nlp.isPreciseIntent()) {
            return orderViewRepo.executeIntentSql(nlp, request);
        }

        OrderQueryResponse resp = new OrderQueryResponse();
        resp.setRequestId(request.getRequestId());
        resp.setQuery(request.getQuery());
        resp.setResolvedIntent(Map.of("name", "unknown", "confidence", 0.0));
        resp.setAnswer(Map.of("text", "当前问题需要更详细的处理（RAG 未实现），已记录，稍后扩展。"));
        resp.setAudit(Map.of("executed_by", "nlp_fallback", "timestamp", Instant.now().toString()));
        return resp;
    }
}
