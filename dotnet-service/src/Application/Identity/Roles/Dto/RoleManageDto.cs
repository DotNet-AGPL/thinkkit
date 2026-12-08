using Riok.Mapperly.Abstractions;
using RoleEntity = Domain.Identity.Aggregates.RoleAggregate.Role;
using PolyType;

namespace Application.Identity.Roles.Dto;

/// <summary>角色管理页 - 入参 DTO</summary>
[GenerateShape]
public partial class RoleManageDto
{
    /// <summary>创建角色请求</summary>
    [GenerateShape]
    public partial class CreateDto
    {
        public string? Code { get; set; }
        public string Name { get; set; } = string.Empty;
        public string? Description { get; set; }
        public int? Sort { get; set; }
        public bool? Status { get; set; }

        public RoleEntity ToEntity()
        {
            var role = Mapper.Create(this);
            role.Code = string.IsNullOrWhiteSpace(Code) ? role.GenerateCode() : Code!;
            role.Sort = Sort ?? 0;
            role.Status = Status ?? true;
            return role;
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Source)]
        private static partial class Mapper
        {
            [MapperIgnoreSource(nameof(CreateDto.Code))]
            [MapperIgnoreSource(nameof(CreateDto.Sort))]
            [MapperIgnoreSource(nameof(CreateDto.Status))]
            public static partial RoleEntity Create(CreateDto dto);
        }
        #endregion
    }

    /// <summary>更新角色请求</summary>
    [GenerateShape]
    public partial class UpdateDto
    {
        public string? Name { get; set; }
        public string? Description { get; set; }
        public int? Sort { get; set; }
        public bool? Status { get; set; }

        public void ApplyTo(RoleEntity role)
        {
            Mapper.Apply(this, role);
            if (!string.IsNullOrWhiteSpace(Name)) role.Name = Name;
            if (Sort.HasValue) role.Sort = Sort.Value;
            if (Status.HasValue) role.Status = Status.Value;
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Source)]
        private static partial class Mapper
        {
            [MapperIgnoreSource(nameof(UpdateDto.Name))]
            [MapperIgnoreSource(nameof(UpdateDto.Sort))]
            [MapperIgnoreSource(nameof(UpdateDto.Status))]
            public static partial void Apply(UpdateDto dto, RoleEntity role);
        }
        #endregion
    }

    /// <summary>分配菜单请求</summary>
    [GenerateShape]
    public partial class AssignMenusDto
    {
        /// <summary>角色编码</summary>
        public string RoleCode { get; set; } = string.Empty;

        /// <summary>菜单编码列表</summary>
        public List<string> MenuCodes { get; set; } = new();
    }

    /// <summary>同步角色成员请求</summary>
    [GenerateShape]
    public partial class SyncMembersDto
    {
        /// <summary>角色编码</summary>
        public string RoleCode { get; set; } = string.Empty;

        /// <summary>用户编码变更</summary>
        public CodeChangesDto? UserCodes { get; set; }

        /// <summary>部门编码变更</summary>
        public CodeChangesDto? DeptCodes { get; set; }

        /// <summary>岗位编码变更</summary>
        public CodeChangesDto? PostCodes { get; set; }
    }

    /// <summary>编码变更</summary>
    [GenerateShape]
    public partial class CodeChangesDto
    {
        /// <summary>新增编码列表</summary>
        public List<string> Add { get; set; } = new();

        /// <summary>移除编码列表</summary>
        public List<string> Remove { get; set; } = new();
    }
}
