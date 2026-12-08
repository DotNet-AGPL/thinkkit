package com.thinkkit.sysModule.sysAi.infrastructure.persistence;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.page.Paged;
import com.thinkkit.sysModule.sysAi.domain.AiChatLog;
import com.thinkkit.sysModule.sysAi.domain.AiChatLogQuery;
import com.thinkkit.sysModule.sysAi.domain.AiChatLogRepository;
import com.thinkkit.sysModule.sysAi.infrastructure.mapper.AiChatLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 对话记录仓储实现
 */
@Repository
@RequiredArgsConstructor
public class AiChatLogRepositoryImpl implements AiChatLogRepository {

    private final AiChatLogMapper mapper;

    @Override
    public void insert(AiChatLog log) {
        if (log.getCode() == null || log.getCode().isEmpty()) {
            log.setCode(log.generateCode());
        }
        mapper.insert(log);
    }

    @Override
    public List<AiChatLog> findRecentByUser(String userCode, int limit) {
        return mapper.selectRecentByUser(userCode, limit);
    }

    @Override
    public List<AiChatLog> findBySession(String userCode, String sessionId) {
        var wrapper = new MPJLambdaWrapper<AiChatLog>()
                .eq(AiChatLog::getUserCode, userCode)
                .eq(AiChatLog::getSessionId, sessionId)
                .orderByAsc(AiChatLog::getId);
        return mapper.selectList(wrapper);
    }

    @Override
    public List<AiChatLog> findOkRounds(String userCode, String sessionId, int limit) {
        var wrapper = new MPJLambdaWrapper<AiChatLog>()
                .eq(AiChatLog::getUserCode, userCode)
                .eq(AiChatLog::getSessionId, sessionId)
                .eq(AiChatLog::getStatus, "OK")
                .isNotNull(AiChatLog::getAnswer)
                .orderByDesc(AiChatLog::getId)
                .last("LIMIT " + Math.max(1, limit));
        return mapper.selectList(wrapper);
    }

    @Override
    public List<String> distinctOwners(String sessionId) {
        return mapper.selectOwners(sessionId);
    }

    @Override
    public boolean existsByUserAndSession(String userCode, String sessionId) {
        var wrapper = new MPJLambdaWrapper<AiChatLog>()
                .eq(AiChatLog::getUserCode, userCode)
                .eq(AiChatLog::getSessionId, sessionId);
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public Paged<AiChatLog> findPage(AiChatLogQuery query, int pageNo, int size) {
        var page = new Page<AiChatLog>(Math.max(1, pageNo), Math.min(Math.max(1, size), 200));
        var wrapper = buildWrapper(query).orderByDesc(AiChatLog::getId);
        var result = mapper.selectPage(page, wrapper);
        return Paged.of(result.getRecords(), result.getTotal());
    }

    @Override
    public List<AiChatLog> findForExport(AiChatLogQuery query, int limit) {
        var wrapper = buildWrapper(query)
                .orderByDesc(AiChatLog::getId)
                .last("LIMIT " + Math.max(1, limit));
        return mapper.selectList(wrapper);
    }

    @Override
    public AiChatLog findById(Long id) {
        return mapper.selectById(id);
    }

    @Override
    public List<AiChatLog> findSince(LocalDateTime since) {
        var wrapper = new MPJLambdaWrapper<AiChatLog>()
                .ge(AiChatLog::getCreateTime, since);
        return mapper.selectList(wrapper);
    }

    private MPJLambdaWrapper<AiChatLog> buildWrapper(AiChatLogQuery query) {
        var wrapper = new MPJLambdaWrapper<AiChatLog>();
        if (query == null) {
            return wrapper;
        }
        if (hasText(query.userCode())) {
            wrapper.eq(AiChatLog::getUserCode, query.userCode());
        }
        if (hasText(query.status())) {
            wrapper.eq(AiChatLog::getStatus, query.status());
        }
        if (hasText(query.errorCode())) {
            wrapper.eq(AiChatLog::getErrorCode, query.errorCode());
        }
        if (query.from() != null) {
            wrapper.ge(AiChatLog::getCreateTime, query.from());
        }
        if (query.to() != null) {
            wrapper.le(AiChatLog::getCreateTime, query.to());
        }
        if (hasText(query.keyword())) {
            var text = query.keyword().trim();
            wrapper.and(w -> w.like(AiChatLog::getQuestion, text).or().like(AiChatLog::getAnswer, text));
        }
        return wrapper;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
