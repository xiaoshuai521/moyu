package com.example.order.service.impl;

import com.example.order.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class AuditServiceImpl implements AuditService {
    private static final Logger log = LoggerFactory.getLogger(AuditServiceImpl.class);

    @Override
    public void recordAudit(Map<String, Object> audit) {
        // Simple audit implementation: log as info. In production, write to audit table or external system.
        log.info("AUDIT: {}", audit);
    }
}
