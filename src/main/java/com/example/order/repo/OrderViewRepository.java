package com.example.order.repo;

import com.example.order.dto.NlpResult;
import com.example.order.dto.OrderQueryRequest;
import com.example.order.dto.OrderQueryResponse;

import java.util.Map;

public interface OrderViewRepository {
    OrderQueryResponse executeTemplate(String templateName, Map<String,Object> params, OrderQueryRequest req);
    OrderQueryResponse executeIntentSql(NlpResult nlp, OrderQueryRequest req);
}
