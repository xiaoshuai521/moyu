package com.example.order.service;

import com.example.order.dto.OrderQueryRequest;
import com.example.order.dto.OrderQueryResponse;

public interface AnalyticsService {
    OrderQueryResponse aggregate(OrderQueryRequest req);
    OrderQueryResponse ranking(OrderQueryRequest req);
    OrderQueryResponse detail(OrderQueryRequest req);

    // New: uninvoiced shipped list
    OrderQueryResponse uninvoicedShipped(OrderQueryRequest req);

    // New: sales by month per sales person
    OrderQueryResponse salesByMonth(OrderQueryRequest req);
}
