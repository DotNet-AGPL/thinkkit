package com.thinkkit.sysModule.sysAi.application.tools;

import lombok.Data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 聚合查询结果（回给模型的 JSON）
 */
@Data
public class AggregateQueryResult {

    private String aggregate;
    private String scope = "current";
    private String groupBy;
    private int count;
    private int total;
    private int offset;
    private boolean hasMore;
    private boolean scanCapped;
    private Integer aggregateTotal;
    private String hint;
    private String note;
    private List<String> fields;
    private List<Map<String, Object>> rows = new ArrayList<>();

    public static AggregateQueryResult of(String aggregate, String scope) {
        var result = new AggregateQueryResult();
        result.setAggregate(aggregate);
        result.setScope(scope);
        return result;
    }

    public static Map<String, Object> row() {
        return new LinkedHashMap<>();
    }
}
