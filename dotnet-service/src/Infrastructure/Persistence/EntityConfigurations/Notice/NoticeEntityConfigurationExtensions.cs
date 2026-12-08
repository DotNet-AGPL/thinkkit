using Microsoft.EntityFrameworkCore;

namespace Infrastructure.Persistence.EntityConfigurations.Notice;

/// <summary>公告模块实体配置注册</summary>
internal static class NoticeEntityConfigurationExtensions
{
    public static ModelBuilder ApplyNoticeConfigurations(this ModelBuilder builder)
    {
        builder.ApplyConfiguration(new NoticeConfiguration());
        return builder;
    }
}
