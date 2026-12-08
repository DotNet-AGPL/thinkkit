package com.thinkkit.sysModule.sysPersonalFile.infrastructure.mapper;

import com.github.yulichang.base.MPJBaseMapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.sysModule.sysPersonalFile.domain.PersonalFile;
import org.apache.ibatis.annotations.Mapper;

/**
 * 个人文件 Mapper
 */
@Mapper
public interface PersonalFileMapper extends MPJBaseMapper<PersonalFile> {

    /**
     * 根据编码查询
     *
     * @param code 编码
     * @return 个人文件
     */
    default PersonalFile selectByCode(String code) {
        return selectOne(new MPJLambdaWrapper<PersonalFile>()
                .eq(PersonalFile::getCode, code)
                .eq(PersonalFile::getDeleted, false));
    }
}
