package com.thinkkit.sysModule.sysAi.application.tools;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 模型面向的聚合查询请求（query_aggregate 的 request 参数）
 */
@Data
public class AggregateQueryRequest {

    /** current / all / asOf */
    private String scope;

    /** ISO 时间（asOf 时必填） */
    private String asOf;

    /** 字段 → 值 */
    private Map<String, String> filters;

    /** 返回字段 */
    private List<String> fields;

    /** 排序字段（- 前缀倒序） */
    private String orderBy;

    /** 每页行数 */
    private Integer limit;

    /** 分页起点 */
    private Integer offset;

    /** 按返回字段去重 */
    private Boolean distinct;

    /** 分组字段 */
    private String groupBy;

    /** count 或 sum:字段 */
    private List<String> metrics;

    /** 解析 asOf（支持 yyyy-MM-dd 与 ISO 时间） */
    public LocalDateTime asOfTime() {
        if (asOf == null || asOf.isBlank()) {
            return null;
        }
        var text = asOf.trim();
        try {
            return LocalDateTime.parse(text);
        } catch (Exception ignored) {
            try {
                return LocalDate.parse(text).atStartOfDay();
            } catch (Exception ex) {
                throw new QueryValidationException("INVALID_AS_OF", "asOf 时间格式不正确", "格式：2026-01-01T00:00:00");
            }
        }
    }
}
