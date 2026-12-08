package com.thinkkit.sysModule.sysPersonalFile.infrastructure.persistence;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.page.Paged;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysPersonalFile.domain.PersonalFile;
import com.thinkkit.sysModule.sysPersonalFile.domain.PersonalFileRepository;
import com.thinkkit.sysModule.sysPersonalFile.infrastructure.mapper.PersonalFileMapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Repository;

/**
 * 个人文件仓储实现（MyBatis-Plus）
 */
@Repository
@RequiredArgsConstructor
public class PersonalFileRepositoryImpl implements PersonalFileRepository {

    private final Scd2Template scd2;

    private final PersonalFileMapper personalFileMapper;

    @Override
    public PersonalFile findByCode(String code) {
        return personalFileMapper.selectByCode(code);
    }

    @Override
    public Paged<PersonalFile> page(String keyword, String userCode, int pageNo, int size) {
        var wrapper = new MPJLambdaWrapper<PersonalFile>()
                .eq(PersonalFile::getDeleted, false)
                .eq(PersonalFile::getCreateByCode, userCode);
        if (StringUtils.isNotBlank(keyword)) {
            wrapper.like(PersonalFile::getRemark, keyword);
        }
        wrapper.orderByDesc(PersonalFile::getCreateTime);

        var result = personalFileMapper.selectPage(new Page<>(pageNo, size), wrapper);
        return Paged.of(result.getRecords(), result.getTotal());
    }

    @Override
    public void insert(PersonalFile file) {
        personalFileMapper.insert(file);
    }

    @Override
    public void update(PersonalFile old, PersonalFile next) {
        scd2.update(old, next);
    }

    @Override
    public void delete(PersonalFile file) {
        personalFileMapper.deleteById(file.getId());
    }
}
