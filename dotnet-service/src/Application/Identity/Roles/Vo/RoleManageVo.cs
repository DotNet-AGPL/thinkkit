using Riok.Mapperly.Abstractions;
using RoleEntity = Domain.Identity.Aggregates.RoleAggregate.Role;
using PolyType;

namespace Application.Identity.Roles.Vo;

/// <summary>角色管理页 - 视图对象</summary>
[GenerateShape]
public partial class RoleManageVo
{
    /// <summary>角色详情（对应前端 RoleVO）</summary>
    [GenerateShape]
    public partial class DetailVo
    {
        public long Id { get; set; }
        public string Code { get; set; } = string.Empty;
        public string Name { get; set; } = string.Empty;
        public string? Description { get; set; }
        public int Sort { get; set; }
        public bool Status { get; set; }
        public string? StatusName { get; set; }
        public string? HomeMenuCode { get; set; }
        public string? HomeMenuName { get; set; }
        public List<string>? MenuCodes { get; set; }
        public int UserCount { get; set; }
        public int DepartmentCount { get; set; }
        public DateTime CreateTime { get; set; }
        public DateTime UpdateTime { get; set; }

        public static DetailVo From(RoleEntity r) => Mapper.Map(r);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapPropertyFromSource(nameof(DetailVo.StatusName), Use = nameof(StatusToName))]
            // HomeMenuName/MenuCodes/UserCount/DepartmentCount 为富集字段（实体无同名成员，由查询后填充）：
            // 该映射声明为"部分映射"，不参与目标全量校验
            [MapperRequiredMapping(RequiredMappingStrategy.None)]
            public static partial DetailVo Map(RoleEntity r);

            private static string StatusToName(RoleEntity r) => r.Status ? "启用" : "禁用";
        }
        #endregion
    }

    /// <summary>角色用户成员（对应前端 RoleUserVO）</summary>
    [GenerateShape]
    public partial class UserVo
    {
        public long Id { get; set; }
        public string? Code { get; set; }
        public string? Name { get; set; }
        public string UserCode { get; set; } = string.Empty;
        public string? Username { get; set; }
        public string? Nickname { get; set; }
        public string? DepartmentName { get; set; }
        public DateTime CreateTime { get; set; }
    }

    /// <summary>角色部门成员（对应前端 RoleDepartmentVO）</summary>
    [GenerateShape]
    public partial class DepartmentVo
    {
        public long Id { get; set; }
        public string? Code { get; set; }
        public string? Name { get; set; }
        public string DeptCode { get; set; } = string.Empty;
        public string? DepartmentName { get; set; }
        public string? DepartmentCode { get; set; }
        public string? ParentCode { get; set; }
        public string? LeaderName { get; set; }
        public DateTime CreateTime { get; set; }
    }

    /// <summary>角色岗位成员（对应前端 RolePostVO）</summary>
    [GenerateShape]
    public partial class PostVo
    {
        public long Id { get; set; }
        public string? Code { get; set; }
        public string? PostCode { get; set; }
        public string? PostName { get; set; }
        public string? PostCategory { get; set; }
        public string? PostLevel { get; set; }
        public string? PostLevelName { get; set; }
        public string? DeptCode { get; set; }
        public string? DepartmentName { get; set; }
        public DateTime CreateTime { get; set; }
    }

    /// <summary>角色菜单（对应前端 RoleMenuVO）</summary>
    [GenerateShape]
    public partial class MenuVo
    {
        public long Id { get; set; }
        public string RoleCode { get; set; } = string.Empty;
        public string MenuCode { get; set; } = string.Empty;
        public string? MenuName { get; set; }
        public string? MenuType { get; set; }
        public string? Path { get; set; }
        public string? Icon { get; set; }
        public string? Permission { get; set; }
        public string? ParentCode { get; set; }
        public string? ParentName { get; set; }
        public string? Ancestors { get; set; }
        public DateTime CreateTime { get; set; }
    }
}
