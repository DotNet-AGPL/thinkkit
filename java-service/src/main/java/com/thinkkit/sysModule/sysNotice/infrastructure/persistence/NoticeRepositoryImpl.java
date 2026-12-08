package com.thinkkit.sysModule.sysNotice.infrastructure.persistence;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.page.Paged;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysNotice.domain.Notice;
import com.thinkkit.sysModule.sysNotice.domain.NoticeQuery;
import com.thinkkit.sysModule.sysNotice.domain.NoticeRepository;
import com.thinkkit.sysModule.sysNotice.infrastructure.mapper.NoticeMapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 公告仓储实现（MyBatis-Plus）。
 * <p>所有 Wrapper / Page / SQL 片段都收敛在本类，领域层与仓储接口不感知 MyBatis-Plus。</p>
 */
@Repository
@RequiredArgsConstructor
public class NoticeRepositoryImpl implements NoticeRepository {

    private final Scd2Template scd2;

    private final NoticeMapper noticeMapper;

    @Override
    public Notice findByCode(String code) {
        return noticeMapper.selectByCode(code);
    }

    @Override
    public Paged<Notice> findPage(NoticeQuery query, int pageNo, int size) {
        var wrapper = new MPJLambdaWrapper<Notice>().eq(Notice::getDeleted, false);
        applyCommonFilters(wrapper, query);

        wrapper.orderByDesc(Notice::getIsTop)
                .orderByAsc(Notice::getSort)
                .orderByDesc(Notice::getCreateTime);

        var result = noticeMapper.selectPage(new Page<>(pageNo, size), wrapper);
        return Paged.of(result.getRecords(), result.getTotal());
    }

    @Override
    public List<Notice> findPublished(int limit) {
        var safeLimit = Math.min(Math.max(limit, 1), 50);
        var wrapper = buildPublishedWrapper();
        wrapper.orderByDesc(Notice::getIsTop)
                .orderByDesc(Notice::getPublishTime)
                .orderByDesc(Notice::getCreateTime)
                .last("LIMIT " + safeLimit);
        return noticeMapper.selectList(wrapper);
    }

    @Override
    public Paged<Notice> findPublishedPage(NoticeQuery query, int pageNo, int size) {
        var wrapper = buildPublishedWrapper();
        applyCommonFilters(wrapper, query);

        var start = query.startDate();
        if (start != null) {
            wrapper.apply("COALESCE(publish_time, create_time) >= {0}", start.atStartOfDay());
        }
        var end = query.endDate();
        if (end != null) {
            wrapper.apply("COALESCE(publish_time, create_time) < {0}", end.plusDays(1).atStartOfDay());
        }

        wrapper.orderByDesc(Notice::getIsTop)
                .orderByDesc(Notice::getPublishTime)
                .orderByDesc(Notice::getCreateTime);

        var result = noticeMapper.selectPage(new Page<>(pageNo, size), wrapper);
        return Paged.of(result.getRecords(), result.getTotal());
    }

    @Override
    public void insert(Notice notice) {
        noticeMapper.insert(notice);
    }

    @Override
    public void update(Notice old, Notice next) {
        // SCD2：旧版本写 valid_to，插入同 uid 的新版本（不物理覆盖）
        scd2.update(old, next);
    }

    @Override
    public void delete(Notice notice) {
        noticeMapper.deleteById(notice.getId());
    }

    // ==================== 查询构造 ====================

    private MPJLambdaWrapper<Notice> buildPublishedWrapper() {
        var now = LocalDateTime.now();
        return new MPJLambdaWrapper<Notice>()
                .eq(Notice::getDeleted, false)
                .eq(Notice::getStatus, true)
                .and(w -> w.isNull(Notice::getPublishTime).or().le(Notice::getPublishTime, now))
                .and(w -> w.isNull(Notice::getExpireTime).or().ge(Notice::getExpireTime, now));
    }

    private void applyCommonFilters(MPJLambdaWrapper<Notice> wrapper, NoticeQuery query) {
        if (query == null) {
            return;
        }
        if (StringUtils.isNotBlank(query.keyword())) {
            wrapper.like(Notice::getTitle, query.keyword());
        }
        if (query.noticeType() != null) {
            wrapper.eq(Notice::getNoticeType, query.noticeType());
        }
        if (query.status() != null) {
            wrapper.eq(Notice::getStatus, query.status());
        }
    }
}
