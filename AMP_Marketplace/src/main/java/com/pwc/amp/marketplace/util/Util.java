package com.pwc.amp.marketplace.util;

import com.fasterxml.jackson.databind.JsonNode;

public class Util {

    public static String getText(JsonNode node, String key) {
        if (node == null || !node.isObject() || !node.has(key)) {
            return null;
        }
        JsonNode valueNode = node.get(key);
        return valueNode.isValueNode() ? cleanJsonValue(valueNode.toString()) : null;
    }

    public static String cleanJsonValue(String jsonValue) {
        if (jsonValue == null) {
            return null;
        }
        if (jsonValue.startsWith("\"") && jsonValue.endsWith("\"")) {
            return jsonValue.substring(1, jsonValue.length() - 1);
        }
        return jsonValue;
    }
}
