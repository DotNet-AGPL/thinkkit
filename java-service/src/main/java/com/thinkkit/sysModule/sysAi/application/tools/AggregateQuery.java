package com.thinkkit.sysModule.sysAi.application.tools;

/**
 * 聚合查询接口
 */
public interface AggregateQuery {

    /** 聚合名称（工具判别参数） */
    String name();

    /** 工具说明（给模型看） */
    String description();

    /** 执行查询 */
    AggregateQueryResult query(AggregateQueryRequest request, int maxRows);
}
