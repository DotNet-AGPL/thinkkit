package com.thinkkit.sysModule.sysBiReport.infrastructure.mapper;

import cn.hutool.json.JSONObject;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.sysModule.sysBiReport.domain.BiQueryHistory;
import com.thinkkit.sysModule.sysBiReport.domain.BiReport;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysBiReport.vo.BiReportManageVo;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BI查询历史 Mapper接口
 **/
@Mapper
public interface BiQueryHistoryMapper extends MPJBaseMapper<BiQueryHistory> {

    /**
     * 按报表编码聚合查看统计（查看次数 + 最后查看时间）
     *
     * <p>报表表已不维护计数列，统计一律来自查询流水。</p>
     *
     * @param reportCodes 报表编码集合
     * @return [{reportCode, viewCount, lastViewTime}]
     */
    default List<Map<String, Object>> selectViewStats(java.util.Collection<String> reportCodes) {
        if (CollectionUtils.isEmpty(reportCodes)) {
            return List.of();
        }
        var wrapper = new MPJLambdaWrapper<BiQueryHistory>()
                .selectAs(BiQueryHistory::getReportCode, "reportCode")
                .selectCount(BiQueryHistory::getId, "viewCount")
                .selectMax(BiQueryHistory::getStartTime, "lastViewTime")
                .in(BiQueryHistory::getReportCode, reportCodes)
                .groupBy(BiQueryHistory::getReportCode);
        return selectMaps(wrapper);
    }

    /**
     * 分页查询某报表的查看/导出流水
     */
    default IPage<BiQueryHistory> selectHistoryPage(String reportCode, int pageNum, int pageSize,
                                                   LocalDateTime start, LocalDateTime end, Boolean isExport) {
        var wrapper = new MPJLambdaWrapper<BiQueryHistory>()
                .eq(BiQueryHistory::getReportCode, reportCode)
                .ge(start != null, BiQueryHistory::getStartTime, start)
                .lt(end != null, BiQueryHistory::getStartTime, end)
                .eq(isExport != null, BiQueryHistory::getIsExport, isExport)
                .orderByDesc(BiQueryHistory::getStartTime);
        return selectPage(new Page<>(Math.max(pageNum, 1), Math.min(Math.max(pageSize, 1), 500)), wrapper);
    }

    /**
     * 根据报表编码查询历史记录
     *
     * @param reportCode 报表编码
     * @param limit    限制条数
     * @return 历史记录列表
     */
    default List<BiQueryHistory> selectByReportCode(String reportCode, Integer limit) {
        var wrapper = new MPJLambdaWrapper<BiQueryHistory>()
                .eq(BiQueryHistory::getReportCode, reportCode)
                .eq(BiQueryHistory::getDeleted, false)
                .orderByDesc(BiQueryHistory::getStartTime);

        if (limit != null) {
           return this.selectPage(new Page<>(1, limit, false), wrapper).getRecords();
        }

        return selectList(wrapper);
    }

    /**
     * 根据用户编码查询历史记录
     *
     * @param userCode 用户编码
     * @param limit  限制条数
     * @return 历史记录列表
     */
    default List<BiQueryHistory> selectByUserCode(String userCode, Integer limit) {
        var wrapper = new MPJLambdaWrapper<BiQueryHistory>()
                .eq(BiQueryHistory::getQueryUserCode, userCode)
                .eq(BiQueryHistory::getDeleted, false)
                .orderByDesc(BiQueryHistory::getStartTime);

        if (limit != null) {
            return this.selectPage(new Page<>(1, limit, false), wrapper).getRecords();
        }

        return selectList(wrapper);
    }

