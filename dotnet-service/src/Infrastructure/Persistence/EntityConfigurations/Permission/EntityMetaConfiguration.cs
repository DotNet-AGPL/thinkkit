using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Permission.Aggregates.EntityMetaAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Permission;

/// <summary>实体元数据实体配置</summary>
public class EntityMetaConfiguration : IEntityTypeConfiguration<EntityMeta>
{
    public void Configure(EntityTypeBuilder<EntityMeta> builder)
    {
        builder.ToTable("sys_entity_meta");

        builder.Property(m => m.EntityClass).HasColumnName("entity_class").HasMaxLength(200);
        builder.Property(m => m.EntityName).HasColumnName("entity_name").HasMaxLength(200);
        builder.Property(m => m.EntityDesc).HasColumnName("entity_desc").HasMaxLength(500);
        builder.Property(m => m.TableName).HasColumnName("table_name").HasMaxLength(100);
        builder.Property(m => m.FieldName).HasColumnName("field_name").HasMaxLength(100);
        builder.Property(m => m.FieldDesc).HasColumnName("field_desc").HasMaxLength(200);
        builder.Property(m => m.FieldType).HasColumnName("field_type").HasMaxLength(50);
        builder.Property(m => m.ColumnName).HasColumnName("column_name").HasMaxLength(100);
        builder.Property(m => m.IsPrimaryKey).HasColumnName("is_primary_key");
        builder.Property(m => m.IsLogicDelete).HasColumnName("is_logic_delete");
        builder.Property(m => m.FillStrategy).HasColumnName("fill_strategy").HasMaxLength(50);

        builder.HasIndex(m => m.TableName);
        builder.HasIndex(m => m.EntityClass);
        // 同一张表的同一列只允许一条当前有效元数据；软删后可重新出现
        builder.HasIndex(m => new { m.TableName, m.ColumnName })
            .IsUnique()
            .HasFilter("valid_to IS NULL AND deleted = 0")
            .HasDatabaseName("ux_sys_entity_meta_table_column_current");
    }
}
