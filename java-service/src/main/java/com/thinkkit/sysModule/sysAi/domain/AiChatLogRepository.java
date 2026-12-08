package com.thinkkit.sysModule.sysAi.domain;

import com.thinkkit.common.page.Paged;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 对话记录仓储（领域接口）
 */
public interface AiChatLogRepository {

    /** 只插入 */
    void insert(AiChatLog log);

    /** 某用户最近 N 条（会话列表聚合用） */
    List<AiChatLog> findRecentByUser(String userCode, int limit);

    /** 某会话的全部记录（按 id 升序） */
    List<AiChatLog> findBySession(String userCode, String sessionId);

    /** 某会话最近 N 条成功回答（历史上下文用，按 id 倒序） */
    List<AiChatLog> findOkRounds(String userCode, String sessionId, int limit);

    /** 该会话在库中出现过的所有 owner（判断归属，含他人） */
    List<String> distinctOwners(String sessionId);

    /** 会话是否属于该用户 */
    boolean existsByUserAndSession(String userCode, String sessionId);

    /** 运维分页 */
    Paged<AiChatLog> findPage(AiChatLogQuery query, int pageNo, int size);

    /** 导出（按筛选，最多 limit 条） */
    List<AiChatLog> findForExport(AiChatLogQuery query, int limit);

    /** 按 id 取详情 */
    AiChatLog findById(Long id);

    /** 指定时间之后的所有记录（统计用） */
    List<AiChatLog> findSince(LocalDateTime since);
}