    /**
     * 查询用户的最近查询报表列表
     *
     * @param userCode 用户编码
     * @param limit  限制条数
     * @return 报表信息列表
     */
    default List<Map<String, Object>> selectRecentReportsByUser(String userCode, Integer limit) {
        var wrapper = new MPJLambdaWrapper<BiQueryHistory>()
            .select(BiQueryHistory::getReportCode)
            .select(BiQueryHistory::getReportName)
            .selectAs(BiReport::getReportType, "reportType")
            .selectAs(BiReport::getReportIcon, "reportIcon")
            .selectMax(BiQueryHistory::getStartTime, "lastQueryTime")
            .selectCount(BiQueryHistory::getId, "queryCount")
            .leftJoin(BiReport.class, BiReport::getCode, BiQueryHistory::getReportCode)
            .eq(BiQueryHistory::getQueryUserCode, userCode)
            .eq(BiQueryHistory::getDeleted, false)
            .and(w -> w.eq(BiReport::getDeleted, false).or().isNull(BiReport::getDeleted))
            .groupBy(BiQueryHistory::getReportCode, BiQueryHistory::getReportName);

        wrapper.orderByDesc("lastQueryTime");

        if (limit != null) {
            return this.selectMapsPage(new Page<>(1, limit, false), wrapper).getRecords();
        }

        return selectMaps(wrapper);
    }

    /**
     * 统计报表查询次数
     *
     * @param reportCode 报表编码
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 查询次数
     */
    default Long countByReportCodeAndTimeRange(String reportCode, LocalDateTime startTime, LocalDateTime endTime) {
        var wrapper = new MPJLambdaWrapper<BiQueryHistory>()
                .eq(BiQueryHistory::getReportCode, reportCode)
                .eq(BiQueryHistory::getDeleted, false);

        if (startTime != null) {
            wrapper.ge(BiQueryHistory::getStartTime, startTime);
        }
        if (endTime != null) {
            wrapper.le(BiQueryHistory::getStartTime, endTime);
        }

        return selectCount(wrapper);
    }

    /**
     * 统计查询成功率
     *
     * @param reportCode 报表编码
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 统计结果
     */
    default BiReportManageVo.StatisticsVo statisticsByReportCode(String reportCode, LocalDateTime startTime, LocalDateTime endTime) {
        var mainWrapper = new MPJLambdaWrapper<BiQueryHistory>()
                .selectCount(BiQueryHistory::getId, "totalCount")
                .selectSum(BiQueryHistory::getResultCount, "totalResultCount")
                .selectAvg(BiQueryHistory::getExecutionTime, "avgExecutionTime")
                .eq(BiQueryHistory::getReportCode, reportCode)
                .eq(BiQueryHistory::getDeleted, false);

        var failWrapper = new MPJLambdaWrapper<BiQueryHistory>()
                .selectCount(BiQueryHistory::getId, "failCount")
                .eq(BiQueryHistory::getReportCode, reportCode)
                .eq(BiQueryHistory::getQueryResult, BiQueryHistory.QueryResult.FAILED)
                .eq(BiQueryHistory::getDeleted, false);

        var exportWrapper = new MPJLambdaWrapper<BiQueryHistory>()
                .selectCount(BiQueryHistory::getId, "exportCount")
                .eq(BiQueryHistory::getReportCode, reportCode)
                .eq(BiQueryHistory::getIsExport, true)
                .eq(BiQueryHistory::getDeleted, false);

        if (startTime != null) {
            mainWrapper.ge(BiQueryHistory::getStartTime, startTime);
            failWrapper.ge(BiQueryHistory::getStartTime, startTime);
            exportWrapper.ge(BiQueryHistory::getStartTime, startTime);
        }
        if (endTime != null) {
            mainWrapper.le(BiQueryHistory::getStartTime, endTime);
            failWrapper.le(BiQueryHistory::getStartTime, endTime);
            exportWrapper.le(BiQueryHistory::getStartTime, endTime);
        }

        var mainMap = selectMaps(mainWrapper).stream().findFirst().orElse(new HashMap<>());

        var failMap = selectMaps(failWrapper).stream().findFirst().orElse(new HashMap<>());

        var exportMap = selectMaps(exportWrapper).stream().findFirst().orElse(new HashMap<>());

        var result = new BiReportManageVo.StatisticsVo();
        result.setTotalCount(MapUtils.getLong(mainMap, "totalCount", 0L));
        result.setTotalResultCount(MapUtils.getLong(mainMap, "totalResultCount", 0L));
        result.setAvgExecutionTime(new JSONObject(mainMap).getLocalDateTime("avgExecutionTime", null));
        result.setFailCount(MapUtils.getLong(failMap, "failCount", 0L));
        result.setExportCount(MapUtils.getLong(exportMap, "exportCount", 0L));

        return result;
    }

