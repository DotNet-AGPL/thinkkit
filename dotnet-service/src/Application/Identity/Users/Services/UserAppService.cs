using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;
using Application.Identity.Users.Dto;
using Application.Identity.Users.Vo;
using Domain.Common;
using Domain.Identity.Aggregates.UserAggregate;
using Domain.Identity.Aggregates.DepartmentAggregate;

using Microsoft.AspNetCore.Http;
namespace Application.Identity.Users.Services;

/// <summary>用户服务</summary>
[Scoped]
public class UserAppService
{
    private readonly IUserRepository _userRepository;
    private readonly IDepartmentRepository _departmentRepository;
    private readonly UserManager<User> _userManager;
    private readonly IPasswordHasher<User> _passwordHasher;
    private readonly UserDomainService _userDomainService;
    private readonly IUnitOfWork _unitOfWork;

    public UserAppService(
        IUserRepository userRepository,
        IDepartmentRepository departmentRepository,
        UserManager<User> userManager,
        IPasswordHasher<User> passwordHasher,
        UserDomainService userDomainService,
        IUnitOfWork unitOfWork)
    {
        _userRepository = userRepository;
        _departmentRepository = departmentRepository;
        _userManager = userManager;
        _passwordHasher = passwordHasher;
        _userDomainService = userDomainService;
        _unitOfWork = unitOfWork;
    }

    /// <summary>分页查询用户</summary>
    public async Task<PageResult<UserManageVo.PageVo>> GetPagedAsync(int page, int size, string? keyword, string? deptCode, string? status)
    {
        size = Math.Min(size, 500);
        var query = _userRepository.GetQueryable().Current().Where(u => !u.Deleted);

        if (!string.IsNullOrEmpty(keyword))
        {
            query = query.Where(u => u.UserName!.Contains(keyword)
                || u.Nickname!.Contains(keyword)
                || u.Code.Contains(keyword)
                || u.PhoneNumber!.Contains(keyword));
        }

        if (status.ParseOrNull<User.StatusEnum>() is { } statusEnum)
            query = query.Where(u => u.Status == statusEnum);

        if (!string.IsNullOrEmpty(deptCode))
        {
            var deptCodes = await _departmentRepository.GetChildDeptCodesAsync(deptCode);
            deptCodes.Add(deptCode);
            var deptUserCodes = await _userRepository.GetUserCodesByDeptCodesAsync(deptCodes);
            query = query.Where(u => deptUserCodes.Contains(u.Code));
        }

        var total = await query.CountAsync();
        var records = await UserManageVo.PageVo.Project(
                query
                    .OrderByDescending(u => u.CreateTime)
                    .Skip((page - 1) * size)
                    .Take(size))
            .ToListAsync();

        await FillDeptAndPostAsync(records);

        return new PageResult<UserManageVo.PageVo>
        {
            Records = records,
            Total = total,
            Size = size,
            Current = page
        };
    }

    /// <summary>填充用户主部门编码/名称与岗位名称（分页列表用）</summary>
    private async Task FillDeptAndPostAsync(List<UserManageVo.PageVo> records)
    {
        var codes = records.Where(r => !string.IsNullOrEmpty(r.Code)).Select(r => r.Code!).Distinct().ToList();
        if (codes.Count == 0) return;

        var rows = await _userRepository.GetUserDepartmentsByCodesAsync(codes);
        var mainByUser = rows
            .GroupBy(r => r.UserCode)
            .ToDictionary(g => g.Key, g => g.OrderByDescending(x => x.IsMain).ThenBy(x => x.Sort).First());

        var deptCodes = mainByUser.Values.Select(r => r.DeptCode).Where(c => !string.IsNullOrEmpty(c)).Distinct().ToList();
        var deptMap = deptCodes.Count > 0
            ? (await _departmentRepository.GetByCodesAsync(deptCodes)).ToDictionary(d => d.Code, d => d.Name)
            : new Dictionary<string, string>();

        foreach (var item in records)
        {
            if (item.Code != null && mainByUser.TryGetValue(item.Code, out var row))
            {
                item.DeptCode = row.DeptCode;
                item.DepartmentName = deptMap.TryGetValue(row.DeptCode, out var name) ? name : null;
                item.PostName = row.PostName;
            }
        }
    }

