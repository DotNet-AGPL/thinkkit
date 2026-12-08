using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Storage.Aggregates.BusinessFileAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Storage;

/// <summary>业务文件实体配置</summary>
public class BusinessFileConfiguration : IEntityTypeConfiguration<BusinessFile>
{
    public void Configure(EntityTypeBuilder<BusinessFile> builder)
    {
        builder.ToTable("biz_file");

        builder.Property(x => x.FileData).HasColumnName("file_data").HasMaxLength(500);

        builder.HasIndex(x => x.Code);
    }
}
