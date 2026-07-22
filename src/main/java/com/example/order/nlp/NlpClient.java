package com.example.order.nlp;

import com.example.order.dto.NlpResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Simple client interface to an NLP microservice.
 * TODO: implement actual HTTP call to Python FastAPI or other service.
 */
@Component
public class NlpClient {
    public NlpResult classifyAndExtract(String text, List<Map<String,Object>> context) {
        NlpResult r = new NlpResult();
        r.setIntent("unknown");
        r.setConfidence(0.0);
        return r;
    }
}
