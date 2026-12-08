package com.thinkkit.sysModule.sysAi.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysAi.domain.AiConversation;
import com.thinkkit.sysModule.sysAi.domain.AiConversationRepository;
import com.thinkkit.sysModule.sysAi.infrastructure.mapper.AiConversationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * AI 会话仓储实现
 */
@Repository
@RequiredArgsConstructor
public class AiConversationRepositoryImpl implements AiConversationRepository {

    private final AiConversationMapper mapper;
    private final Scd2Template scd2;

    @Override
    public AiConversation findCurrent(String userCode, String sessionId) {
        var wrapper = new LambdaQueryWrapper<AiConversation>()
                .eq(AiConversation::getSessionId, sessionId)
                .eq(AiConversation::getUserCode, userCode)
                .eq(AiConversation::getDeleted, false);
        return mapper.selectOne(wrapper);
    }

    @Override
    public List<AiConversation> findIncludingDeleted(String userCode, Collection<String> sessionIds) {
        if (sessionIds == null || sessionIds.isEmpty()) {
            return Collections.emptyList();
        }
        return mapper.selectCurrentIncludingDeleted(userCode, sessionIds);
    }

    @Override
    public void insert(AiConversation conversation) {
        if (conversation.getCode() == null || conversation.getCode().isEmpty()) {
            conversation.setCode(conversation.generateCode());
        }
        mapper.insert(conversation);
    }

    @Override
    public void update(AiConversation old, AiConversation next) {
        scd2.update(old, next);
    }

    @Override
    public void archive(AiConversation conversation) {
        // 归档 = 原地逻辑删除（不新增版本行），对话记录保留
        mapper.deleteById(conversation.getId());
    }
}
