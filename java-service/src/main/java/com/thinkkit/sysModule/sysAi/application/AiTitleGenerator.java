package com.thinkkit.sysModule.sysAi.application;

import com.thinkkit.sysModule.sysAi.config.AiProperties;
import com.thinkkit.sysModule.sysAi.domain.AiConversation;
import com.thinkkit.sysModule.sysAi.domain.AiConversationRepository;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 会话自动标题：把首问浓缩成短标题，供历史会话列表使用。
 * <p>后台执行、失败静默（标题为空时列表回落到首问），不阻塞对话。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AiTitleGenerator {

    private static final int MAX_TITLE_LENGTH = 20;

    private static final String TITLE_PROMPT =
            "把用户的第一句提问浓缩成不超过 12 个汉字的中文短语，不要标点、不要引号，只输出短语本身。";

    private final AiPooledClient client;
    private final AiConversationRepository conversationRepository;
    private final AiProperties properties;

    /** 为指定会话生成标题（已有自定义标题则跳过） */
    public void generate(String userCode, String sessionId, String question) {
        if (!Boolean.TRUE.equals(properties.getEnabled()) || question == null || question.isBlank()) {
            return;
        }

        var conversation = conversationRepository.findCurrent(userCode, sessionId);
        if (conversation == null || (conversation.getTitle() != null && !conversation.getTitle().isBlank())) {
            return;
        }

        var messages = List.of(SystemMessage.from(TITLE_PROMPT), UserMessage.from(question));

        String text;
        try (var session = AiSessionContext.begin(userCode, sessionId);
             var trace = AiCallContext.begin(new AiCallContext.Trace(sessionId))) {
            var response = client.chat(messages, List.of(), 512, sessionId, 20);
            text = response.aiMessage() == null ? null : response.aiMessage().text();
        } catch (Exception ex) {
            log.warn("生成会话标题失败 session={}", sessionId, ex);
            return;
        }

        var title = clean(text);
        if (title == null) {
            log.warn("会话标题为空（模型未返回可用内容） session={} 原始长度={}",
                    sessionId, text == null ? 0 : text.length());
            return;
        }

        var patched = conversation.copy();
        patched.setTitle(title);
        conversationRepository.update(conversation, patched);

        log.debug("会话标题已生成 session={} title={}", sessionId, title);
    }

    private static String clean(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }

        var title = text.trim()
                .replaceAll("^[\"'“”'。，.？?！!：:]+", "")
                .replaceAll("[\"'“”'。，.？?！!：:]+$", "");

        if (title.isEmpty()) {
            return null;
        }

        return title.length() <= MAX_TITLE_LENGTH ? title : title.substring(0, MAX_TITLE_LENGTH);
    }
}
