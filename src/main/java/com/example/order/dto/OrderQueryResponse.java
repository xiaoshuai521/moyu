package com.example.order.dto;

import java.util.List;
import java.util.Map;

public class OrderQueryResponse {
    private String requestId;
    private String query;
    private Map<String,Object> resolvedIntent;
    private Map<String,Object> slots;
    private Map<String,Object> answer;
    private Map<String,Object> data;
    private List<Evidence> evidence;
    private Map<String,Object> generatedSql;
    private double confidence;
    private Map<String,Object> audit;
    private Map<String,Object> debugTrace;

    // getters/setters (omitted for brevity)
    public String getRequestId(){return requestId;} public void setRequestId(String v){requestId=v;}
    public String getQuery(){return query;} public void setQuery(String v){query=v;}
    public Map<String,Object> getResolvedIntent(){return resolvedIntent;} public void setResolvedIntent(Map<String,Object> v){resolvedIntent=v;}
    public Map<String,Object> getSlots(){return slots;} public void setSlots(Map<String,Object> v){slots=v;}
    public Map<String,Object> getAnswer(){return answer;} public void setAnswer(Map<String,Object> v){answer=v;}
    public Map<String,Object> getData(){return data;} public void setData(Map<String,Object> v){data=v;}
    public List<Evidence> getEvidence(){return evidence;} public void setEvidence(List<Evidence> v){evidence=v;}
    public Map<String,Object> getGeneratedSql(){return generatedSql;} public void setGeneratedSql(Map<String,Object> v){generatedSql=v;}
    public double getConfidence(){return confidence;} public void setConfidence(double v){confidence=v;}
    public Map<String,Object> getAudit(){return audit;} public void setAudit(Map<String,Object> v){audit=v;}
    public Map<String,Object> getDebugTrace(){return debugTrace;} public void setDebugTrace(Map<String,Object> v){debugTrace=v;}
}
