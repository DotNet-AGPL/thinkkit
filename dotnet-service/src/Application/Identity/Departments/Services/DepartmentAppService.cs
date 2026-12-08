using Application.Identity.Departments.Dto;
using Application.Identity.Departments.Vo;
using Domain.Common;
using Domain.Identity.Aggregates.DepartmentAggregate;
using Domain.Identity.Aggregates.UserAggregate;

using Microsoft.AspNetCore.Http;
namespace Application.Identity.Departments.Services;

/// <summary>部门服务</summary>
[Scoped]
public class DepartmentAppService
{
    private readonly IDepartmentRepository _departmentRepository;
    private readonly IUserRepository _userRepository;
    private readonly DepartmentDomainService _departmentDomainService;
    private readonly IUnitOfWork _unitOfWork;

    public DepartmentAppService(
        IDepartmentRepository departmentRepository,
        IUserRepository userRepository,
        DepartmentDomainService departmentDomainService,
        IUnitOfWork unitOfWork)
    {
        _departmentRepository = departmentRepository;
        _userRepository = userRepository;
        _departmentDomainService = departmentDomainService;
        _unitOfWork = unitOfWork;
    }

    /// <summary>获取部门树（仅启用）</summary>
    public async Task<List<DepartmentManageVo.DetailVo>> GetTreeAsync()
    {
        var departments = await _departmentRepository.GetTreeAsync();
        return DepartmentManageVo.DetailVo.BuildTree(departments);
    }

    /// <summary>获取完整部门树（含禁用）</summary>
    public async Task<List<DepartmentManageVo.DetailVo>> GetTreeAllAsync()
    {
        var departments = await _departmentRepository.GetTreeAllAsync();
        return DepartmentManageVo.DetailVo.BuildTree(departments);
    }

    /// <summary>获取简化版部门树（选择器）</summary>
    public async Task<List<DepartmentManageVo.TreeVo>> GetSimpleTreeAsync()
    {
        var departments = await _departmentRepository.GetTreeAsync();
        return DepartmentManageVo.TreeVo.BuildTree(departments);
    }

    /// <summary>按编码获取部门详情（含岗位）</summary>
    public async Task<DepartmentManageVo.ListVo> GetByCodeAsync(string code)
    {
        var department = await _departmentRepository.GetByCodeAsync(code);
        if (department == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "部门不存在");

        var dto = DepartmentManageVo.ListVo.From(department);
        var posts = await _departmentRepository.GetPostsAsync(department.Code);
        if (posts.Count > 0)
            dto.Posts = posts.Select(DepartmentManageVo.SubPostVo.From).ToList();
        return dto;
    }

    /// <summary>创建部门</summary>
    public async Task<DepartmentManageVo.ListVo> CreateAsync(DepartmentManageDto.SaveDto dto)
    {
        var parentCode = dto.ParentCode ?? "";

        // C：唯一性 + 父部门存在性
        await _departmentDomainService.EnsureNameUniqueAsync(dto.Name, parentCode, null);
        var parent = await _departmentDomainService.ResolveParentAsync(parentCode);

        if (dto.Sort == null)
        {
            var maxSort = await _departmentRepository.GetMaxSortByParentCodeAsync(parentCode);
            dto.Sort = maxSort + 1;
        }

        var department = dto.ToEntity();

        if (!string.IsNullOrWhiteSpace(dto.Code))
        {
            await _departmentDomainService.EnsureCodeUniqueAsync(dto.Code!, null);
            department.Code = dto.Code!;
        }
        else
        {
            department.Code = department.GenerateCode();
        }

        // B：设置父级 + 派生祖级路径
        department.ChangeParent(parent);

        _departmentRepository.Add(department);
        await SavePostsAsync(department.Code, dto.Posts);
        await _unitOfWork.CommitAsync();
        return DepartmentManageVo.ListVo.From(department);
    }

    /// <summary>更新部门</summary>
    public async Task<DepartmentManageVo.ListVo> UpdateAsync(string code, DepartmentManageDto.SaveDto dto)
    {
        var existing = await _departmentRepository.GetByCodeAsync(code);
        if (existing == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "部门不存在");

        var parentCode = dto.ParentCode ?? "";

        if (!existing.Name.Equals(dto.Name))
            await _departmentDomainService.EnsureNameUniqueAsync(dto.Name, parentCode, existing.Code);

        // C：新父级不能是自身子孙；父部门须存在
        await _departmentDomainService.EnsureNewParentNotDescendantAsync(existing.Code, parentCode);
        var parent = await _departmentDomainService.ResolveParentAsync(parentCode);

        var oldAncestors = existing.Ancestors ?? "";

        var next = existing.Copy();

        // B：变更父级（含"不能将自己设为父部门"）+ 派生祖级路径
        next.ChangeParent(parent);

        var newAncestors = next.Ancestors ?? "";
        if (oldAncestors != newAncestors)
        {
            var oldPrefix = oldAncestors + "," + existing.Code;
            var newPrefix = newAncestors + "," + existing.Code;
            await _departmentRepository.UpdateChildrenAncestorsAsync(oldPrefix, newPrefix);
        }

        dto.ApplyTo(next);

        _departmentRepository.Update(existing, next);
        await SavePostsAsync(next.Code, dto.Posts);
        await _unitOfWork.CommitAsync();
        return DepartmentManageVo.ListVo.From(next);
    }

