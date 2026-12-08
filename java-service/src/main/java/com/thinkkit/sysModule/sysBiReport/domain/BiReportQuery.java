package com.thinkkit.sysModule.sysBiReport.domain;

/**
 * BI 报表分页查询条件
 */
public record BiReportQuery(String code,
                            String reportName,
                            BiReport.ReportType reportType,
                            String dataTableName,
                            String tableName,
                            BiReport.Status status) {
}
