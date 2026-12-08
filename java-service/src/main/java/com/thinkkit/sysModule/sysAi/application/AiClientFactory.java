package com.thinkkit.sysModule.sysAi.application;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;

/**
 * 模型客户端工厂（应用层抽象，由基础设施层用 LangChain4j 实现）
 */
public interface AiClientFactory {

    ChatModel createChat(AiProviderSnapshot snapshot);

    StreamingChatModel createStream(AiProviderSnapshot snapshot);
}
