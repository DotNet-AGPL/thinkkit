using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Audit.Aggregates.OperationLogAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Audit;

/// <summary>操作日志实体配置</summary>
public class OperationLogConfiguration : IEntityTypeConfiguration<OperationLog>
{
    public void Configure(EntityTypeBuilder<OperationLog> builder)
    {
        builder.ToTable("sys_operation_log");

        builder.Property(l => l.OperationType).HasColumnName("operation_type").HasMaxLength(50);
        builder.Property(l => l.OperationDesc).HasColumnName("operation_desc").HasMaxLength(500);
        builder.Property(l => l.TargetTable).HasColumnName("target_table").HasMaxLength(100);
        builder.Property(l => l.TargetRecordId).HasColumnName("target_record_id").HasMaxLength(50);
        builder.Property(l => l.TargetRecordName).HasColumnName("target_record_name").HasMaxLength(200);
        builder.Property(l => l.RequestMethod).HasColumnName("request_method").HasMaxLength(10);
        builder.Property(l => l.RequestUrl).HasColumnName("request_url").HasMaxLength(500);
        builder.Property(l => l.RequestParams).HasColumnName("request_params");
        builder.Property(l => l.RequestBody).HasColumnName("request_body");
        builder.Property(l => l.ResponseCode).HasColumnName("response_code");
        builder.Property(l => l.ResponseMsg).HasColumnName("response_msg").HasMaxLength(500);
        builder.Property(l => l.ExecutionTime).HasColumnName("execution_time");
        builder.Property(l => l.IpAddress).HasColumnName("ip_address").HasMaxLength(50);
        builder.Property(l => l.Location).HasColumnName("location").HasMaxLength(200);
        builder.Property(l => l.UserAgent).HasColumnName("user_agent").HasMaxLength(500);
        builder.Property(l => l.OperatorCode).HasColumnName("operator_code").HasMaxLength(50);
        builder.Property(l => l.OperatorName).HasColumnName("operator_name").HasMaxLength(50);
        builder.Property(l => l.OperatorDeptCode).HasColumnName("operator_dept_code").HasMaxLength(100);
        builder.Property(l => l.OperatorDeptName).HasColumnName("operator_dept_name").HasMaxLength(100);
        builder.Property(l => l.ChangeCount).HasColumnName("change_count");
        builder.Property(l => l.ConfigTableName).HasColumnName("config_table_name").HasMaxLength(100);
        builder.Property(l => l.SqlStatement).HasColumnName("sql_statement");
        builder.Property(l => l.SqlType).HasColumnName("sql_type").HasMaxLength(20);

        builder.HasIndex(l => l.TargetTable);
        builder.HasIndex(l => l.OperatorCode);
    }
}

/// <summary>操作日志详情实体配置</summary>
public class OperationLogDetailConfiguration : IEntityTypeConfiguration<OperationLogDetail>
{
    public void Configure(EntityTypeBuilder<OperationLogDetail> builder)
    {
        builder.ToTable("sys_operation_log_detail");

        builder.Property(d => d.OperationLogId).HasColumnName("operation_log_id");
        builder.Property(d => d.TableName).HasColumnName("table_name").HasMaxLength(100);
        builder.Property(d => d.RecordId).HasColumnName("record_id").HasMaxLength(50);
        builder.Property(d => d.FieldName).HasColumnName("field_name").HasMaxLength(100);
        builder.Property(d => d.FieldDesc).HasColumnName("field_desc").HasMaxLength(200);
        builder.Property(d => d.OldValue).HasColumnName("old_value");
        builder.Property(d => d.NewValue).HasColumnName("new_value");
        builder.Property(d => d.ChangeType).HasColumnName("change_type");
        builder.Property(d => d.ColumnName).HasColumnName("column_name").HasMaxLength(100);
        builder.Property(d => d.DisplayName).HasColumnName("display_name").HasMaxLength(200);
        builder.Property(d => d.OldValueDisplay).HasColumnName("old_value_display");
        builder.Property(d => d.NewValueDisplay).HasColumnName("new_value_display");

        builder.HasIndex(d => d.OperationLogId);
    }
}
