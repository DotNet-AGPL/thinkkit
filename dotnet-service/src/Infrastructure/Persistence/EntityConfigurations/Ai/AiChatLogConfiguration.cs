using Domain.Ai.Aggregates.AiChatLogAggregate;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace Infrastructure.Persistence.EntityConfigurations.Ai;

/// <summary>AI 对话记录实体配置</summary>
public class AiChatLogConfiguration : IEntityTypeConfiguration<AiChatLog>
{
    public void Configure(EntityTypeBuilder<AiChatLog> builder)
    {
        builder.ToTable("sys_ai_chat");

        builder.Property(x => x.UserCode).HasColumnName("user_code").HasMaxLength(50);
        builder.Property(x => x.Question).HasColumnName("question").HasMaxLength(2000);
        builder.Property(x => x.Answer).HasColumnName("answer").HasMaxLength(8000);
        builder.Property(x => x.ToolCalls).HasColumnName("tool_calls").HasMaxLength(8000);
        builder.Property(x => x.Model).HasColumnName("model").HasMaxLength(100);
        builder.Property(x => x.PromptTokens).HasColumnName("prompt_tokens");
        builder.Property(x => x.CompletionTokens).HasColumnName("completion_tokens");
        builder.Property(x => x.CachedTokens).HasColumnName("cached_tokens");
        builder.Property(x => x.SessionId).HasColumnName("session_id").HasMaxLength(64);
        builder.Property(x => x.ErrorCode).HasColumnName("error_code").HasMaxLength(50);
        builder.Property(x => x.ProviderCode).HasColumnName("provider_code").HasMaxLength(50);
        builder.Property(x => x.FirstTokenMs).HasColumnName("first_token_ms");
        builder.Property(x => x.DurationMs).HasColumnName("duration_ms");
        builder.Property(x => x.Status).HasColumnName("status").HasMaxLength(20);

        builder.HasIndex(x => x.Code).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
        builder.HasIndex(x => new { x.UserCode, x.CreateTime });
        builder.HasIndex(x => new { x.UserCode, x.SessionId });
    }
}
