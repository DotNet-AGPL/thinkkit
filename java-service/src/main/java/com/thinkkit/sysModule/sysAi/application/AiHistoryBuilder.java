package com.thinkkit.sysModule.sysAi.application;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.message.AiMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * 对话历史拼装：把客户端回传的历史裁剪到安全范围后拼到 system 与当前问题之间。
 * <p>服务端不信任客户端：只接受 user / assistant 两种角色（防止伪造 system 注入），
 * 并按「轮数 + 单条长度 + 总字数」三重上限裁剪，取最近的部分。</p>
 */
public final class AiHistoryBuilder {

    private static final String ROLE_USER = "user";
    private static final String ROLE_ASSISTANT = "assistant";
    private static final String ELLIPSIS = "…";

    private AiHistoryBuilder() {
    }

    /** 历史轮次（role + content 原样，由本类做白名单与裁剪） */
    public record HistoryTurn(String role, String content) {
    }

    public static List<ChatMessage> build(String systemPrompt,
                                          String priorContext,
                                          String question,
                                          List<HistoryTurn> history,
                                          int maxTurns,
                                          int maxTotalChars,
                                          int maxMessageChars) {
        var messages = new ArrayList<ChatMessage>();
        messages.add(SystemMessage.from(systemPrompt));

        // 上一轮生效的查询条件：紧跟系统提示，且明确标注“可能已过时”
        if (priorContext != null && !priorContext.isBlank()) {
            messages.add(SystemMessage.from(priorContext));
        }

        messages.addAll(normalize(history, maxTurns, maxTotalChars, maxMessageChars));
        messages.add(UserMessage.from(question));
        return messages;
    }

    /** 裁剪历史（独立方法便于单测） */
    public static List<ChatMessage> normalize(List<HistoryTurn> history,
                                              int maxTurns,
                                              int maxTotalChars,
                                              int maxMessageChars) {
        var result = new ArrayList<ChatMessage>();
        if (history == null || history.isEmpty() || maxTurns <= 0 || maxTotalChars <= 0 || maxMessageChars <= 0) {
            return result;
        }

        for (var turn : history) {
            if (turn == null || turn.role() == null) {
                continue;
            }
            var role = turn.role().trim().toLowerCase();
            if (!ROLE_USER.equals(role) && !ROLE_ASSISTANT.equals(role)) {
                continue;
            }

            var content = turn.content() == null ? "" : turn.content().trim();
            if (content.isEmpty()) {
                continue;
            }

            if (content.length() > maxMessageChars) {
                content = content.substring(0, maxMessageChars) + ELLIPSIS;
            }

            result.add(ROLE_ASSISTANT.equals(role) ? AiMessage.from(content) : UserMessage.from(content));
        }

        // 只保留最近 maxTurns 轮（一问一答算一轮）
        var take = maxTurns * 2;
        if (result.size() > take) {
            result = new ArrayList<>(result.subList(result.size() - take, result.size()));
        }

        // 总字数超限时从最早的消息开始丢
        var total = result.stream().mapToInt(AiHistoryBuilder::textLength).sum();
        while (result.size() > 1 && total > maxTotalChars) {
            total -= textLength(result.get(0));
            result.remove(0);
        }

        return result;
    }

    private static int textLength(ChatMessage message) {
        if (message instanceof UserMessage user) {
            return user.singleText() == null ? 0 : user.singleText().length();
        }
        if (message instanceof AiMessage ai) {
            return ai.text() == null ? 0 : ai.text().length();
        }
        return 0;
    }
}
