package com.thinkkit.sysModule.sysPersonalFile.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysPersonalFile.domain.PersonalFile;
import com.thinkkit.sysModule.sysPersonalFile.domain.PersonalFileRepository;
import com.thinkkit.sysModule.sysPersonalFile.dto.PersonalFileManageDto;
import com.thinkkit.sysModule.sysPersonalFile.vo.PersonalFileManageVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 个人文件应用服务（按创建人隔离）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PersonalFileAppService {

    private final PersonalFileRepository personalFileRepository;

    /**
     * 分页查询（仅当前用户）
     */
    public Page<PersonalFileManageVo.PageVo> getPage(int page, int size, String keyword, String userCode) {
        var safePage = Math.max(page, 1);
        var safeSize = Math.min(Math.max(size, 1), 500);
        if (userCode == null) {
            return new Page<PersonalFileManageVo.PageVo>(safePage, safeSize, 0);
        }

        var paged = personalFileRepository.page(keyword, userCode, safePage, safeSize);
        var voPage = new Page<PersonalFileManageVo.PageVo>(safePage, safeSize, paged.total());
        voPage.setRecords(paged.records().stream().map(this::toVO).collect(Collectors.toList()));
        return voPage;
    }

    /**
     * 按编码获取详情（仅本人）
     */
    public PersonalFileManageVo.PageVo getDetailByCode(String code, String userCode) {
        return toVO(getOwned(code, userCode));
    }

    /**
     * 创建
     */
    @Transactional(rollbackFor = Exception.class)
    public PersonalFileManageVo.PageVo create(PersonalFileManageDto.SaveDto dto, String userCode) {
        if (userCode == null) {
            throw new BusinessException(401, "未授权访问");
        }
        var entity = new PersonalFile();
        entity.setCode(entity.generateCode());
        entity.setFileData(dto.getFileData());
        entity.setRemark(dto.getRemark());
        entity.setCreateByCode(userCode);
        personalFileRepository.insert(entity);
        log.info("个人文件创建成功: {}", entity.getCode());
        return toVO(entity);
    }

    /**
     * 更新（仅本人，SCD2 关旧开新）
     */
    @Transactional(rollbackFor = Exception.class)
    public PersonalFileManageVo.PageVo update(String code, PersonalFileManageDto.SaveDto dto, String userCode) {
        var entity = getOwned(code, userCode);
        var next = entity.copy();
        next.setFileData(dto.getFileData());
        next.setRemark(dto.getRemark());
        personalFileRepository.update(entity, next);
        log.info("个人文件更新成功: {}", code);
        return toVO(next);
    }

    /**
     * 删除（逻辑删除，仅本人）
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String code, String userCode) {
        var entity = getOwned(code, userCode);
        personalFileRepository.delete(entity);
        log.info("个人文件删除成功: {}", code);
    }

    private PersonalFile getOwned(String code, String userCode) {
        var entity = personalFileRepository.findByCode(code);
        if (entity == null || userCode == null || !Objects.equals(entity.getCreateByCode(), userCode)) {
            throw new BusinessException(404, "个人文件不存在");
        }
        return entity;
    }

    private PersonalFileManageVo.PageVo toVO(PersonalFile entity) {
        return new PersonalFileManageVo.PageVo()
                .setId(entity.getId())
                .setCode(entity.getCode())
                .setFileData(entity.getFileData())
                .setRemark(entity.getRemark())
                .setCreateTime(entity.getCreateTime());
    }
}
