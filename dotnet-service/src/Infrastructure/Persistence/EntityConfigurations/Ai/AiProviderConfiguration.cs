using Domain.Ai.Aggregates.AiProviderAggregate;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace Infrastructure.Persistence.EntityConfigurations.Ai;

/// <summary>AI 模型配置实体配置</summary>
public class AiProviderConfiguration : IEntityTypeConfiguration<AiProvider>
{
    public void Configure(EntityTypeBuilder<AiProvider> builder)
    {
        builder.ToTable("sys_ai_provider");

        builder.Property(x => x.Name).HasColumnName("name").HasMaxLength(100);
        builder.Property(x => x.SessionHeader).HasColumnName("session_header").HasMaxLength(60);
        builder.Property(x => x.BaseUrl).HasColumnName("base_url").HasMaxLength(300);
        builder.Property(x => x.Model).HasColumnName("model").HasMaxLength(100);
        builder.Property(x => x.ApiKey).HasColumnName("api_key").HasMaxLength(500);
        builder.Property(x => x.MaxConcurrency).HasColumnName("max_concurrency");
        builder.Property(x => x.HitRate).HasColumnName("hit_rate");
        builder.Property(x => x.MaxOutputTokens).HasColumnName("max_output_tokens");
        builder.Property(x => x.CooldownSeconds).HasColumnName("cooldown_seconds");
        builder.Property(x => x.ExtraHeaders).HasColumnName("extra_headers").HasMaxLength(2000);
        builder.Property(x => x.Enabled).HasColumnName("enabled");

        builder.HasIndex(x => x.Code).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
        builder.HasIndex(x => x.Enabled);
    }
}
