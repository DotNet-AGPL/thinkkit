package com.thinkkit.sysModule.sysAi;

import com.thinkkit.sysModule.sysAi.application.DsmlParser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AI DSML 文本工具调用解析")
class DsmlParserTest {

    @Test
    @DisplayName("普通文本不产生工具调用")
    void plainTextHasNoCalls() {
        assertFalse(DsmlParser.containsDsml("普通回答，没有工具"));
        assertTrue(DsmlParser.parse("普通回答，没有工具").isEmpty());
    }

    @Test
    @DisplayName("解析 invoke 与 parameter")
    void parseInvoke() {
        var text = "前文<||DSML||><invoke name=\"query_aggregate\">"
                   + "<parameter name=\"aggregate\">user</parameter>"
                   + "</invoke><||DSML||>后文";

        var calls = DsmlParser.parse(text);

        assertEquals(1, calls.size());
        assertEquals("query_aggregate", calls.get(0).name());
        assertEquals("user", calls.get(0).argumentsJson());
        assertEquals("dsml_0", calls.get(0).id());
    }

    @Test
    @DisplayName("去除 DSML 标记后保留正文")
    void stripDsml() {
        var text = "答案正文<||DSML||>invoke name=\"x\"<||DSML||>尾巴";
        var stripped = DsmlParser.stripDsml(text);

        assertFalse(stripped.contains("DSML"));
        assertTrue(stripped.startsWith("答案正文"));
    }
}
