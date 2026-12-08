package com.thinkkit.sysModule.sysAi.infrastructure.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysAi.domain.AiChatLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

/**
 * AI 对话记录 Mapper
 */
@Mapper
public interface AiChatLogMapper extends MPJBaseMapper<AiChatLog> {

    /** 某用户最近 N 条（会话列表聚合，避免全表排序） */
    @Select("""
            SELECT * FROM sys_ai_chat
            WHERE deleted = 0 AND valid_to IS NULL AND user_code = #{userCode} AND session_id IS NOT NULL
            ORDER BY id DESC
            LIMIT #{limit}
            """)
    List<AiChatLog> selectRecentByUser(@Param("userCode") String userCode, @Param("limit") int limit);

    /** 该会话出现过的所有 owner（判断归属，含他人） */
    @Select("""
            SELECT DISTINCT user_code FROM sys_ai_chat
            WHERE deleted = 0 AND valid_to IS NULL AND session_id = #{sessionId}
            """)
    List<String> selectOwners(@Param("sessionId") String sessionId);

    default List<AiChatLog> selectPageRecords(Page<AiChatLog> page, com.baomidou.mybatisplus.core.conditions.Wrapper<AiChatLog> wrapper) {
        return selectPage(page, wrapper).getRecords();
    }

    default long countRecords(com.baomidou.mybatisplus.core.conditions.Wrapper<AiChatLog> wrapper) {
        return selectCount(wrapper);
    }

    default List<AiChatLog> selectBatch(Collection<Long> ids) {
        return selectBatchIds(ids);
    }
}
