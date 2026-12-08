using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.BI.Aggregates.BiReportAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.BI;

/// <summary>BI报表实体配置</summary>
public class BiReportConfiguration : IEntityTypeConfiguration<BiReport>
{
    public void Configure(EntityTypeBuilder<BiReport> builder)
    {
        builder.ToTable("sys_bi_report");

        builder.Property(r => r.ReportName).HasColumnName("report_name").HasMaxLength(200);
        builder.Property(r => r.ReportType).HasColumnName("report_type").HasMaxLength(20);
        builder.Property(r => r.ReportIcon).HasColumnName("report_icon").HasMaxLength(100);
        builder.Property(r => r.Description).HasColumnName("description").HasMaxLength(500);
        builder.Property(r => r.DataTableName).HasColumnName("data_table_name").HasMaxLength(100);
        builder.Property(r => r.MenuCode).HasColumnName("menu_code").HasMaxLength(50);
        builder.Property(r => r.TableName).HasColumnName("table_name").HasMaxLength(100);
        builder.Property(r => r.QuerySql).HasColumnName("query_sql");
        builder.Property(r => r.QueryFields).HasColumnName("query_fields");
        builder.Property(r => r.QueryJoins).HasColumnName("query_joins");
        builder.Property(r => r.QueryWhere).HasColumnName("query_where");
        builder.Property(r => r.QueryGroupBy).HasColumnName("query_group_by");
        builder.Property(r => r.QueryHaving).HasColumnName("query_having");
        builder.Property(r => r.QueryOrderBy).HasColumnName("query_order_by");
        builder.Property(r => r.QueryParams).HasColumnName("query_params");
        builder.Property(r => r.QueryTimeout).HasColumnName("query_timeout");
        builder.Property(r => r.CacheEnabled).HasColumnName("cache_enabled");
        builder.Property(r => r.CacheDuration).HasColumnName("cache_duration");
        builder.Property(r => r.DisplayConfig).HasColumnName("display_config");
        builder.Property(r => r.FilterConfig).HasColumnName("filter_config");
        builder.Property(r => r.PaginationEnabled).HasColumnName("pagination_enabled");
        builder.Property(r => r.PageSize).HasColumnName("page_size");
        builder.Property(r => r.MaxPageSize).HasColumnName("max_page_size");
        builder.Property(r => r.ExportEnabled).HasColumnName("export_enabled");
        builder.Property(r => r.ExportFormats).HasColumnName("export_formats").HasMaxLength(200);
        builder.Property(r => r.ExportMaxRows).HasColumnName("export_max_rows");
        builder.Property(r => r.Sort).HasColumnName("sort");
        builder.Property(r => r.Status).HasColumnName("status").HasMaxLength(20);

        builder.HasIndex(r => r.Code).IsUnique().HasFilter("valid_to IS NULL AND deleted = 0");
    }
}

/// <summary>BI查询历史实体配置</summary>
public class BiQueryHistoryConfiguration : IEntityTypeConfiguration<BiQueryHistory>
{
    public void Configure(EntityTypeBuilder<BiQueryHistory> builder)
    {
        builder.ToTable("sys_bi_query_history");

        builder.Property(h => h.ReportCode).HasColumnName("report_code").HasMaxLength(50);
        builder.Property(h => h.ReportName).HasColumnName("report_name").HasMaxLength(200);
        builder.Property(h => h.DataTableName).HasColumnName("data_table_name").HasMaxLength(100);
        builder.Property(h => h.TableName).HasColumnName("table_name").HasMaxLength(100);
       builder.Property(h => h.QueryUserCode).HasColumnName("query_user_code").HasMaxLength(50);
        builder.Property(h => h.QueryUserName).HasColumnName("query_user_name").HasMaxLength(50);
        builder.Property(h => h.QueryDeptCode).HasColumnName("query_dept_code").HasMaxLength(50);
        builder.Property(h => h.QueryDeptName).HasColumnName("query_dept_name").HasMaxLength(100);
        builder.Property(h => h.QueryParams).HasColumnName("query_params");
        builder.Property(h => h.QuerySql).HasColumnName("query_sql");
        builder.Property(h => h.StartTime).HasColumnName("start_time");
        builder.Property(h => h.EndTime).HasColumnName("end_time");
        builder.Property(h => h.ExecutionTime).HasColumnName("execution_time");
        builder.Property(h => h.QueryResult).HasColumnName("query_result").HasMaxLength(20);
        builder.Property(h => h.ResultCount).HasColumnName("result_count");
        builder.Property(h => h.ErrorMessage).HasColumnName("error_message");
        builder.Property(h => h.IsExport).HasColumnName("is_export");
        builder.Property(h => h.ExportFormat).HasColumnName("export_format").HasMaxLength(20);
        builder.Property(h => h.ExportRows).HasColumnName("export_rows");
        builder.Property(h => h.ExportTime).HasColumnName("export_time");
        builder.Property(h => h.ClientIp).HasColumnName("client_ip").HasMaxLength(50);
        builder.Property(h => h.UserAgent).HasColumnName("user_agent").HasMaxLength(500);

        builder.HasIndex(h => h.QueryUserCode);
    }
}