    /// <summary>获取用户详情</summary>
    public async Task<UserManageVo.DetailVo?> GetByCodeAsync(string userCode)
    {
        var user = await _userRepository.GetByCodeAsync(userCode);
        if (user == null) return null;

        var vo = UserManageVo.DetailVo.From(user);

        vo.Departments = await BuildDepartmentVosAsync(user.Code);
        return vo;
    }

    /// <summary>获取当前用户信息</summary>
    public async Task<UserManageVo.DetailVo?> GetCurrentUserAsync(string userCode)
    {
        return await GetByCodeAsync(userCode);
    }

    /// <summary>创建用户</summary>
    public async Task<User> CreateAsync(UserManageDto.CreateDto request)
    {
        await _userDomainService.EnsureUsernameUniqueAsync(request.Username);

        var user = request.ToEntity();

        var result = await _userManager.CreateAsync(user, request.Password);
        if (!result.Succeeded)
        {
            var errors = string.Join(", ", result.Errors.Select(e => e.Description));
            throw new BusinessException(StatusCodes.Status500InternalServerError, $"创建用户失败: {errors}");
        }

        // 用户部门（含岗位、直属上级）
        await SyncDepartmentsAsync(user.Code, request.Departments);
        await _unitOfWork.CommitAsync();

        return user;
    }

    /// <summary>更新用户</summary>
    public async Task UpdateAsync(UserManageDto.UpdateDto request)
    {
        var user = await _userRepository.GetByCodeAsync(request.Code);
        if (user == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "用户不存在");

        var next = user.Copy();

        if (!string.IsNullOrEmpty(request.Username))
            next.UserName = request.Username;

        if (!string.IsNullOrEmpty(request.Phone))
            next.PhoneNumber = request.Phone;

        if (!string.IsNullOrEmpty(request.Email))
            next.Email = request.Email;

        if (!string.IsNullOrEmpty(request.Nickname))
            next.Nickname = request.Nickname;

        next.Gender = User.ParseGender(request.Gender) ?? next.Gender;

        if (request.IsAdmin.HasValue)
            next.IsAdmin = request.IsAdmin.Value;

        _userRepository.Update(user, next);
        await _unitOfWork.CommitAsync();

        // 用户部门差异同步（含岗位、直属上级）；Departments 为 null 表示不改动
        if (request.Departments != null)
        {
            await SyncDepartmentsAsync(next.Code, request.Departments);
            await _unitOfWork.CommitAsync();
        }
    }

    /// <summary>删除用户</summary>
    public async Task DeleteAsync(string userCode)
    {
        var user = await _userRepository.GetByCodeAsync(userCode);
        if (user == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "用户不存在");

        _userRepository.Delete(user);            // 仓储路径：级联软删除 UserDepartment + 主表原地软删除
        await _unitOfWork.CommitAsync();
    }

