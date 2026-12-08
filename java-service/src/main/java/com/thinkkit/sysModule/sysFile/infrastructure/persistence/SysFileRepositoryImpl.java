package com.thinkkit.sysModule.sysFile.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.page.Paged;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysFile.domain.SysFile;
import com.thinkkit.sysModule.sysFile.domain.SysFileQuery;
import com.thinkkit.sysModule.sysFile.domain.SysFileRepository;
import com.thinkkit.sysModule.sysFile.infrastructure.mapper.SysFileMapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Repository;

/**
 * 系统文件仓储实现（MyBatis-Plus）
 */
@Repository
@RequiredArgsConstructor
public class SysFileRepositoryImpl implements SysFileRepository {

    private final Scd2Template scd2;

    private final SysFileMapper sysFileMapper;

    @Override
    public SysFile findById(Long id) {
        var file = sysFileMapper.selectById(id);
        return file == null || Boolean.TRUE.equals(file.getDeleted()) ? null : file;
    }

    @Override
    public SysFile findByCode(String code) {
        var wrapper = new LambdaQueryWrapper<SysFile>()
                .eq(SysFile::getCode, code)
                .eq(SysFile::getDeleted, false);
        return sysFileMapper.selectOne(wrapper);
    }

    @Override
    public Paged<SysFile> page(SysFileQuery query, int pageNo, int size) {
        var wrapper = new LambdaQueryWrapper<SysFile>()
                .eq(SysFile::getDeleted, false);

        if (StringUtils.isNotBlank(query.fileName())) {
            wrapper.like(SysFile::getFileName, query.fileName());
        }
        if (StringUtils.isNotBlank(query.fileType())) {
            wrapper.eq(SysFile::getFileType, query.fileType());
        }
        if (query.startDate() != null) {
            wrapper.ge(SysFile::getCreateTime, query.startDate().atStartOfDay());
        }
        if (query.endDate() != null) {
            wrapper.le(SysFile::getCreateTime, query.endDate().atTime(23, 59, 59));
        }
        wrapper.orderByDesc(SysFile::getCreateTime);

        var result = sysFileMapper.selectPage(new Page<>(pageNo, size), wrapper);
        return Paged.of(result.getRecords(), result.getTotal());
    }

    @Override
    public void insert(SysFile file) {
        sysFileMapper.insert(file);
    }

    @Override
    public void update(SysFile old, SysFile next) {
        scd2.update(old, next);
    }

    @Override
    public void delete(SysFile file) {
        sysFileMapper.deleteById(file.getId());
    }
}
