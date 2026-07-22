package com.example.order.rule;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SimpleRuleEngineImpl implements RuleEngine {

    private static final Pattern ORDER_OID_PATTERN = Pattern.compile("\\bORD[0-9A-Za-z\\-]{4,}\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern ORDER_ID_NUM_PATTERN = Pattern.compile("\\border[_\\s]?id[:=]?\\s*(\\d{4,})\\b", Pattern.CASE_INSENSITIVE);

    @Override
    public RuleMatch match(String query, Map<String,Object> hints) {
        if (query == null) return RuleMatch.noMatch();

        if (hints != null && hints.get("order_oid") != null) {
            Map<String,Object> p = new HashMap<>();
            p.put("order_oid", hints.get("order_oid"));
            p.put("limit", 200);
            return RuleMatch.of("sql/order_by_order_oid.sql", p);
        }

        Matcher m = ORDER_OID_PATTERN.matcher(query);
        if (m.find()) {
            String oid = m.group();
            Map<String,Object> p = new HashMap<>();
            p.put("order_oid", oid);
            p.put("limit", 200);
            return RuleMatch.of("sql/order_by_order_oid.sql", p);
        }

        Matcher m2 = ORDER_ID_NUM_PATTERN.matcher(query);
        if (m2.find()){
            Map<String,Object> p = new HashMap<>();
            p.put("order_id", Long.parseLong(m2.group(1)));
            p.put("limit", 200);
            return RuleMatch.of("sql/order_by_order_id.sql", p);
        }

        return RuleMatch.noMatch();
    }
}
