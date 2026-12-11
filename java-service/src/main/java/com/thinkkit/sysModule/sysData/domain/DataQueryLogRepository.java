package com.thinkkit.sysModule.sysData.domain;

import com.thinkkit.common.page.Paged;
import com.thinkkit.common.repository.BaseRepository;

/**
 * 数据管理执行日志仓储。
 */
public interface DataQueryLogRepository extends BaseRepository<DataQueryLog> {

    /**
     * 按时间倒序分页（执行历史）。
     */
    Paged<DataQueryLog> findHistory(int page, int size);
}
