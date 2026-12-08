package com.thinkkit.sysModule.sysAi.application.tools;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 检索命中：聚合名 + 摘要 + 可选字段说明
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AggregateMatch(String aggregate, String summary, String detail) {
}
