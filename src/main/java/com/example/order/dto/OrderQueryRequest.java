package com.example.order.dto;

import java.util.List;
import java.util.Map;

public class OrderQueryRequest {
    private String requestId;
    private String userId;
    private String tenantId;
    private String query;
    private Map<String, Object> hints;
    private String responseFormat = "json";
    private int maxDocs = 10;
    private boolean allowExec = false;
    private boolean debug = false;
    private List<Map<String,Object>> context;

    // getters / setters
    public String getRequestId(){ return requestId; }
    public void setRequestId(String v){ requestId=v; }
    public String getUserId(){ return userId; }
    public void setUserId(String v){ userId=v; }
    public String getTenantId(){ return tenantId; }
    public void setTenantId(String v){ tenantId=v; }
    public String getQuery(){ return query; }
    public void setQuery(String v){ query=v; }
    public Map<String,Object> getHints(){ return hints; }
    public void setHints(Map<String,Object> v){ hints=v; }
    public String getResponseFormat(){ return responseFormat; }
    public void setResponseFormat(String v){ responseFormat=v; }
    public int getMaxDocs(){ return maxDocs; }
    public void setMaxDocs(int v){ maxDocs=v; }
    public boolean isAllowExec(){ return allowExec; }
    public void setAllowExec(boolean v){ allowExec=v; }
    public boolean isDebug(){ return debug; }
    public void setDebug(boolean v){ debug=v; }
    public List<Map<String,Object>> getContext(){ return context; }
    public void setContext(List<Map<String,Object>> c){context = c; }
}