    /**
     * 统计平均执行时间
     *
     * @param reportCode 报表编码
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 平均执行时间(毫秒)
     */
    default Double avgExecutionTime(String reportCode, LocalDateTime startTime, LocalDateTime endTime) {
        var queryWrapper = new MPJLambdaWrapper<BiQueryHistory>();

        // 条件
        queryWrapper.eq(BiQueryHistory::getReportCode, reportCode);
        queryWrapper.eq(BiQueryHistory::getQueryResult, BiQueryHistory.QueryResult.SUCCESS);
        queryWrapper.eq(BiQueryHistory::getDeleted, false);

        // 时间范围
        if (startTime != null) {
            queryWrapper.eq(BiQueryHistory::getStartTime, startTime);
        }
        if (endTime != null) {
            queryWrapper.le(BiQueryHistory::getStartTime, endTime);
        }

        queryWrapper.selectAvg(BiQueryHistory::getExecutionTime,"avgTime");

        //queryWrapper.select("AVG(execution_time) AS avgTime".replace("execution_time", MybatisPlusUtils.getTableField(BiQueryHistory.class, m->m.getExecutionTime())));

        // 查询
        var maps = selectMaps(queryWrapper);

        return CollectionUtils.isNotEmpty(maps) ? MapUtils.getDouble(maps.getFirst(),"avgTime", 0d) : 0;
    }

    /**
     * 分页查询查询历史
     *
     * @param page   分页参数
     * @param params 查询参数
     * @return 分页结果
     */
    default IPage<BiQueryHistory> selectPageByParams(Page<BiQueryHistory> page, Map<String, Object> params) {
        var wrapper = new MPJLambdaWrapper<BiQueryHistory>().eq(BiQueryHistory::getDeleted, false);

        if (params != null) {
            if (params.get("reportCode") != null && !params.get("reportCode").toString().isEmpty()) {
                wrapper.eq(BiQueryHistory::getReportCode, params.get("reportCode"));
            }
            if (params.get("queryUserCode") != null) {
                wrapper.eq(BiQueryHistory::getQueryUserCode, params.get("queryUserCode"));
            }
            if (params.get("queryUserName") != null && !params.get("queryUserName").toString().isEmpty()) {
                wrapper.like(BiQueryHistory::getQueryUserName, params.get("queryUserName"));
            }
            if (params.get("queryResult") != null) {
                wrapper.eq(BiQueryHistory::getQueryResult, params.get("queryResult"));
            }
            if (params.get("isExport") != null) {
                wrapper.eq(BiQueryHistory::getIsExport, params.get("isExport"));
            }
            if (params.get("startTimeBegin") != null) {
                wrapper.ge(BiQueryHistory::getStartTime, params.get("startTimeBegin"));
            }
            if (params.get("startTimeEnd") != null) {
                wrapper.le(BiQueryHistory::getStartTime, params.get("startTimeEnd"));
            }
        }
        wrapper.orderByDesc(BiQueryHistory::getStartTime);
        return selectPage(page, wrapper);
    }

    /**
     * 清理指定天数之前的历史记录
     *
     * @param days 天数
     * @return 删除条数
     */
    default int cleanOldRecords(Integer days) {
        return delete(new MPJLambdaWrapper<BiQueryHistory>()
                .le(BiQueryHistory::getCreateTime, LocalDateTime.now().minusDays(days)));
    }
}
