package com.thinkkit.sysModule.sysAi.application.tools.descriptors;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.sysModule.sysAi.application.tools.AggregateQueryBase;
import com.thinkkit.sysModule.sysAi.application.tools.ValueFilter;
import com.thinkkit.sysModule.sysNotice.domain.Notice;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 公告聚合
 */
public class NoticeAggregate extends AggregateQueryBase<Notice> {

    public NoticeAggregate(MPJBaseMapper<Notice> mapper) {
        super(mapper);
    }

    @Override
    public String name() {
        return "notice";
    }

    @Override
    public String description() {
        return "查询公告。字段：code/title/content/noticeType/level/isTop/status/publishTime/expireTime/createTime。"
               + "过滤：title（~前缀模糊）、code，publishTime/expireTime（From/To 后缀），noticeType/level（枚举）、isTop/status（布尔）。";
    }

    @Override
    protected Map<String, Function<Notice, Object>> projectors() {
        var map = new LinkedHashMap<String, Function<Notice, Object>>();
        map.put("code", Notice::getCode);
        map.put("title", Notice::getTitle);
        map.put("content", Notice::getContent);
        map.put("noticeType", x -> x.getNoticeType() == null ? null : x.getNoticeType().name());
        map.put("level", x -> x.getLevel() == null ? null : x.getLevel().name());
        map.put("isTop", Notice::getIsTop);
        map.put("status", Notice::getStatus);
        map.put("publishTime", Notice::getPublishTime);
        map.put("expireTime", Notice::getExpireTime);
        map.put("createTime", Notice::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, SFunction<Notice, ?>> textFilters() {
        var map = new LinkedHashMap<String, SFunction<Notice, ?>>();
        map.put("code", Notice::getCode);
        map.put("title", Notice::getTitle);
        return map;
    }

    @Override
    protected Map<String, SFunction<Notice, ?>> dateFilters() {
        var map = new LinkedHashMap<String, SFunction<Notice, ?>>();
        map.put("publishTime", Notice::getPublishTime);
        map.put("expireTime", Notice::getExpireTime);
        map.put("createTime", Notice::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, ValueFilter<Notice>> fieldFilters() {
        var map = new LinkedHashMap<String, ValueFilter<Notice>>();
        map.put("noticeType", ValueFilter.ofEnum(Notice.NoticeType.class, Notice::getNoticeType));
        map.put("level", ValueFilter.ofEnum(Notice.Level.class, Notice::getLevel));
        map.put("isTop", ValueFilter.ofBool(Notice::getIsTop));
        map.put("status", ValueFilter.ofBool(Notice::getStatus));
        return map;
    }

    @Override
    protected List<String> defaultFields() {
        return List.of("code", "title", "noticeType", "publishTime");
    }

    @Override
    protected Class<? extends BaseEntity> entityType() {
        return Notice.class;
    }
}
