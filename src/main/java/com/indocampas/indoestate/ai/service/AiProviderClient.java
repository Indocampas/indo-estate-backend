package com.indocampas.indoestate.ai.service;

import java.util.List;
import java.util.Map;

public interface AiProviderClient {

    Completion complete(List<Message> messages, List<ToolSpec> tools);

    record Message(String role, String content, List<ToolCall> toolCalls, String toolCallId) {

        public static Message system(String content) {
            return new Message("system", content, List.of(), null);
        }

        public static Message user(String content) {
            return new Message("user", content, List.of(), null);
        }

        public static Message assistant(String content) {
            return new Message("assistant", content, List.of(), null);
        }

        public static Message assistantToolCalls(String content, List<ToolCall> calls) {
            return new Message("assistant", content, calls, null);
        }

        public static Message tool(String toolCallId, String content) {
            return new Message("tool", content, List.of(), toolCallId);
        }
    }

    record ToolCall(String id, String name, String arguments) {
    }

    record ToolSpec(String name, String description, Map<String, Object> parameters) {
    }

    record Completion(String content, List<ToolCall> toolCalls) {

        public boolean hasToolCalls() {
            return toolCalls != null && !toolCalls.isEmpty();
        }
    }
}
