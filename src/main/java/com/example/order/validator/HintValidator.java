package com.example.order.validator;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public class HintValidator {

    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final Pattern ORDER_ID_PATTERN = Pattern.compile("^\\d{15}$");
    private static final Set<String> DIM_WHITELIST = new HashSet<>();
    private static final double DEFAULT_CONFIDENCE_THRESHOLD = 0.6;

    static {
        DIM_WHITELIST.add("count");
        DIM_WHITELIST.add("revenue");
        DIM_WHITELIST.add("grossProfit");
        DIM_WHITELIST.add("netProfit");
        DIM_WHITELIST.add("quantity");
        DIM_WHITELIST.add("summary");
    }

    public ValidationResult validate(Map<String, Object> hints) {
        ValidationResult r = new ValidationResult();
        r.setAccepted(false);
        Map<String, Object> sanitized = new HashMap<>();
        r.setSanitizedParams(sanitized);

        if (hints == null || hints.isEmpty()) {
            r.setReason("no_hints");
            return r;
        }

        // check source & confidence
        Object src = hints.get("_source");
        Object confObj = hints.get("_confidence");
        double confidence = 0.0;
        if (confObj instanceof Number) {
            confidence = ((Number) confObj).doubleValue();
        } else if (confObj instanceof String) {
            try { confidence = Double.parseDouble((String)confObj); } catch (Exception ignored) {}
        }
        r.setConfidence(confidence);

        // basic sanitization & validation
        // times
        String start = valueAsString(hints.get("startTime"));
        String end = valueAsString(hints.get("endTime"));
        if (start != null) {
            try { LocalDateTime.parse(start, DTF); sanitized.put("startTime", start); }
            catch (DateTimeParseException ex) { r.setReason("invalid_startTime_format"); return r; }
        }
        if (end != null) {
            try { LocalDateTime.parse(end, DTF); sanitized.put("endTime", end); }
            catch (DateTimeParseException ex) { r.setReason("invalid_endTime_format"); return r; }
        }

        // dimension
        String dimension = valueAsString(hints.get("dimension"));
        if (dimension != null) {
            if (!DIM_WHITELIST.contains(dimension)) {
                r.setReason("dimension_not_allowed");
                return r;
            }
            sanitized.put("dimension", dimension);
        }

        // subDimension
        String sub = valueAsString(hints.get("subDimension"));
        if (sub != null) {
            sanitized.put("subDimension", sub);
        }

        // orderId
        String orderId = valueAsString(hints.get("orderId"));
        if (orderId != null) {
            if (!ORDER_ID_PATTERN.matcher(orderId).matches()) {
                r.setReason("orderId_format_invalid");
                return r;
            }
            sanitized.put("orderId", orderId);
        }

        // text fields: dealerName, goodsName, salesName, userName, serviceName
        String[] textFields = new String[]{"dealerName","goodsName","salesName","userName","serviceName"};
        for (String f: textFields) {
            String val = valueAsString(hints.get(f));
            if (val != null) {
                String trimmed = val.trim();
                if (trimmed.length() > 128) trimmed = trimmed.substring(0,128);
                sanitized.put(f, trimmed);
            }
        }

        // limit/offset
        Object limitObj = hints.get("limit");
        int limit = 50;
        if (limitObj instanceof Number) limit = Math.min(1000, ((Number)limitObj).intValue());
        else if (limitObj instanceof String) { try { limit = Math.min(1000, Integer.parseInt((String)limitObj)); } catch(Exception ignore){} }
        sanitized.put("limit", limit);
        Object offsetObj = hints.get("offset");
        int offset = 0;
        if (offsetObj instanceof Number) offset = Math.max(0, ((Number)offsetObj).intValue());
        else if (offsetObj instanceof String) { try{ offset = Math.max(0, Integer.parseInt((String)offsetObj)); } catch(Exception ignore){} }
        sanitized.put("offset", offset);

        // Decision: accept if confidence high enough OR orderId present and valid
        boolean accept = false;
        if (confidence >= DEFAULT_CONFIDENCE_THRESHOLD) accept = true;
        if (sanitized.containsKey("orderId")) accept = true; // allow exact order queries even if confidence absent

        r.setAccepted(accept);
        r.setSanitizedParams(sanitized);
        if (!accept && r.getReason()==null) r.setReason("low_confidence_and_no_orderId");
        return r;
    }

    private String valueAsString(Object o) {
        return o == null ? null : o.toString();
    }
}
