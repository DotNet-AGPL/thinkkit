package com.thinkkit.sysModule.sysBiReport.infrastructure.persistence;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysBiReport.domain.BiReport;
import com.thinkkit.sysModule.sysBiReport.domain.BiReportQuery;
import com.thinkkit.sysModule.sysBiReport.domain.BiReportRepository;
import com.thinkkit.sysModule.sysBiReport.infrastructure.mapper.BiReportMapper;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** BiReport 仓储实现 */
@Repository
public class BiReportRepositoryImpl extends BaseRepositoryImpl<BiReport, BiReportMapper> implements BiReportRepository {

    public BiReportRepositoryImpl(BiReportMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public BiReport selectByReportCode(String reportCode) {
        return mapper.selectByReportCode(reportCode);
    }

    @Override
    public List<BiReport> selectAllEnabled() {
        return mapper.selectAllEnabled();
    }

    @Override
    public List<BiReport> selectByDataTableName(String dataTableName) {
        return mapper.selectByDataTableName(dataTableName);
    }

    @Override
    public boolean existsByReportCode(String code, Long excludeId) {
        return mapper.existsByReportCode(code, excludeId);
    }

    @Override
    public IPage<BiReport> page(BiReportQuery query, int pageNo, int size) {
        var wrapper = new MPJLambdaWrapper<BiReport>()
                .like(query != null && StringUtils.isNotBlank(query.code()), BiReport::getCode, query == null ? null : query.code())
                .like(query != null && StringUtils.isNotBlank(query.reportName()), BiReport::getReportName, query == null ? null : query.reportName())
                .eq(query != null && query.reportType() != null, BiReport::getReportType, query == null ? null : query.reportType())
                .eq(query != null && StringUtils.isNotBlank(query.dataTableName()), BiReport::getDataTableName, query == null ? null : query.dataTableName())
                .eq(query != null && StringUtils.isNotBlank(query.tableName()), BiReport::getTableName, query == null ? null : query.tableName())
                .eq(query != null && query.status() != null, BiReport::getStatus, query == null ? null : query.status())
                .orderByAsc(BiReport::getSort).orderByDesc(BiReport::getCreateTime);
        return mapper.selectPage(new Page<>(pageNo, size), wrapper);
    }
}