using Domain.Ai.Aggregates.AiConversationAggregate;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace Infrastructure.Persistence.EntityConfigurations.Ai;

/// <summary>AI 会话实体配置</summary>
public class AiConversationConfiguration : IEntityTypeConfiguration<AiConversation>
{
    public void Configure(EntityTypeBuilder<AiConversation> builder)
    {
        builder.ToTable("sys_ai_conversation");

        builder.Property(x => x.SessionId).HasColumnName("session_id").HasMaxLength(64);
        builder.Property(x => x.UserCode).HasColumnName("user_code").HasMaxLength(50);
        builder.Property(x => x.Title).HasColumnName("title").HasMaxLength(100);
        builder.Property(x => x.Pinned).HasColumnName("pinned");
        builder.Property(x => x.Context).HasColumnName("context").HasMaxLength(2000);

        builder.HasIndex(x => x.SessionId).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
        builder.HasIndex(x => new { x.UserCode, x.CreateTime });
    }
}