package com.thinkkit.sysModule.sysData.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.page.Paged;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysData.domain.DataQueryLog;
import com.thinkkit.sysModule.sysData.domain.DataQueryLogRepository;
import com.thinkkit.sysModule.sysData.infrastructure.mapper.DataQueryLogMapper;
import org.springframework.stereotype.Repository;

/**
 * 数据管理执行日志仓储实现。
 */
@Repository
public class DataQueryLogRepositoryImpl
        extends BaseRepositoryImpl<DataQueryLog, DataQueryLogMapper>
        implements DataQueryLogRepository {

    public DataQueryLogRepositoryImpl(DataQueryLogMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public Paged<DataQueryLog> findHistory(int page, int size) {
        var safePage = Math.max(page, 1);
        var safeSize = Math.min(Math.max(size, 1), 100);

        var wrapper = new QueryWrapper<DataQueryLog>()
                .eq("deleted", false)
                .orderByDesc("id");

        var result = mapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        return Paged.of(result.getRecords(), result.getTotal());
    }
}
