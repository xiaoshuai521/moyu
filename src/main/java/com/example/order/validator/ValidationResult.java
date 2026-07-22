package com.example.order.validator;

import java.util.Map;

public class ValidationResult {
    private boolean accepted;
    private Map<String,Object> sanitizedParams;
    private String reason;
    private double confidence;

    public boolean isAccepted() { return accepted; }
    public void setAccepted(boolean accepted) { this.accepted = accepted; }
    public Map<String,Object> getSanitizedParams() { return sanitizedParams; }
    public void setSanitizedParams(Map<String,Object> sanitizedParams) { this.sanitizedParams = sanitizedParams; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }
}
