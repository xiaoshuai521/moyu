package com.example.order.service;

import java.util.Map;

public interface AuditService {
    void recordAudit(Map<String,Object> audit);
}
