package com.thinkkit.sysModule.sysAi.application;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * DSML 文本工具调用解析器。
 * <p>部分模型（经网关时）会把工具调用写成 <c>&lt;|DSML|&gt; invoke name="x"</c> 的文本，
 * 而不是标准 tool_calls；这里做兜底解析。</p>
 */
public final class DsmlParser {

    private static final Pattern DSML_TOKEN = Pattern.compile(
            "[<＜]?/?[|｜]{2}DSML[|｜]{2}[^>＞]*[>＞]?", Pattern.CASE_INSENSITIVE);

    private static final Pattern INVOKE = Pattern.compile(
            "invoke\\s+name\\s*=\\s*\"([^\"]+)\"", Pattern.CASE_INSENSITIVE);

    private static final Pattern PARAMETER = Pattern.compile(
            "parameter\\s+name\\s*=\\s*\"[^\"]*\"[^>]*>(.*?)</", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private DsmlParser() {
    }

    /** 工具调用（统一结构，兼容标准 tool_calls 与 DSML 文本格式） */
    public record ToolInvocation(String id, String name, String argumentsJson) {
    }

    public static boolean containsDsml(String text) {
        return text != null && !text.isEmpty() && DSML_TOKEN.matcher(text).find();
    }

    /** 解析文本中的工具调用；无则返回空列表 */
    public static List<ToolInvocation> parse(String text) {
        var result = new ArrayList<ToolInvocation>();
        if (text == null || text.isEmpty() || !containsDsml(text)) {
            return result;
        }

        var invokes = INVOKE.matcher(text);
        while (invokes.find()) {
            var name = invokes.group(1).trim();
            if (name.isEmpty()) {
                continue;
            }

            var section = text.substring(invokes.start());
            var parameters = PARAMETER.matcher(section);
            var arguments = parameters.find() ? parameters.group(1).trim() : null;

            result.add(new ToolInvocation("dsml_" + result.size(), name, arguments));
        }

        return result;
    }

    /** 去掉 DSML 标记后的正文 */
    public static String stripDsml(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return DSML_TOKEN.matcher(text).replaceAll("").trim();
    }
}
