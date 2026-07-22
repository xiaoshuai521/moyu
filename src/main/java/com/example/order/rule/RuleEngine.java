package com.example.order.rule;

import java.util.Map;

public interface RuleEngine {
    RuleMatch match(String query, Map<String,Object> hints);
}
