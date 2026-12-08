using Microsoft.AspNetCore.Http;
using Microsoft.EntityFrameworkCore;
using Application.Storage.PersonalFile.Dto;
using Application.Storage.PersonalFile.Vo;
using Domain.Common;
using Domain.Storage.Aggregates.PersonalFileAggregate;

namespace Application.Storage.PersonalFile.Services
{
    using PersonalFile = Domain.Storage.Aggregates.PersonalFileAggregate.PersonalFile;

    /// <summary>
    /// 个人文件服务。数据范围严格限定为当前登录人（归属人 = create_by），超管也不例外。
    /// </summary>
    [Scoped]
    public class PersonalFileAppService
    {
        private readonly IPersonalFileRepository _personalFileRepository;
        private readonly IUnitOfWork _unitOfWork;
        private readonly IHttpContextAccessor _httpContextAccessor;

        public PersonalFileAppService(
            IPersonalFileRepository personalFileRepository,
            IUnitOfWork unitOfWork,
            IHttpContextAccessor httpContextAccessor)
        {
            _personalFileRepository = personalFileRepository;
            _unitOfWork = unitOfWork;
            _httpContextAccessor = httpContextAccessor;
        }

        /// <summary>当前登录用户编码</summary>
        private string? CurrentUserCode
        {
            get
            {
                var value = _httpContextAccessor.HttpContext?.User?.FindFirst("userCode")?.Value;
                return string.IsNullOrEmpty(value) ? null : value;
            }
        }

        /// <summary>分页查询（仅当前登录人）</summary>
        public async Task<PageResult<PersonalFileManageVo.PageVo>> GetPagedAsync(int page, int size, string? keyword)
        {
            size = Math.Min(size, 500);

            var userCode = CurrentUserCode;
            if (userCode == null)
            {
                return new PageResult<PersonalFileManageVo.PageVo>
                {
                    Records = new List<PersonalFileManageVo.PageVo>(),
                    Total = 0,
                    Size = size,
                    Current = page
                };
            }

            var query = _personalFileRepository.GetQueryable().Current()
                .Where(x => x.CreateByCode == userCode);

            if (!string.IsNullOrEmpty(keyword))
                query = query.Where(x => (x.Remark ?? "").Contains(keyword));

            var total = await query.CountAsync();
            var records = await PersonalFileManageVo.PageVo.Project(
                    query.OrderByDescending(x => x.CreateTime)
                        .Skip((page - 1) * size)
                        .Take(size))
                .ToListAsync();

            return new PageResult<PersonalFileManageVo.PageVo>
            {
                Records = records,
                Total = total,
                Size = size,
                Current = page
            };
        }

        /// <summary>按编码获取详情（仅本人）</summary>
        public async Task<PersonalFileManageVo.DetailVo?> GetByCodeAsync(string code)
        {
            var entity = await FindAccessibleAsync(code);
            return entity == null ? null : PersonalFileManageVo.DetailVo.From(entity);
        }

        /// <summary>创建（归属人由拦截器自动写入 create_by）</summary>
        public async Task<PersonalFileManageVo.DetailVo?> CreateAsync(PersonalFileManageDto.SaveDto dto)
        {
            var entity = dto.ToEntity(new PersonalFile().GenerateCode());

            _personalFileRepository.Add(entity);
            await _unitOfWork.CommitAsync();
            return await GetByCodeAsync(entity.Code);
        }

        /// <summary>更新（仅本人）</summary>
        public async Task<PersonalFileManageVo.DetailVo?> UpdateAsync(string code, PersonalFileManageDto.SaveDto dto)
        {
            var entity = await FindAccessibleAsync(code)
                ?? throw new BusinessException(StatusCodes.Status404NotFound, "个人文件不存在");

            var next = entity.Copy();
            dto.ApplyTo(next);

            _personalFileRepository.Update(entity, next);
            await _unitOfWork.CommitAsync();
            return await GetByCodeAsync(next.Code);
        }

        /// <summary>删除（软删除，仅本人）</summary>
        public async Task DeleteAsync(string code)
        {
            var entity = await FindAccessibleAsync(code)
                ?? throw new BusinessException(StatusCodes.Status404NotFound, "个人文件不存在");

            _personalFileRepository.Delete(entity);
            await _unitOfWork.CommitAsync();
        }

        /// <summary>
        /// 按编码取「当前登录人」的文件；不可访问时返回 null（对调用方等价于不存在，避免泄露存在性）。
        /// </summary>
        private async Task<PersonalFile?> FindAccessibleAsync(string code)
        {
            var userCode = CurrentUserCode;
            if (userCode == null)
                return null;

            return await _personalFileRepository.GetQueryable().Current()
                .FirstOrDefaultAsync(x => x.Code == code && x.CreateByCode == userCode);
        }
    }
}
