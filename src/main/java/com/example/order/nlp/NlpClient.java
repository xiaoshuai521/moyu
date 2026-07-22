package com.example.order.nlp;

import com.example.order.dto.NlpResult;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * NlpClient implemented with RestTemplate calling an external NLP microservice.
 * Expects the microservice to expose POST /nlp/classify_extract
 */
@Component
public class NlpClient {
    private static final Logger log = LoggerFactory.getLogger(NlpClient.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String nlpServiceUrl;

    public NlpClient(RestTemplate restTemplate, ObjectMapper objectMapper,
                     @Value("${nlp.service.url:http://localhost:8000}") String nlpServiceUrl) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.nlpServiceUrl = nlpServiceUrl;
    }

    @SuppressWarnings("unchecked")
    public NlpResult classifyAndExtract(String text, List<Map<String,Object>> context) {
        try {
            String url = nlpServiceUrl + "/nlp/classify_extract";
            Map<String,Object> body = new HashMap<>();
            body.put("text", text);
            body.put("context", context == null ? List.of() : context);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String,Object>> req = new HttpEntity<>(body, headers);
            ResponseEntity<String> resp = restTemplate.postForEntity(url, req, String.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
                log.warn("NLP service returned non-2xx or empty body: {}", resp.getStatusCode());
                return defaultResult();
            }
            Map<String,Object> map = objectMapper.readValue(resp.getBody(), new TypeReference<>(){});
            NlpResult r = new NlpResult();
            r.setIntent(map.getOrDefault("intent", "unknown").toString());
            r.setConfidence(((Number)map.getOrDefault("confidence", 0)).doubleValue());
            Object slotsObj = map.get("slots");
            if (slotsObj instanceof Map) {
                r.setSlots((Map<String,Object>) slotsObj);
            }
            return r;
        } catch (Exception e) {
            log.error("call nlp service failed", e);
            return defaultResult();
        }
    }

    private NlpResult defaultResult(){
        NlpResult r = new NlpResult();
        r.setIntent("unknown");
        r.setConfidence(0.0);
        r.setSlots(Map.of());
        return r;
    }
}
