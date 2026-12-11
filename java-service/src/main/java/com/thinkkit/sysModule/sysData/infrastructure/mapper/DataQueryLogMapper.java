package com.thinkkit.sysModule.sysData.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.thinkkit.sysModule.sysData.domain.DataQueryLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据管理执行日志 Mapper。
 */
@Mapper
public interface DataQueryLogMapper extends BaseMapper<DataQueryLog> {
}
