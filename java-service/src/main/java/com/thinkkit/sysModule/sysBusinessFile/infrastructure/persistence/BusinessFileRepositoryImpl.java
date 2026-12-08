package com.thinkkit.sysModule.sysBusinessFile.infrastructure.persistence;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.page.Paged;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysBusinessFile.domain.BusinessFile;
import com.thinkkit.sysModule.sysBusinessFile.domain.BusinessFileRepository;
import com.thinkkit.sysModule.sysBusinessFile.infrastructure.mapper.BusinessFileMapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Repository;

/**
 * 业务文件仓储实现（MyBatis-Plus）
 */
@Repository
@RequiredArgsConstructor
public class BusinessFileRepositoryImpl implements BusinessFileRepository {

    private final Scd2Template scd2;

    private final BusinessFileMapper businessFileMapper;

    @Override
    public BusinessFile findByCode(String code) {
        return businessFileMapper.selectByCode(code);
    }

    @Override
    public Paged<BusinessFile> page(String keyword, int pageNo, int size) {
        var wrapper = new MPJLambdaWrapper<BusinessFile>().eq(BusinessFile::getDeleted, false);
        if (StringUtils.isNotBlank(keyword)) {
            wrapper.like(BusinessFile::getRemark, keyword);
        }
        wrapper.orderByDesc(BusinessFile::getCreateTime);

        var result = businessFileMapper.selectPage(new Page<>(pageNo, size), wrapper);
        return Paged.of(result.getRecords(), result.getTotal());
    }

    @Override
    public void insert(BusinessFile file) {
        businessFileMapper.insert(file);
    }

    @Override
    public void update(BusinessFile old, BusinessFile next) {
        scd2.update(old, next);
    }

    @Override
    public void delete(BusinessFile file) {
        businessFileMapper.deleteById(file.getId());
    }
}
