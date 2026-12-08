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
 * AI 模型通道配置（只存配置，运行态由进程内通道池维护）
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "AI 模型通道配置")
@TableName(value = "sys_ai_provider", autoResultMap = true)
public class AiProvider extends BaseEntity implements Copyable<AiProvider> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public AiProvider copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        AiProvider copy(AiProvider source);
    }


    @Schema(description = "显示名称")
    @TableField("name")
    private String name;

    @Schema(description = "动态会话头名称（空=不发送）")
    @TableField("session_header")
    private String sessionHeader;

    @Schema(description = "OpenAI 兼容端点")
    @TableField("base_url")
    private String baseUrl;

    @Schema(description = "模型标识")
    @TableField("model")
    private String model;

    @Schema(description = "API Key（明文，仅管理员可读）")
    @TableField("api_key")
    private String apiKey;

    @Schema(description = "并发上限 1-32")
    @TableField("max_concurrency")
    private Integer maxConcurrency = 1;

    @Schema(description = "命中权重 1-100")
    @TableField("hit_rate")
    private Integer hitRate = 50;

    @Schema(description = "输出 token 预算")
    @TableField("max_output_tokens")
    private Integer maxOutputTokens;

    @Schema(description = "429 冷却秒数")
    @TableField("cooldown_seconds")
    private Integer cooldownSeconds;

    @Schema(description = "额外请求头 JSON")
    @TableField("extra_headers")
    private String extraHeaders;

    @Schema(description = "是否启用")
    @TableField("enabled")
    private Boolean enabled = true;

    @Override
    public String generateCode() {
        return "PRV" + super.generateCode();
    }
}
