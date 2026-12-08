package com.thinkkit.sysModule.sysAi.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * AI 会话（标题 / 置顶 / 上下文记忆）；删除语义为归档
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "AI 会话")
@TableName(value = "sys_ai_conversation", autoResultMap = true)
public class AiConversation extends BaseEntity implements Copyable<AiConversation> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public AiConversation copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        AiConversation copy(AiConversation source);
    }


    @Schema(description = "会话标识")
    @TableField("session_id")
    private String sessionId;

    @Schema(description = "所属用户编码")
    @TableField("user_code")
    private String userCode;

    @Schema(description = "自定义标题")
    @TableField("title")
    private String title;

    @Schema(description = "是否置顶")
    @TableField("pinned")
    private Boolean pinned = false;

    @Schema(description = "上下文记忆")
    @TableField("context")
    private String context;

    @Override
    public String generateCode() {
        return "AICV" + super.generateCode();
    }
}
