package com.thinkkit.sysModule.sysNotice.infrastructure.mapper;

import com.github.yulichang.base.MPJBaseMapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.sysModule.sysNotice.domain.Notice;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统公告 Mapper
 */
@Mapper
public interface NoticeMapper extends MPJBaseMapper<Notice> {

    /**
     * 根据编码查询公告
     *
     * @param code 编码
     * @return 公告
     */
    default Notice selectByCode(String code) {
        return selectOne(new MPJLambdaWrapper<Notice>()
                .eq(Notice::getCode, code)
                .eq(Notice::getDeleted, false));
    }
}
