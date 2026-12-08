package com.thinkkit.sysModule.sysBiReport.domain;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.repository.BaseRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** BiReport 仓储（领域接口） */
public interface BiReportRepository extends BaseRepository<BiReport> {
    BiReport selectByReportCode(String reportCode);
    List<BiReport> selectAllEnabled();
    List<BiReport> selectByDataTableName(String dataTableName);
    boolean existsByReportCode(String code, Long excludeId);
    IPage<BiReport> page(BiReportQuery query, int pageNo, int size);
}