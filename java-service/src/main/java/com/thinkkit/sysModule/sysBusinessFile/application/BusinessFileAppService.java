package com.thinkkit.sysModule.sysBusinessFile.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysBusinessFile.domain.BusinessFile;
import com.thinkkit.sysModule.sysBusinessFile.domain.BusinessFileRepository;
import com.thinkkit.sysModule.sysBusinessFile.dto.BusinessFileManageDto;
import com.thinkkit.sysModule.sysBusinessFile.vo.BusinessFileManageVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

/**
 * 业务文件应用服务（编排 + 事务 + DTO/VO 映射）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BusinessFileAppService {

    private final BusinessFileRepository businessFileRepository;

    /**
     * 分页查询
     */
    public Page<BusinessFileManageVo.PageVo> getPage(int page, int size, String keyword) {
        var safePage = Math.max(page, 1);
        var safeSize = Math.min(Math.max(size, 1), 500);

        var paged = businessFileRepository.page(keyword, safePage, safeSize);
        var voPage = new Page<BusinessFileManageVo.PageVo>(safePage, safeSize, paged.total());
        voPage.setRecords(paged.records().stream().map(this::toVO).collect(Collectors.toList()));
        return voPage;
    }

    /**
     * 按编码获取详情
     */
    public BusinessFileManageVo.PageVo getDetailByCode(String code) {
        return toVO(requireByCode(code));
    }

    /**
     * 创建
     */
    @Transactional(rollbackFor = Exception.class)
    public BusinessFileManageVo.PageVo create(BusinessFileManageDto.SaveDto dto) {
        var entity = new BusinessFile();
        entity.setCode(entity.generateCode());
        entity.setFileData(dto.getFileData());
        entity.setRemark(dto.getRemark());
        businessFileRepository.insert(entity);
        log.info("业务文件创建成功: {}", entity.getCode());
        return toVO(entity);
    }

    /**
     * 更新（SCD2 关旧开新）
     */
    @Transactional(rollbackFor = Exception.class)
    public BusinessFileManageVo.PageVo update(String code, BusinessFileManageDto.SaveDto dto) {
        var entity = requireByCode(code);
        var next = entity.copy();
        next.setFileData(dto.getFileData());
        next.setRemark(dto.getRemark());
        businessFileRepository.update(entity, next);
        log.info("业务文件更新成功: {}", code);
        return toVO(next);
    }

    /**
     * 删除（逻辑删除）
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String code) {
        var entity = requireByCode(code);
        businessFileRepository.delete(entity);
        log.info("业务文件删除成功: {}", code);
    }

    private BusinessFile requireByCode(String code) {
        var entity = businessFileRepository.findByCode(code);
        if (entity == null) {
            throw new BusinessException(404, "业务文件不存在");
        }
        return entity;
    }

    private BusinessFileManageVo.PageVo toVO(BusinessFile entity) {
        return new BusinessFileManageVo.PageVo()
                .setId(entity.getId())
                .setCode(entity.getCode())
                .setFileData(entity.getFileData())
                .setRemark(entity.getRemark())
                .setCreateTime(entity.getCreateTime());
    }
}
