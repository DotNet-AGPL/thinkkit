using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Storage.Aggregates.SysFileAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Storage;

/// <summary>文件实体配置</summary>
public class SysFileConfiguration : IEntityTypeConfiguration<SysFile>
{
    public void Configure(EntityTypeBuilder<SysFile> builder)
    {
        builder.ToTable("sys_file");

        builder.Property(f => f.FileName).HasColumnName("file_name").HasMaxLength(200);
        builder.Property(f => f.OriginalFileName).HasColumnName("original_file_name").HasMaxLength(200);
        builder.Property(f => f.FilePath).HasColumnName("file_path").HasMaxLength(500);
        builder.Property(f => f.FileSize).HasColumnName("file_size");
        builder.Property(f => f.FileType).HasColumnName("file_type").HasMaxLength(100);
        builder.Property(f => f.FileExtension).HasColumnName("file_extension").HasMaxLength(20);
        builder.Property(f => f.FileMd5).HasColumnName("file_md5").HasMaxLength(50);
        builder.Property(f => f.StorageType).HasColumnName("storage_type").HasMaxLength(50);
        builder.Property(f => f.DownloadCount).HasColumnName("download_count");

        builder.HasIndex(f => f.Code).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
    }
}
