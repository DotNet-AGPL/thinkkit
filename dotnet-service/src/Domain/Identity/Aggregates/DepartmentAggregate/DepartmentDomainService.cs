using Domain.Common;

namespace Domain.Identity.Aggregates.DepartmentAggregate;

/// <summary>
/// 部门领域服务：承载"跨对象 / 需查库"才可判定的规则（唯一性、父子链、存在性）。
/// 仅使用领域语义的仓储方法，禁止暴露 IQueryable。
/// </summary>
[Scoped]
public class DepartmentDomainService
{
    private readonly IDepartmentRepository _repository;

    public DepartmentDomainService(IDepartmentRepository repository) => _repository = repository;

    /// <summary>解析并校验父部门（不存在则抛）</summary>
    public async Task<Department?> ResolveParentAsync(string? parentCode)
    {
        if (string.IsNullOrWhiteSpace(parentCode))
            return null;

        return await _repository.GetByCodeAsync(parentCode)
            ?? throw new BusinessException(400, "父部门不存在");
    }

    /// <summary>校验：同一父部门下名称唯一</summary>
    public async Task EnsureNameUniqueAsync(string name, string parentCode, string? excludeCode)
    {
        if (await _repository.ExistsByNameAndParentCodeAsync(name, parentCode, excludeCode))
            throw new BusinessException(400, "同一父部门下部门名称已存在");
    }

    /// <summary>校验：部门编码唯一</summary>
    public async Task EnsureCodeUniqueAsync(string code, string? excludeCode)
    {
        if (await _repository.ExistsByCodeAsync(code, excludeCode))
            throw new BusinessException(400, "部门编码已存在");
    }

    /// <summary>校验：新父级不能是自身子孙</summary>
    public async Task EnsureNewParentNotDescendantAsync(string deptCode, string? newParentCode)
    {
        if (string.IsNullOrWhiteSpace(newParentCode))
            return;

        var childCodes = await _repository.GetChildDeptCodesAsync(deptCode);
        if (childCodes.Contains(newParentCode))
            throw new BusinessException(400, "不能将子部门设为父部门");
    }

    /// <summary>校验：可删除（无子部门；且非主组织）</summary>
    public async Task EnsureDeletableAsync(Department department)
    {
        var children = await _repository.GetChildrenAsync(department.Code);
        if (children.Count > 0)
            throw new BusinessException(400, "该部门下存在子部门，请先删除子部门");

        department.EnsureDeletable();
    }
}
