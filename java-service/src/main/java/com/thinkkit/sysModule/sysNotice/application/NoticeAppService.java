package com.thinkkit.sysModule.sysNotice.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.page.Paged;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysNotice.domain.Notice;
import com.thinkkit.sysModule.sysNotice.domain.NoticeQuery;
import com.thinkkit.sysModule.sysNotice.domain.NoticeRepository;
import com.thinkkit.sysModule.sysNotice.dto.NoticeManageDto;
import com.thinkkit.sysModule.sysNotice.vo.NoticeManageVo;
import com.thinkkit.sysModule.sysNotice.vo.NoticePortalVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 系统公告应用服务。
 * <p>职责：参数解析与校验、编排仓储、DTO/VO 映射、事务边界；
 * 持久化细节（Wrapper/SQL/SCD2 写路径）全部由 {@link NoticeRepository} 承担。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NoticeAppService {

    private final NoticeRepository noticeRepository;

    // ==================== 管理端 ====================

    /**
     * 分页查询（管理端）
     */
    public Page<NoticeManageVo.PageVo> getPage(int page, int size, String keyword, String noticeType, Boolean status) {
        var safeSize = Math.min(Math.max(size, 1), 500);
        var safePage = Math.max(page, 1);

        var query = NoticeQuery.of(keyword, parseAdminType(noticeType), status);
        var result = noticeRepository.findPage(query, safePage, safeSize);

        return toPage(result, safePage, safeSize);
    }

    /**
     * 按编码获取详情
     */
    public Notice getByCode(String code) {
        return noticeRepository.findByCode(code);
    }

    /**
     * 按编码获取详情 VO
     */
    public NoticeManageVo.DetailVo getDetailByCode(String code) {
        return toDetailVO(requireByCode(code));
    }

    /**
     * 创建公告
     */
    @Transactional(rollbackFor = Exception.class)
    public NoticeManageVo.DetailVo create(NoticeManageDto.SaveDto dto) {
        var notice = new Notice();
        applyDto(notice, dto);
        notice.setCode(notice.generateCode());
        noticeRepository.insert(notice);
        log.info("系统公告创建成功: {}", notice.getCode());
        return toDetailVO(notice);
    }

    /**
     * 更新公告（SCD2 关旧开新）
     */
    @Transactional(rollbackFor = Exception.class)
    public NoticeManageVo.DetailVo update(String code, NoticeManageDto.SaveDto dto) {
        var notice = requireByCode(code);
        var next = notice.copy();
        applyDto(next, dto);
        noticeRepository.update(notice, next);
        log.info("系统公告更新成功: {}", code);
        return toDetailVO(next);
    }

    /**
     * 切换状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(String code, Boolean status) {
        var notice = requireByCode(code);
        var next = notice.copy();
        next.setStatus(status);
        noticeRepository.update(notice, next);
    }

    /**
     * 删除公告（逻辑删除）
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String code) {
        var notice = requireByCode(code);
        noticeRepository.delete(notice);
        log.info("系统公告删除成功: {}", code);
    }

    // ==================== 门户端 ====================

    /**
     * 获取最新 N 条已发布公告
     */
    public List<NoticePortalVo> getPublished(Integer limit) {
        var safeLimit = limit == null ? 8 : Math.min(Math.max(limit, 1), 50);
        return noticeRepository.findPublished(safeLimit).stream()
                .map(this::toPortalVO)
                .collect(Collectors.toList());
    }

    /**
     * 分页获取已发布公告
     */
    public Page<NoticePortalVo> getPublishedPage(int page, int size, String keyword, String noticeType,
                                                 String startDate, String endDate) {
        var safePage = Math.max(page, 1);
        var safeSize = Math.min(Math.max(size, 1), 50);

        var query = NoticeQuery.ofPortal(keyword, parsePortalType(noticeType), parseDate(startDate), parseDate(endDate));
        var result = noticeRepository.findPublishedPage(query, safePage, safeSize);

        var voPage = new Page<NoticePortalVo>(safePage, safeSize, result.total());
        voPage.setRecords(result.records().stream().map(this::toPortalVO).collect(Collectors.toList()));
        return voPage;
    }

    // ==================== 辅助方法 ====================

    private Notice requireByCode(String code) {
        var notice = noticeRepository.findByCode(code);
        if (notice == null) {
            throw new BusinessException(404, "系统公告不存在");
        }
        return notice;
    }

    /**
     * 管理端类型解析：非空但非法时按「通知」处理（保持原有行为）
     */
    private Notice.NoticeType parseAdminType(String noticeType) {
        if (StringUtils.isBlank(noticeType)) {
            return null;
        }
        var type = Notice.NoticeType.getByValue(noticeType);
        return type != null ? type : Notice.NoticeType.NOTICE;
    }

    /**
     * 门户类型解析：非法值不参与过滤
     */
    private Notice.NoticeType parsePortalType(String noticeType) {
        return StringUtils.isBlank(noticeType) ? null : Notice.NoticeType.getByValue(noticeType);
    }

    private Page<NoticeManageVo.PageVo> toPage(Paged<Notice> paged, int pageNo, int size) {
        var voPage = new Page<NoticeManageVo.PageVo>(pageNo, size, paged.total());
        voPage.setRecords(paged.records().stream().map(this::toPageVO).collect(Collectors.toList()));
        return voPage;
    }

    private void applyDto(Notice notice, NoticeManageDto.SaveDto dto) {
        notice.setTitle(dto.getTitle() != null ? dto.getTitle() : "");
        notice.setContent(dto.getContent());

        var type = Notice.NoticeType.getByValue(dto.getNoticeType());
        notice.setNoticeType(type != null ? type : Notice.NoticeType.NOTICE);

        var level = Notice.Level.getByValue(dto.getLevel());
        notice.setLevel(level != null ? level : Notice.Level.NORMAL);

        notice.setIsTop(dto.getIsTop() != null ? dto.getIsTop() : false);
        notice.setSort(dto.getSort() != null ? dto.getSort() : 0);
        notice.setStatus(dto.getStatus() != null ? dto.getStatus() : true);
        notice.setPublishTime(dto.getPublishTime());
        notice.setExpireTime(dto.getExpireTime());
    }

    private LocalDate parseDate(String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        try {
            var text = value.trim();
            return LocalDate.parse(text.substring(0, Math.min(text.length(), 10)));
        } catch (Exception e) {
            log.warn("解析日期失败: {}", value);
            return null;
        }
    }

    private NoticeManageVo.PageVo toPageVO(Notice notice) {
        return new NoticeManageVo.PageVo()
                .setId(notice.getId())
                .setCode(notice.getCode())
                .setTitle(notice.getTitle())
                .setNoticeType(notice.getNoticeType() != null ? notice.getNoticeType().getValue() : null)
                .setLevel(notice.getLevel() != null ? notice.getLevel().getValue() : null)
                .setIsTop(notice.getIsTop())
                .setSort(notice.getSort())
                .setStatus(notice.getStatus())
                .setPublishTime(notice.getPublishTime())
                .setExpireTime(notice.getExpireTime())
                .setCreateTime(notice.getCreateTime());
    }

    private NoticeManageVo.DetailVo toDetailVO(Notice notice) {
        return new NoticeManageVo.DetailVo()
                .setId(notice.getId())
                .setCode(notice.getCode())
                .setTitle(notice.getTitle())
                .setContent(notice.getContent())
                .setNoticeType(notice.getNoticeType() != null ? notice.getNoticeType().getValue() : null)
                .setLevel(notice.getLevel() != null ? notice.getLevel().getValue() : null)
                .setIsTop(notice.getIsTop())
                .setSort(notice.getSort())
                .setStatus(notice.getStatus())
                .setPublishTime(notice.getPublishTime())
                .setExpireTime(notice.getExpireTime())
                .setCreateTime(notice.getCreateTime());
    }

    private NoticePortalVo toPortalVO(Notice notice) {
        return new NoticePortalVo()
                .setId(notice.getId())
                .setTitle(notice.getTitle())
                .setContent(notice.getContent())
                .setNoticeType(notice.getNoticeType() != null ? notice.getNoticeType().getValue() : null)
                .setLevel(notice.getLevel() != null ? notice.getLevel().getValue() : null)
                .setIsTop(notice.getIsTop())
                .setPublishTime(notice.getPublishTime());
    }
}
