package com.thinkkit.sysModule.sysBiReport.infrastructure.mapper;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysBiReport.domain.BiReport;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.List;

/**
 * BI报表 Mapper接口
 **/
@Mapper
public interface BiReportMapper extends MPJBaseMapper<BiReport> {

    /**
     * 根据报表编码查询
     *
     * @param reportCode 报表编码
     * @return 报表配置
     */
    default BiReport selectByReportCode(String reportCode) {
        var wrapper = new MPJLambdaWrapper<BiReport>()
                .eq(BiReport::getCode, reportCode)
                .eq(BiReport::getDeleted, false);
        return selectOne(wrapper);
    }

    /**
     * 查询所有启用的报表
     *
     * @return 报表列表
     */
    default List<BiReport> selectAllEnabled() {
        var wrapper = new MPJLambdaWrapper<BiReport>()
                .eq(BiReport::getStatus, BiReport.Status.ENABLED)
                .orderByAsc(BiReport::getSort)
                .orderByDesc(BiReport::getCreateTime);
        return selectList(wrapper);
    }

    /**
     * 根据数据表名查询报表列表
     *
     * @param dataTableName 数据表名
     * @return 报表列表
     */
    default List<BiReport> selectByDataTableName(String dataTableName) {
        var wrapper = new MPJLambdaWrapper<BiReport>()
                .eq(BiReport::getDataTableName, dataTableName)
                .eq(BiReport::getDeleted, false)
                .orderByAsc(BiReport::getSort)
                .orderByDesc(BiReport::getCreateTime);
        return selectList(wrapper);
    }

    /**
     * 检查报表编码是否存在
     *
     * @param code 报表编码
     * @param excludeId  排除的ID
     * @return 是否存在
     */
    default boolean existsByReportCode(String code, Long excludeId) {
        var wrapper = new MPJLambdaWrapper<BiReport>()
                .eq(BiReport::getCode, code)
                .ne(excludeId != null, BiReport::getId, excludeId);
        return selectCount(wrapper) > 0;
    }
}
