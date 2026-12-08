using Microsoft.AspNetCore.Http;
using Microsoft.EntityFrameworkCore;
using Application.Storage.BusinessFile.Dto;
using Application.Storage.BusinessFile.Vo;
using Domain.Common;
using Domain.Storage.Aggregates.BusinessFileAggregate;

namespace Application.Storage.BusinessFile.Services
{
    using BusinessFile = Domain.Storage.Aggregates.BusinessFileAggregate.BusinessFile;

    /// <summary>业务文件服务</summary>
    [Scoped]
    public class BusinessFileAppService
    {
        private readonly IBusinessFileRepository _businessFileRepository;
        private readonly IUnitOfWork _unitOfWork;

        public BusinessFileAppService(IBusinessFileRepository businessFileRepository, IUnitOfWork unitOfWork)
        {
            _businessFileRepository = businessFileRepository;
            _unitOfWork = unitOfWork;
        }

        /// <summary>分页查询</summary>
        public async Task<PageResult<BusinessFileManageVo.PageVo>> GetPagedAsync(int page, int size, string? keyword)
        {
            size = Math.Min(size, 500);
            var query = _businessFileRepository.GetQueryable().Current();

            if (!string.IsNullOrEmpty(keyword))
                query = query.Where(x => (x.Remark ?? "").Contains(keyword));

            var total = await query.CountAsync();
            var records = await BusinessFileManageVo.PageVo.Project(
                    query.OrderByDescending(x => x.CreateTime)
                        .Skip((page - 1) * size)
                        .Take(size))
                .ToListAsync();

            return new PageResult<BusinessFileManageVo.PageVo>
            {
                Records = records,
                Total = total,
                Size = size,
                Current = page
            };
        }

        /// <summary>按编码获取详情</summary>
        public async Task<BusinessFileManageVo.DetailVo?> GetByCodeAsync(string code)
        {
            var entity = await _businessFileRepository.GetByCodeAsync(code);
            if (entity == null) return null;

            return BusinessFileManageVo.DetailVo.From(entity);
        }

        /// <summary>创建</summary>
        public async Task<BusinessFileManageVo.DetailVo?> CreateAsync(BusinessFileManageDto.SaveDto dto)
        {
            var entity = dto.ToEntity(new BusinessFile().GenerateCode());

            _businessFileRepository.Add(entity);
            await _unitOfWork.CommitAsync();
            return await GetByCodeAsync(entity.Code);
        }

        /// <summary>更新</summary>
        public async Task<BusinessFileManageVo.DetailVo?> UpdateAsync(string code, BusinessFileManageDto.SaveDto dto)
        {
            var entity = await _businessFileRepository.GetByCodeAsync(code)
                ?? throw new BusinessException(StatusCodes.Status404NotFound, "业务文件不存在");

            var next = entity.Copy();
            dto.ApplyTo(next);

            _businessFileRepository.Update(entity, next);
            await _unitOfWork.CommitAsync();
            return await GetByCodeAsync(next.Code);
        }

        /// <summary>删除（软删除）</summary>
        public async Task DeleteAsync(string code)
        {
            var entity = await _businessFileRepository.GetByCodeAsync(code)
                ?? throw new BusinessException(StatusCodes.Status404NotFound, "业务文件不存在");

            _businessFileRepository.Delete(entity);
            await _unitOfWork.CommitAsync();
        }
    }
}
