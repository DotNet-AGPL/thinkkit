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
 * AI 对话记录（一次提问一行，只插入不更新）
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "AI 对话记录")
@TableName(value = "sys_ai_chat", autoResultMap = true)
public class AiChatLog extends BaseEntity implements Copyable<AiChatLog> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public AiChatLog copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        AiChatLog copy(AiChatLog source);
    }


    @Schema(description = "提问人编码")
    @TableField("user_code")
    private String userCode;

    @Schema(description = "会话标识")
    @TableField("session_id")
    private String sessionId;

    @Schema(description = "问题")
    @TableField("question")
    private String question;

    @Schema(description = "回答")
    @TableField("answer")
    private String answer;

    @Schema(description = "工具调用明细 JSON")
    @TableField("tool_calls")
    private String toolCalls;

    @Schema(description = "模型标识")
    @TableField("model")
    private String model;

    @Schema(description = "实际使用的通道编码")
    @TableField("provider_code")
    private String providerCode;

    @Schema(description = "输入 token（多轮累加）")
    @TableField("prompt_tokens")
    private Integer promptTokens;

    @Schema(description = "输出 token（多轮累加）")
    @TableField("completion_tokens")
    private Integer completionTokens;

    @Schema(description = "命中缓存的输入 token")
    @TableField("cached_tokens")
    private Integer cachedTokens;

    @Schema(description = "错误码")
    @TableField("error_code")
    private String errorCode;

    @Schema(description = "首字延迟（毫秒）")
    @TableField("first_token_ms")
    private Long firstTokenMs;

    @Schema(description = "耗时（毫秒）")
    @TableField("duration_ms")
    private Long durationMs = 0L;

    @Schema(description = "状态：OK/ERROR/TIMEOUT/MAX_CALLS/CANCELED")
    @TableField("status")
    private String status;

    @Override
    public String generateCode() {
        return "AICH" + super.generateCode();
    }
}
