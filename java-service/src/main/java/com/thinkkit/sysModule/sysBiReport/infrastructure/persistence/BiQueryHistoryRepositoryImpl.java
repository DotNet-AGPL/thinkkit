package com.thinkkit.sysModule.sysBiReport.infrastructure.persistence;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistory;
import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistoryRepository;
import com.thinkkit.sysModule.sysBiReport.infrastructure.mapper.BiQueryHistoryMapper;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Repository;
import com.thinkkit.sysModule.sysBiReport.vo.BiReportManageVo;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** BiQueryHistory 仓储实现 */
@Repository
public class BiQueryHistoryRepositoryImpl extends BaseRepositoryImpl<BiQueryHistory, BiQueryHistoryMapper> implements BiQueryHistoryRepository {

    public BiQueryHistoryRepositoryImpl(BiQueryHistoryMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public List<Map<String, Object>> selectViewStats(java.util.Collection<String> reportCodes) {
        return mapper.selectViewStats(reportCodes);
    }

    @Override
    public IPage<BiQueryHistory> selectHistoryPage(String reportCode, int pageNum, int pageSize, LocalDateTime start, LocalDateTime end, Boolean isExport) {
        return mapper.selectHistoryPage(reportCode, pageNum, pageSize, start, end, isExport);
    }

    @Override
    public List<BiQueryHistory> selectByReportCode(String reportCode, Integer limit) {
        return mapper.selectByReportCode(reportCode, limit);
    }

    @Override
    public List<BiQueryHistory> selectByUserCode(String userCode, Integer limit) {
        return mapper.selectByUserCode(userCode, limit);
    }

    @Override
    public List<Map<String, Object>> selectRecentReportsByUser(String userCode, Integer limit) {
        return mapper.selectRecentReportsByUser(userCode, limit);
    }

    @Override
    public Long countByReportCodeAndTimeRange(String reportCode, LocalDateTime startTime, LocalDateTime endTime) {
        return mapper.countByReportCodeAndTimeRange(reportCode, startTime, endTime);
    }

    @Override
    public BiReportManageVo.StatisticsVo statisticsByReportCode(String reportCode, LocalDateTime startTime, LocalDateTime endTime) {
        return mapper.statisticsByReportCode(reportCode, startTime, endTime);
    }

    @Override
    public Double avgExecutionTime(String reportCode, LocalDateTime startTime, LocalDateTime endTime) {
        return mapper.avgExecutionTime(reportCode, startTime, endTime);
    }

    @Override
    public IPage<BiQueryHistory> selectPageByParams(Page<BiQueryHistory> page, Map<String, Object> params) {
        return mapper.selectPageByParams(page, params);
    }

    @Override
    public int cleanOldRecords(Integer days) {
        return mapper.cleanOldRecords(days);
    }
}
