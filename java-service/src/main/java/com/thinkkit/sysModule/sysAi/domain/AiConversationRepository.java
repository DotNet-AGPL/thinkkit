package com.thinkkit.sysModule.sysAi.domain;

import java.util.Collection;
import java.util.List;

/**
 * AI 会话仓储（领域接口）
 */
public interface AiConversationRepository {

    /** 当前未归档的会话 */
    AiConversation findCurrent(String userCode, String sessionId);

    /** 当前版本（含已归档，deleted=true），用于列表排除 */
    List<AiConversation> findIncludingDeleted(String userCode, Collection<String> sessionIds);

    /** 新增 */
    void insert(AiConversation conversation);

    /** 版本化更新（标题 / 置顶 / 上下文） */
    void update(AiConversation old, AiConversation next);

    /** 归档（原地逻辑删除，保留历史记录） */
    void archive(AiConversation conversation);
}
