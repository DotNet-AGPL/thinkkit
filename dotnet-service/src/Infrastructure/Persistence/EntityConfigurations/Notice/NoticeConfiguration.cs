using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Notice.Aggregates.NoticeAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Notice
{
    using Notice = Domain.Notice.Aggregates.NoticeAggregate.Notice;

    /// <summary>系统公告实体配置</summary>
    public class NoticeConfiguration : IEntityTypeConfiguration<Notice>
    {
        public void Configure(EntityTypeBuilder<Notice> builder)
        {
            builder.ToTable("sys_notice");

            builder.Property(x => x.Title).HasColumnName("title").HasMaxLength(200);
            builder.Property(x => x.Content).HasColumnName("content");
            builder.Property(x => x.NoticeType).HasColumnName("notice_type").HasMaxLength(20).HasConversion<string>();
            builder.Property(x => x.Level).HasColumnName("level").HasMaxLength(20).HasConversion<string>();
            builder.Property(x => x.IsTop).HasColumnName("is_top");
            builder.Property(x => x.Sort).HasColumnName("sort");
            builder.Property(x => x.Status).HasColumnName("status");
            builder.Property(x => x.PublishTime).HasColumnName("publish_time");
            builder.Property(x => x.ExpireTime).HasColumnName("expire_time");

            builder.HasIndex(x => x.Code);
            builder.HasIndex(x => x.Status);
            builder.HasIndex(x => x.PublishTime);
        }
    }
}
