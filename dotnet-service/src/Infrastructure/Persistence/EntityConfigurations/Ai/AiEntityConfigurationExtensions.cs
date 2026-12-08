using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.EntityConfigurations.Ai;

/// <summary>AI 模块实体配置注册</summary>
internal static class AiEntityConfigurationExtensions
{
    public static ModelBuilder ApplyAiConfigurations(this ModelBuilder builder)
    {
        builder.ApplyConfiguration(new AiChatLogConfiguration());
        builder.ApplyConfiguration(new AiConversationConfiguration());
        builder.ApplyConfiguration(new AiProviderConfiguration());
        return builder;
    }
}
