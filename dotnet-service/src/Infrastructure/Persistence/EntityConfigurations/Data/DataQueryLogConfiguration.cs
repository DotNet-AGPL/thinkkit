using Domain.Data;
using Domain.Data.Aggregates.DataQueryLogAggregate;
using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;

namespace Infrastructure.Persistence.EntityConfigurations.Data;

/// <summary>数据管理执行日志实体配置</summary>
public class DataQueryLogConfiguration : IEntityTypeConfiguration<DataQueryLog>
{
    public void Configure(EntityTypeBuilder<DataQueryLog> builder)
    {
        builder.ToTable("sys_data_query_log");

        builder.Property(x => x.OperatorCode).HasColumnName("operator_code").HasMaxLength(50);
        builder.Property(x => x.OperatorName).HasColumnName("operator_name").HasMaxLength(100);
        builder.Property(x => x.SqlText).HasColumnName("sql_text").HasMaxLength(DataAdminConstants.MaxSqlLength);
        builder.Property(x => x.StatementType).HasColumnName("statement_type").HasMaxLength(20);
        builder.Property(x => x.TargetTable).HasColumnName("target_table").HasMaxLength(100);
        builder.Property(x => x.AffectedRows).HasColumnName("affected_rows");
        builder.Property(x => x.DurationMs).HasColumnName("duration_ms");
        builder.Property(x => x.Success).HasColumnName("success");
        builder.Property(x => x.ErrorMessage).HasColumnName("error_message").HasMaxLength(1000);
        builder.Property(x => x.IpAddress).HasColumnName("ip_address").HasMaxLength(64);
        builder.Property(x => x.IsScd2Table).HasColumnName("is_scd2_table");

        builder.HasIndex(x => x.CreateTime).HasDatabaseName("ix_sys_data_query_log_create_time");
        builder.HasIndex(x => x.OperatorCode).HasDatabaseName("ix_sys_data_query_log_operator");
    }
}
