package com.thinkkit.sysModule.sysBiReport.domain;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.repository.BaseRepository;
import com.thinkkit.sysModule.sysBiReport.vo.BiReportManageVo;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** BiQueryHistory 仓储（领域接口） */
public interface BiQueryHistoryRepository extends BaseRepository<BiQueryHistory> {
    List<Map<String, Object>> selectViewStats(java.util.Collection<String> reportCodes);
    IPage<BiQueryHistory> selectHistoryPage(String reportCode, int pageNum, int pageSize, LocalDateTime start, LocalDateTime end, Boolean isExport);
    List<BiQueryHistory> selectByReportCode(String reportCode, Integer limit);
    List<BiQueryHistory> selectByUserCode(String userCode, Integer limit);
    List<Map<String, Object>> selectRecentReportsByUser(String userCode, Integer limit);
    Long countByReportCodeAndTimeRange(String reportCode, LocalDateTime startTime, LocalDateTime endTime);
    BiReportManageVo.StatisticsVo statisticsByReportCode(String reportCode, LocalDateTime startTime, LocalDateTime endTime);
    Double avgExecutionTime(String reportCode, LocalDateTime startTime, LocalDateTime endTime);
    IPage<BiQueryHistory> selectPageByParams(Page<BiQueryHistory> page, Map<String, Object> params);
    int cleanOldRecords(Integer days);
}
