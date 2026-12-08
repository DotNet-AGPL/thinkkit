using Riok.Mapperly.Abstractions;
using PolyType;
using DepartmentEntity = Domain.Identity.Aggregates.DepartmentAggregate.Department;
using PostEntity = Domain.Identity.Aggregates.DepartmentAggregate.Post;

namespace Application.Identity.Departments.Dto;

/// <summary>部门管理页 - 入参 DTO</summary>
[GenerateShape]
public partial class DepartmentManageDto
{
    /// <summary>部门创建/更新请求</summary>
    [GenerateShape]
    public partial class SaveDto
    {
        public string Name { get; set; } = string.Empty;
        public string? Code { get; set; }
        public string? ParentCode { get; set; }
        public string? Ancestors { get; set; }
        public bool? IsMasterOrg { get; set; }
        public string? OrgType { get; set; }
        public string? LeaderCode { get; set; }
        public string? LeaderName { get; set; }
        public string? Phone { get; set; }
        public string? Email { get; set; }
        public string? Address { get; set; }
        public string? Status { get; set; }
        public int? Sort { get; set; }
        public string? Remark { get; set; }
        public List<PostDto>? Posts { get; set; }

        /// <summary>创建实体（可空/枚举字段在此转换与缺省；<c>Code</c>/父级/排序由调用方按业务规则处理）</summary>
        public DepartmentEntity ToEntity()
        {
            var entity = Mapper.Create(this);
            entity.IsMasterOrg = IsMasterOrg ?? false;
            entity.OrgType = DepartmentEntity.ParseOrgType(OrgType) ?? DepartmentEntity.OrgTypeEnum.DEPARTMENT;
            entity.Status = DepartmentEntity.ParseStatus(Status) ?? DepartmentEntity.StatusEnum.ENABLED;
            entity.Sort = Sort ?? 0;
            return entity;
        }

        /// <summary>应用到实体（可空字段"仅传才改"）</summary>
        public void ApplyTo(DepartmentEntity entity)
        {
            Mapper.Apply(this, entity);
            if (IsMasterOrg != null) entity.IsMasterOrg = IsMasterOrg.Value;
            if (OrgType != null) entity.OrgType = DepartmentEntity.ParseOrgType(OrgType) ?? entity.OrgType;
            if (Status != null) entity.Status = DepartmentEntity.ParseStatus(Status) ?? entity.Status;
            if (Sort != null) entity.Sort = Sort.Value;
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Source)]
        private static partial class Mapper
        {
            [MapperIgnoreSource(nameof(SaveDto.Code))]          // 编码由调用方按"用户可填/自动生成"处理
            [MapperIgnoreSource(nameof(SaveDto.ParentCode))]    // 父级由领域方法 ChangeParent 处理（含祖级路径）
            [MapperIgnoreSource(nameof(SaveDto.Ancestors))]     // 同上（派生字段）
            [MapperIgnoreSource(nameof(SaveDto.IsMasterOrg))]   // 可空缺省，包装方法处理
            [MapperIgnoreSource(nameof(SaveDto.OrgType))]       // 字符串→枚举，包装方法处理
            [MapperIgnoreSource(nameof(SaveDto.Status))]        // 字符串→枚举，包装方法处理
            [MapperIgnoreSource(nameof(SaveDto.Sort))]          // 可空缺省，包装方法处理
            [MapperIgnoreSource(nameof(SaveDto.Posts))]         // 子表单独入库
            public static partial DepartmentEntity Create(SaveDto dto);

            [MapperIgnoreSource(nameof(SaveDto.Code))]
            [MapperIgnoreSource(nameof(SaveDto.ParentCode))]
            [MapperIgnoreSource(nameof(SaveDto.Ancestors))]
            [MapperIgnoreSource(nameof(SaveDto.IsMasterOrg))]
            [MapperIgnoreSource(nameof(SaveDto.OrgType))]
            [MapperIgnoreSource(nameof(SaveDto.Status))]
            [MapperIgnoreSource(nameof(SaveDto.Sort))]
            [MapperIgnoreSource(nameof(SaveDto.Posts))]
            public static partial void Apply(SaveDto dto, DepartmentEntity entity);
        }
        #endregion
    }

    /// <summary>部门岗位子表项</summary>
    [GenerateShape]
    public partial class PostDto
    {
        public string? Code { get; set; }
        public string Name { get; set; } = string.Empty;
        public string? Category { get; set; }
        public string? Level { get; set; }
        public int? Sort { get; set; }
        public string? Status { get; set; }
        public string? Remark { get; set; }

        /// <summary>创建岗位实体（<paramref name="deptCode"/> 由所属部门带入；等级/状态转换与缺省在此）</summary>
        public PostEntity ToEntity(string deptCode)
        {
            var entity = Mapper.Create(this, deptCode);
            entity.Level = PostEntity.ParseLevel(Level) ?? PostEntity.LevelEnum.JUNIOR;
            entity.Status = PostEntity.ParseStatus(Status) ?? PostEntity.StatusEnum.ENABLED;
            entity.Sort = Sort ?? 0;
            return entity;
        }

        /// <summary>应用到岗位实体（等级/状态/排序"仅传才改"）</summary>
        public void ApplyTo(PostEntity entity)
        {
            Mapper.Apply(this, entity);
            if (Level != null) entity.Level = PostEntity.ParseLevel(Level) ?? entity.Level;
            if (Status != null) entity.Status = PostEntity.ParseStatus(Status) ?? entity.Status;
            if (Sort != null) entity.Sort = Sort.Value;
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Source)]
        private static partial class Mapper
        {
            [MapperIgnoreSource(nameof(PostDto.Code))]      // 编码由调用方按"用户可填/自动生成"处理
            [MapperIgnoreSource(nameof(PostDto.Level))]     // 字符串→枚举，包装方法处理
            [MapperIgnoreSource(nameof(PostDto.Sort))]      // 可空缺省/默认排序，包装方法处理
            [MapperIgnoreSource(nameof(PostDto.Status))]    // 字符串→枚举，包装方法处理
            public static partial PostEntity Create(PostDto dto, string deptCode);

            [MapperIgnoreSource(nameof(PostDto.Code))]
            [MapperIgnoreSource(nameof(PostDto.Level))]
            [MapperIgnoreSource(nameof(PostDto.Sort))]
            [MapperIgnoreSource(nameof(PostDto.Status))]
            public static partial void Apply(PostDto dto, PostEntity entity);
        }
        #endregion
    }
}
