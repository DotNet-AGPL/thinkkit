using Microsoft.AspNetCore.Http;
using Microsoft.EntityFrameworkCore;
using Application.Notice.Notice.Dto;
using Application.Notice.Notice.Vo;
using Domain.Common;
using Domain.Notice.Aggregates.NoticeAggregate;

namespace Application.Notice.Notice.Services
{
    using Notice = Domain.Notice.Aggregates.NoticeAggregate.Notice;

    /// <summary>系统公告服务</summary>
    [Scoped]
    public class NoticeAppService
    {
        private readonly INoticeRepository _noticeRepository;
        private readonly IUnitOfWork _unitOfWork;

        public NoticeAppService(INoticeRepository noticeRepository, IUnitOfWork unitOfWork)
        {
            _noticeRepository = noticeRepository;
            _unitOfWork = unitOfWork;
        }

        /// <summary>分页查询（管理端）</summary>
        public async Task<PageResult<NoticeManageVo.PageVo>> GetPagedAsync(int page, int size, string? keyword, string? noticeType, bool? status)
        {
            size = Math.Min(size, 500);
            var query = _noticeRepository.GetQueryable().Current();

            if (!string.IsNullOrEmpty(keyword))
                query = query.Where(x => x.Title.Contains(keyword));

            if (!string.IsNullOrEmpty(noticeType))
            {
                var type = Notice.ParseType(noticeType);
                query = query.Where(x => x.NoticeType == type);
            }

            if (status.HasValue)
                query = query.Where(x => x.Status == status.Value);

            var total = await query.CountAsync();
            var records = await NoticeManageVo.PageVo.Project(
                    query.OrderByDescending(x => x.IsTop)
                        .ThenBy(x => x.Sort)
                        .ThenByDescending(x => x.CreateTime)
                        .Skip((page - 1) * size)
                        .Take(size))
                .ToListAsync();

            return new PageResult<NoticeManageVo.PageVo>
            {
                Records = records,
                Total = total,
                Size = size,
                Current = page
            };
        }

        /// <summary>按编码获取详情</summary>
        public async Task<NoticeManageVo.DetailVo?> GetByCodeAsync(string code)
        {
            var entity = await _noticeRepository.GetByCodeAsync(code);
            if (entity == null) return null;

            return NoticeManageVo.DetailVo.From(entity);
        }

        /// <summary>创建</summary>
        public async Task<NoticeManageVo.DetailVo?> CreateAsync(NoticeManageDto.SaveDto dto)
        {
            var entity = dto.ToEntity(new Notice().GenerateCode());

            _noticeRepository.Add(entity);
            await _unitOfWork.CommitAsync();
            return await GetByCodeAsync(entity.Code);
        }

        /// <summary>更新</summary>
        public async Task<NoticeManageVo.DetailVo?> UpdateAsync(string code, NoticeManageDto.SaveDto dto)
        {
            var entity = await _noticeRepository.GetByCodeAsync(code)
                ?? throw new BusinessException(StatusCodes.Status404NotFound, "系统公告不存在");

            var next = entity.Copy();
            dto.ApplyTo(next);

            _noticeRepository.Update(entity, next);
            await _unitOfWork.CommitAsync();
            return await GetByCodeAsync(next.Code);
        }

        /// <summary>切换状态</summary>
        public async Task ToggleStatusAsync(string code, bool status)
        {
            var entity = await _noticeRepository.GetByCodeAsync(code)
                ?? throw new BusinessException(StatusCodes.Status404NotFound, "系统公告不存在");

            var next = entity.Copy();
            next.Status = status;
            _noticeRepository.Update(entity, next);
            await _unitOfWork.CommitAsync();
        }

        /// <summary>删除（软删除）</summary>
        public async Task DeleteAsync(string code)
        {
            var entity = await _noticeRepository.GetByCodeAsync(code)
                ?? throw new BusinessException(StatusCodes.Status404NotFound, "系统公告不存在");

            _noticeRepository.Delete(entity);
            await _unitOfWork.CommitAsync();
        }

        /// <summary>获取已发布公告（门户，最新 N 条）</summary>
        public async Task<List<NoticePortalVo>> GetPublishedAsync(int limit)
        {
            limit = Math.Min(Math.Max(limit, 1), 50);
            var now = DateTime.Now;

            return await NoticePortalVo.Project(
                    _noticeRepository.GetQueryable().Current()
                        .Where(x => x.Status)
                        .Where(x => x.PublishTime == null || x.PublishTime <= now)
                        .Where(x => x.ExpireTime == null || x.ExpireTime >= now)
                        .OrderByDescending(x => x.IsTop)
                        .ThenByDescending(x => x.PublishTime)
                        .ThenByDescending(x => x.CreateTime)
                        .Take(limit))
                .ToListAsync();
        }

        /// <summary>获取已发布公告（门户，分页 + 筛选）</summary>
        public async Task<PageResult<NoticePortalVo>> GetPublishedPagedAsync(
            int page, int size, string? keyword, string? noticeType, DateTime? startDate, DateTime? endDate)
        {
            page = Math.Max(page, 1);
            size = Math.Min(Math.Max(size, 1), 50);
            var now = DateTime.Now;

            var query = _noticeRepository.GetQueryable().Current()
                .Where(x => x.Status)
                .Where(x => x.PublishTime == null || x.PublishTime <= now)
                .Where(x => x.ExpireTime == null || x.ExpireTime >= now);

            if (!string.IsNullOrEmpty(keyword))
                query = query.Where(x => x.Title.Contains(keyword));

            if (noticeType.ParseOrNull<Notice.NoticeTypeEnum>() is { } type)
                query = query.Where(x => x.NoticeType == type);

            // 按 发布时间（为空则用创建时间）过滤日期区间，endDate 含当天
            if (startDate.HasValue)
            {
                var rangeStart = startDate.Value.Date;
                query = query.Where(x => (x.PublishTime ?? x.CreateTime) >= rangeStart);
            }

            if (endDate.HasValue)
            {
                var rangeEnd = endDate.Value.Date.AddDays(1);
                query = query.Where(x => (x.PublishTime ?? x.CreateTime) < rangeEnd);
            }

            var total = await query.CountAsync();
            var records = await NoticePortalVo.Project(
                    query.OrderByDescending(x => x.IsTop)
                        .ThenByDescending(x => x.PublishTime)
                        .ThenByDescending(x => x.CreateTime)
                        .Skip((page - 1) * size)
                        .Take(size))
                .ToListAsync();

            return new PageResult<NoticePortalVo>
            {
                Records = records,
                Total = total,
                Size = size,
                Current = page
            };
        }
    }
}
