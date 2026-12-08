using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Audit.Aggregates.OperationConfigAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Audit;

/// <summary>操作配置实体配置</summary>
public class OperationConfigConfiguration : IEntityTypeConfiguration<OperationConfig>
{
    public void Configure(EntityTypeBuilder<OperationConfig> builder)
    {
        builder.ToTable("sys_operation_config");

        builder.Property(c => c.TableName).HasColumnName("table_name").HasMaxLength(100);
        builder.Property(c => c.TableComment).HasColumnName("table_comment").HasMaxLength(200);
        builder.Property(c => c.EntityClass).HasColumnName("entity_class").HasMaxLength(200);
        builder.Property(c => c.InterceptEnabled).HasColumnName("intercept_enabled");
        builder.Property(c => c.InterceptOperations).HasColumnName("intercept_operations").HasMaxLength(200);
        builder.Property(c => c.PkColumn).HasColumnName("pk_column").HasMaxLength(100);
        builder.Property(c => c.PkType).HasColumnName("pk_type").HasMaxLength(50);
        builder.Property(c => c.BizKeyColumn).HasColumnName("biz_key_column").HasMaxLength(100);
        builder.Property(c => c.BizKeyName).HasColumnName("biz_key_name").HasMaxLength(200);
        builder.Property(c => c.IgnoreColumns).HasColumnName("ignore_columns");
        builder.Property(c => c.SensitiveColumns).HasColumnName("sensitive_columns");
        builder.Property(c => c.ExtConfig).HasColumnName("ext_config");
        builder.Property(c => c.TableSort).HasColumnName("table_sort");

        builder.HasIndex(c => c.TableName).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
        builder.HasIndex(c => c.Code).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
    }
}
