package com.thinkkit.sysModule.sysOperation.domain;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.repository.BaseRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** OperationConfig 仓储（领域接口） */
public interface OperationConfigRepository extends BaseRepository<OperationConfig> {

    /** 分页查询（表名模糊） */
    IPage<OperationConfig> page(String tableName, int pageNo, int size);
    OperationConfig selectByTableName(String tableName);
    List<OperationConfig> selectAllInterceptEnabled();
    List<OperationConfig> selectByTableComment(String tableComment);
    int countByTableName(String tableName);
}