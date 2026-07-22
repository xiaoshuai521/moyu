package com.example.order.dto;

import java.util.Map;

public class NlpResult {
    private String intent;
    private double confidence;
    private Map<String,Object> slots;

    public String getIntent(){return intent;} public void setIntent(String v){intent=v;}
    public double getConfidence(){return confidence;} public void setConfidence(double v){confidence=v;}
    public Map<String,Object> getSlots(){return slots;} public void setSlots(Map<String,Object> v){slots=v;}
    public boolean isPreciseIntent(){ return confidence >= 0.6; }
}
