package com.thinkkit.sysModule.sysAi.infrastructure.mapper;

import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysAi.domain.AiConversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.Collection;
import java.util.List;

/**
 * AI 会话 Mapper
 */
@Mapper
public interface AiConversationMapper extends MPJBaseMapper<AiConversation> {

    /**
     * 当前版本（含已归档）：归档是原地逻辑删除，标准查询会自动过滤 deleted，
     * 而会话列表需要看到归档行才能把它们排除掉，所以这里显式忽略 deleted。
     */
    @Select("""
            <script>
            SELECT * FROM sys_ai_conversation
            WHERE valid_to IS NULL AND user_code = #{userCode}
              AND session_id IN
              <foreach collection="sessionIds" item="sid" open="(" separator="," close=")">#{sid}</foreach>
            </script>
            """)
    List<AiConversation> selectCurrentIncludingDeleted(@Param("userCode") String userCode,
                                                      @Param("sessionIds") Collection<String> sessionIds);
}
