package com.thinkkit.sysModule.sysAi.application;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.thinkkit.sysModule.sysAi.application.tools.AggregateQueryRequest;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo.ToolCallVo;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo;

/**
 * 会话上下文记忆：把「上一轮真正生效的查询条件」记住，下一轮作为提示注入。
 */
public final class AiPriorContext {

    private static final String QUERY_TOOL_NAME = "query_aggregate";
    private static final String SEARCH_TOOL_NAME = "search_tools";
    private static final int MAX_STORED_CHARS = 1500;
    private static final ObjectMapper JSON = JsonMapper.builder()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .build();

    private AiPriorContext() {
    }

    /** 从本轮工具调用中提取最后一次生效的查询条件；本轮没有查询调用时返回 null */
    public static String capture(List<AiChatVo.ToolCallVo> calls) {
        if (calls == null || calls.isEmpty()) {
            return null;
        }

        String snapshot = null;

        for (var call : calls) {
            if (call.name() != null && SEARCH_TOOL_NAME.equalsIgnoreCase(call.name())) {
                continue;
            }

            try {
                var parsed = parseArguments(call.arguments(), call.name());
                if (parsed.aggregate() == null || parsed.aggregate().isBlank()) {
                    continue;
                }

                var request = parsed.request();
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("aggregate", parsed.aggregate());
                payload.put("scope", request.getScope() == null || request.getScope().isBlank() ? null : request.getScope());
                payload.put("asOf", request.getAsOf());
                payload.put("filters", request.getFilters() != null && !request.getFilters().isEmpty() ? request.getFilters() : null);
                payload.put("groupBy", request.getGroupBy() == null || request.getGroupBy().isBlank() ? null : request.getGroupBy());

                snapshot = JSON.writeValueAsString(payload);
            } catch (Exception ignored) {
                // 单个调用的参数不合法不影响其它调用
            }
        }

        if (snapshot == null) {
            return null;
        }

        return snapshot.length() <= MAX_STORED_CHARS ? snapshot : snapshot.substring(0, MAX_STORED_CHARS);
    }

    /** 把存储的条件格式化成一条 system 提示（无需注入时返回 null） */
    public static String buildPrompt(String stored) {
        if (stored == null || stored.isBlank()) {
            return null;
        }

        return "上下文记忆（上一轮查询使用的条件，可能已过时）：" + stored + "\n"
               + "如果本轮问题没有指定新的对象/时间范围，可以沿用这些条件；"
               + "如果用户换了数据集、换了时间范围，或说“重新开始/换个话题”，请忽略它并按新条件查询。";
    }

    /**
     * 解析工具参数：{ aggregate, request:{...} }、{ aggregate, ...扁平参数 } 或 { request:{...} }；
     * 模型偶尔把聚合名当工具名，此时用 toolName 兜底作为聚合名。
     */
    public static ParsedArguments parseArguments(String argumentsJson, String toolName) {
        if (argumentsJson == null || argumentsJson.isBlank()) {
            return new ParsedArguments(fallback(toolName), new AggregateQueryRequest());
        }

        try {
            var root = JSON.readTree(argumentsJson);
            if (root == null || !root.isObject()) {
                return new ParsedArguments(fallback(toolName), new AggregateQueryRequest());
            }

            String aggregate = null;
            if (root.hasNonNull("aggregate") && root.get("aggregate").isTextual()) {
                aggregate = root.get("aggregate").asText();
            }
            if (aggregate == null) {
                aggregate = fallback(toolName);
            }

            AggregateQueryRequest request;
            if (root.has("request") && root.get("request").isObject()) {
                request = JSON.treeToValue(root.get("request"), AggregateQueryRequest.class);
            } else {
                request = JSON.treeToValue(root, AggregateQueryRequest.class);
            }

            return new ParsedArguments(aggregate, request == null ? new AggregateQueryRequest() : request);
        } catch (Exception ex) {
            throw new IllegalArgumentException("工具参数不是合法 JSON", ex);
        }
    }

    /** 模型把聚合名当工具名时，用它作为聚合名（通用工具名不兜底） */
    private static String fallback(String toolName) {
        if (toolName == null || toolName.isBlank()
            || QUERY_TOOL_NAME.equalsIgnoreCase(toolName)
            || SEARCH_TOOL_NAME.equalsIgnoreCase(toolName)) {
            return null;
        }
        return toolName.trim();
    }

    public record ParsedArguments(String aggregate, AggregateQueryRequest request) {
    }

    /** 解析快速失败（供服务层统一捕获 JSON 异常） */
    public static ParsedArguments parseOrThrow(String argumentsJson, String toolName) throws Exception {
        return parseArguments(argumentsJson, toolName);
    }
}