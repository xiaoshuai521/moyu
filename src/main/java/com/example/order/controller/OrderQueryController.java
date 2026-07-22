package com.example.order.controller;

import com.example.order.dto.OrderQueryRequest;
import com.example.order.dto.OrderQueryResponse;
import com.example.order.service.OrderQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/order")
public class OrderQueryController {

    private final OrderQueryService orderQueryService;

    public OrderQueryController(OrderQueryService orderQueryService) {
        this.orderQueryService = orderQueryService;
    }

    @PostMapping("/query")
    public ResponseEntity<OrderQueryResponse> query(@RequestBody OrderQueryRequest req) {
        OrderQueryResponse resp = orderQueryService.handleQuery(req);
        return ResponseEntity.ok(resp);
    }
}
