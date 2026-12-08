package com.indocampas.indoestate.ai.dto;

import java.util.List;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

public final class AiRichContent {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private AiRichContent() {
    }

    public static String write(List<PropertyCardView> properties, List<ActionView> actions) {
        if ((properties == null || properties.isEmpty()) && (actions == null || actions.isEmpty())) {
            return null;
        }
        try {
            ObjectNode root = MAPPER.createObjectNode();
            root.set("properties", MAPPER.valueToTree(properties == null ? List.of() : properties));
            root.set("actions", MAPPER.valueToTree(actions == null ? List.of() : actions));
            return MAPPER.writeValueAsString(root);
        } catch (Exception e) {
            return null;
        }
    }

    public static List<PropertyCardView> properties(String json) {
        return read(json, "properties", new TypeReference<List<PropertyCardView>>() {
        });
    }

    public static List<ActionView> actions(String json) {
        return read(json, "actions", new TypeReference<List<ActionView>>() {
        });
    }

    private static <T> List<T> read(String json, String field, TypeReference<List<T>> type) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            JsonNode node = MAPPER.readTree(json).get(field);
            if (node == null || !node.isArray()) {
                return List.of();
            }
            return MAPPER.readerFor(type).readValue(node);
        } catch (Exception e) {
            return List.of();
        }
    }
}
