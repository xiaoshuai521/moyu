package com.example.order.service;

import com.example.order.dto.OrderQueryRequest;
import com.example.order.dto.OrderQueryResponse;

public interface OrderQueryService {
    OrderQueryResponse handleQuery(OrderQueryRequest request);
}