    /// <summary>删除部门</summary>
    public async Task DeleteAsync(string code)
    {
        await DeleteInternalAsync(code);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>更新部门状态</summary>
    public async Task UpdateStatusAsync(string code, string status)
    {
        var department = await _departmentRepository.GetByCodeAsync(code);
        if (department == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "部门不存在");

        var newStatus = Department.ParseStatus(status) ?? Department.StatusEnum.ENABLED;

        var next = department.Copy();
        next.SetStatus(newStatus);   // B：主组织不能禁用

        _departmentRepository.Update(department, next);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>设置主组织</summary>
    public async Task SetMasterOrgAsync(string code)
    {
        var department = await _departmentRepository.GetByCodeAsync(code);
        if (department == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "部门不存在");
        if (department.IsMasterOrg)
            return;

        var next = department.Copy();
        next.IsMasterOrg = true;
        _departmentRepository.Update(department, next);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>取消主组织</summary>
    public async Task UnsetMasterOrgAsync(string code)
    {
        var department = await _departmentRepository.GetByCodeAsync(code);
        if (department == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "部门不存在");
        if (!department.IsMasterOrg)
            return;

        var next = department.Copy();
        next.IsMasterOrg = false;
        _departmentRepository.Update(department, next);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>获取岗位分类</summary>
    public async Task<List<string>> GetPostCategoriesAsync()
    {
        return await _departmentRepository.GetPostCategoriesAsync();
    }

    /// <summary>获取指定部门的岗位列表</summary>
    public async Task<List<DepartmentManageVo.PostVo>> GetPostsAsync(string deptCode)
    {
        var posts = await _departmentRepository.GetPostsAsync(deptCode);
        if (posts.Count == 0)
            return new List<DepartmentManageVo.PostVo>();

        var deptCodes = posts.Select(p => p.DeptCode).Distinct().ToList();
        var depts = await _departmentRepository.GetByCodesAsync(deptCodes);
        var deptByCode = depts.ToDictionary(d => d.Code);

        return posts.Select(p => DepartmentManageVo.PostVo.From(p, deptByCode.GetValueOrDefault(p.DeptCode))).ToList();
    }

    /// <summary>获取岗位等级选项</summary>
    public Task<List<DepartmentManageVo.PostLevelVo>> GetPostLevelsAsync()
    {
        var levels = new List<DepartmentManageVo.PostLevelVo>
        {
            new() { Level = nameof(Post.LevelEnum.JUNIOR), Name = "初级" },
            new() { Level = nameof(Post.LevelEnum.MIDDLE), Name = "中级" },
            new() { Level = nameof(Post.LevelEnum.SENIOR), Name = "高级" },
            new() { Level = nameof(Post.LevelEnum.EXPERT), Name = "资深" },
            new() { Level = nameof(Post.LevelEnum.MASTER), Name = "专家" }
        };
        return Task.FromResult(levels);
    }

    /// <summary>获取用户选项（负责人下拉）</summary>
    public async Task<List<DepartmentManageVo.UserOptionVo>> GetUserOptionsAsync()
    {
        var users = await _userRepository.GetEnabledUsersAsync();
        return users.Select(DepartmentManageVo.UserOptionVo.From).ToList();
    }

    // ========== 私有方法 ==========

    private async Task DeleteInternalAsync(string code)
    {
        var department = await _departmentRepository.GetByCodeAsync(code);
        if (department == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "部门不存在");

        // C：无子部门；B：主组织不可删除
        await _departmentDomainService.EnsureDeletableAsync(department);

        _departmentRepository.Delete(department);
    }

    /// <summary>岗位子表差异保存（按 code 匹配）</summary>
    private async Task SavePostsAsync(string deptCode, List<DepartmentManageDto.PostDto>? postDtos)
    {
        if (postDtos == null)
            return;

        var existing = await _departmentRepository.GetPostsAsync(deptCode);
        var existingByCode = existing.ToDictionary(p => p.Code);

        if (postDtos.Count == 0)
        {
            foreach (var post in existing)
                _departmentRepository.DeletePost(post);
            return;
        }

        var requestCodes = postDtos
            .Where(d => !string.IsNullOrWhiteSpace(d.Code))
            .Select(d => d.Code!)
            .ToHashSet();

        // 删除：库有前端无
        foreach (var post in existing)
        {
            if (!requestCodes.Contains(post.Code))
                _departmentRepository.DeletePost(post);
        }

        foreach (var dto in postDtos)
        {
            if (!string.IsNullOrWhiteSpace(dto.Code) && existingByCode.TryGetValue(dto.Code!, out var ep))
            {
                // 更新
                var next = ep.Copy();
                dto.ApplyTo(next);
                _departmentRepository.UpdatePost(ep, next);
            }
            else
            {
                // 新增
                var post = dto.ToEntity(deptCode);
                post.Code = !string.IsNullOrWhiteSpace(dto.Code) ? dto.Code! : post.GenerateCode();

                if (dto.Sort == null)
                {
                    var maxSort = await _departmentRepository.GetMaxPostSortByDeptCodeAsync(deptCode);
                    post.Sort = maxSort + 1;
                }

                _departmentRepository.AddPost(post);
            }
        }
    }
}