    /// <summary>更新当前用户资料</summary>
    public async Task UpdateCurrentProfileAsync(string userCode, UserManageDto.UpdateProfileDto request)
    {
        var user = await _userRepository.GetByCodeAsync(userCode);
        if (user == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "用户不存在");

        var next = user.Copy();
        next.Remarks = request.Remarks;
        _userRepository.Update(user, next);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>修改密码</summary>
    public async Task ChangePasswordAsync(string userCode, UserManageDto.ChangePasswordDto request)
    {
        var user = await _userRepository.GetByCodeAsync(userCode);
        if (user == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "用户不存在");

        var verify = _passwordHasher.VerifyHashedPassword(user, user.PasswordHash ?? string.Empty, request.OldPassword);
        if (verify == PasswordVerificationResult.Failed)
            throw new BusinessException(StatusCodes.Status400BadRequest, "原密码错误");

        var next = user.Copy();
        next.PasswordHash = _passwordHasher.HashPassword(next, request.NewPassword);
        _userRepository.Update(user, next);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>重置密码（未指定则重置为 123456）</summary>
    public async Task ResetPasswordAsync(string userCode, string? newPassword = null)
    {
        var user = await _userRepository.GetByCodeAsync(userCode);
        if (user == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "用户不存在");

        var password = string.IsNullOrWhiteSpace(newPassword) ? "123456" : newPassword;
        if (password.Length < 6)
            throw new BusinessException(StatusCodes.Status400BadRequest, "密码长度不能少于6位");

        var next = user.Copy();
        next.PasswordHash = _passwordHasher.HashPassword(next, password);
        next.IsInitPwd = true;
        _userRepository.Update(user, next);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>用户部门差异同步：删除缺失、更新命中、新增无 Id 的项</summary>
    private async Task SyncDepartmentsAsync(string userCode, List<UserManageDto.DepartmentDto>? dtos)
    {
        if (dtos == null)
            return;

        var existing = (await _userRepository.GetUserDepartmentsByCodeAsync(userCode))
            .Where(x => !x.Deleted)
            .ToList();
        var existingById = existing.Where(x => x.Id > 0).ToDictionary(x => x.Id);

        var requestIds = dtos.Where(d => d.Id.HasValue && d.Id.Value > 0)
            .Select(d => d.Id!.Value)
            .ToHashSet();

        // 删除：现有行不在请求集合内
        foreach (var row in existing.Where(x => !requestIds.Contains(x.Id)))
        {
            _userRepository.DeleteDepartment(row);
        }

        // 更新 / 新增
        foreach (var dto in dtos.Where(d => !string.IsNullOrWhiteSpace(d.DeptCode)))
        {
            if (dto.Id.HasValue && dto.Id.Value > 0 && existingById.TryGetValue(dto.Id.Value, out var row))
            {
                var next = row.Copy();
                dto.ApplyTo(next, userCode);
                _userRepository.UpdateDepartment(row, next);
            }
            else
            {
                _userRepository.AddDepartment(dto.ToEntity(new UserDepartment().GenerateCode(), userCode));
            }
        }
    }

    /// <summary>构建用户部门视图（含部门名、岗位、直属上级姓名）</summary>
    private async Task<List<UserManageVo.DepartmentVo>> BuildDepartmentVosAsync(string? userCode)
    {
        if (string.IsNullOrEmpty(userCode))
            return new List<UserManageVo.DepartmentVo>();

        var rows = (await _userRepository.GetUserDepartmentsByCodeAsync(userCode))
            .Where(x => !x.Deleted)
            .OrderByDescending(x => x.IsMain)
            .ThenBy(x => x.Sort)
            .ToList();
        if (rows.Count == 0)
            return new List<UserManageVo.DepartmentVo>();

        var deptCodes = rows.Select(x => x.DeptCode).Distinct().ToList();
        var deptMap = (await _departmentRepository.GetByCodesAsync(deptCodes))
            .ToDictionary(x => x.Code, x => x.Name);

        var superiorCodes = rows.Where(x => !string.IsNullOrEmpty(x.DirectSuperiorCode))
            .Select(x => x.DirectSuperiorCode!)
            .Distinct()
            .ToList();
        var superiorMap = superiorCodes.Count > 0
            ? (await _userRepository.GetByCodesAsync(superiorCodes))
                .ToDictionary(x => x.Code, x => string.IsNullOrEmpty(x.Nickname) ? x.UserName : x.Nickname)
            : new Dictionary<string, string?>();

        return rows.Select(x => UserManageVo.DepartmentVo.From(
            x,
            deptMap.TryGetValue(x.DeptCode, out var deptName) ? deptName : null,
            !string.IsNullOrEmpty(x.DirectSuperiorCode) && superiorMap.TryGetValue(x.DirectSuperiorCode!, out var superiorName)
                ? superiorName
                : null)).ToList();
    }
}
