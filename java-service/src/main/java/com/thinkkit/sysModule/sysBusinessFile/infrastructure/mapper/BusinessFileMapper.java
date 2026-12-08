package com.thinkkit.sysModule.sysBusinessFile.infrastructure.mapper;

import com.github.yulichang.base.MPJBaseMapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.sysModule.sysBusinessFile.domain.BusinessFile;
import org.apache.ibatis.annotations.Mapper;

/**
 * 业务文件 Mapper
 */
@Mapper
public interface BusinessFileMapper extends MPJBaseMapper<BusinessFile> {

    /**
     * 根据编码查询
     *
     * @param code 编码
     * @return 业务文件
     */
    default BusinessFile selectByCode(String code) {
        return selectOne(new MPJLambdaWrapper<BusinessFile>()
                .eq(BusinessFile::getCode, code)
                .eq(BusinessFile::getDeleted, false));
    }
}
