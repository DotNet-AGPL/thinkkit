package com.thinkkit.sysModule.sysAi;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo;

import com.thinkkit.sysModule.sysAi.application.AiPriorContext;
import com.thinkkit.sysModule.sysAi.vo.AiChatVo.ToolCallVo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AI 上一轮查询条件记忆")
class AiPriorContextTest {

    @Test
    @DisplayName("只有检索调用时不生成记忆")
    void ignoresSearchTool() {
        var calls = List.of(new AiChatVo.ToolCallVo("search_tools", "{\"query\":\"用户\"}"));
        assertNull(AiPriorContext.capture(calls));
    }

    @Test
    @DisplayName("提取 query_aggregate 的聚合与过滤条件")
    void capturesAggregateFilters() {
        var calls = List.of(new AiChatVo.ToolCallVo("query_aggregate",
                "{\"aggregate\":\"user\",\"request\":{\"scope\":\"current\",\"filters\":{\"status\":\"ENABLED\"}}}"));

        var snapshot = AiPriorContext.capture(calls);

        assertNotNull(snapshot);
        assertTrue(snapshot.contains("\"aggregate\":\"user\""));
        assertTrue(snapshot.contains("\"status\":\"ENABLED\""));
    }

    @Test
    @DisplayName("兼容扁平参数与聚合名兜底")
    void parsesFlatArguments() {
        var parsed = AiPriorContext.parseArguments(
                "{\"aggregate\":\"notice\",\"filters\":{\"title\":\"~维护\"}}", "query_aggregate");

        assertEquals("notice", parsed.aggregate());
        assertEquals("~维护", parsed.request().getFilters().get("title"));
    }

    @Test
    @DisplayName("上下文记忆格式化提示")
    void buildsPrompt() {
        assertNull(AiPriorContext.buildPrompt(null));
        assertNull(AiPriorContext.buildPrompt("  "));

        var prompt = AiPriorContext.buildPrompt("{\"aggregate\":\"user\"}");
        assertNotNull(prompt);
        assertTrue(prompt.contains("上下文记忆"));
    }
}
