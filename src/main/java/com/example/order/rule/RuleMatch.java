package com.example.order.rule;

import java.util.Map;

public final class RuleMatch {
    private final boolean matched;
    private final String templateName;
    private final Map<String,Object> params;

    private RuleMatch(boolean matched, String templateName, Map<String,Object> params){
        this.matched = matched; this.templateName = templateName; this.params = params;
    }

    public static RuleMatch noMatch(){ return new RuleMatch(false,null,null); }
    public static RuleMatch of(String templateName, Map<String,Object> params){
        return new RuleMatch(true, templateName, params);
    }
    public boolean isMatched(){ return matched; }
    public String getTemplateName(){ return templateName; }
    public Map<String,Object> getParams(){ return params; }
}
