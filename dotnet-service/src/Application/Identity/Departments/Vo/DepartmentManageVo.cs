using Riok.Mapperly.Abstractions;
using DepartmentEntity = Domain.Identity.Aggregates.DepartmentAggregate.Department;
using PostEntity = Domain.Identity.Aggregates.DepartmentAggregate.Post;
using UserEntity = Domain.Identity.Aggregates.UserAggregate.User;
using PolyType;

namespace Application.Identity.Departments.Vo;

/// <summary>部门管理页 - 视图对象</summary>
[GenerateShape]
public partial class DepartmentManageVo
{
    /// <summary>部门树视图对象</summary>
    [GenerateShape]
    public partial class DetailVo
    {
        public string Code { get; set; } = string.Empty;
        public string Name { get; set; } = string.Empty;
        public string? ParentCode { get; set; }
        public string? Ancestors { get; set; }
        public bool IsMasterOrg { get; set; }
        public string OrgType { get; set; } = string.Empty;
        public string? OrgTypeName { get; set; }
        public string? LeaderCode { get; set; }
        public string? LeaderName { get; set; }
        public string? Phone { get; set; }
        public string? Email { get; set; }
        public string? Address { get; set; }
        public string Status { get; set; } = string.Empty;
        public int Sort { get; set; }
        public string? Remark { get; set; }
        public DateTime CreateTime { get; set; }
        public DateTime UpdateTime { get; set; }
        public List<DetailVo>? Children { get; set; }
        public bool HasChildren { get; set; }

        public static DetailVo From(DepartmentEntity d) => Mapper.Map(d);

        /// <summary>把扁平部门列表组装成树（按 ParentCode 分组，根节点 ParentCode 为空）</summary>
        public static List<DetailVo> BuildTree(IEnumerable<DepartmentEntity> departments, string rootParentCode = "")
        {
            var nodes = departments.ToList();
            if (nodes.Count == 0)
                return new List<DetailVo>();

            var voByCode = nodes.ToDictionary(d => d.Code, From);
            var childrenMap = nodes
                .GroupBy(d => string.IsNullOrEmpty(d.ParentCode) ? "" : d.ParentCode!)
                .ToDictionary(g => g.Key, g => g.ToList());

            foreach (var department in nodes)
            {
                var node = voByCode[department.Code];
                if (childrenMap.TryGetValue(department.Code, out var children) && children.Count > 0)
                {
                    node.Children = children.Select(c => voByCode[c.Code]).ToList();
                    node.HasChildren = true;
                }
                else
                {
                    node.HasChildren = false;
                }
            }

            var roots = childrenMap.TryGetValue(rootParentCode, out var rootList) ? rootList : new List<DepartmentEntity>();
            return roots.Select(r => voByCode[r.Code]).ToList();
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapperIgnoreTarget(nameof(DetailVo.Children))]
            [MapperIgnoreTarget(nameof(DetailVo.HasChildren))]
            [MapProperty(nameof(DepartmentEntity.OrgType), nameof(DetailVo.OrgType), Use = nameof(OrgTypeToString))]
            [MapProperty(nameof(DepartmentEntity.OrgType), nameof(DetailVo.OrgTypeName), Use = nameof(OrgTypeToName))]
            [MapProperty(nameof(DepartmentEntity.Status), nameof(DetailVo.Status), Use = nameof(StatusToString))]
            public static partial DetailVo Map(DepartmentEntity d);

            private static string OrgTypeToString(DepartmentEntity.OrgTypeEnum value) => value.ToString();

            private static string? OrgTypeToName(DepartmentEntity.OrgTypeEnum value) => value switch
            {
                DepartmentEntity.OrgTypeEnum.COMPANY => "公司",
                DepartmentEntity.OrgTypeEnum.DEPARTMENT => "部门",
                DepartmentEntity.OrgTypeEnum.GROUP => "小组",
                DepartmentEntity.OrgTypeEnum.OTHER => "其他",
                _ => null
            };

            private static string StatusToString(DepartmentEntity.StatusEnum value) => value.ToString();
        }
        #endregion
    }

    /// <summary>部门列表/详情视图对象（不含子部门树）</summary>
    [GenerateShape]
    public partial class ListVo
    {
        public string Code { get; set; } = string.Empty;
        public string Name { get; set; } = string.Empty;
        public string? ParentCode { get; set; }
        public string? Ancestors { get; set; }
        public bool IsMasterOrg { get; set; }
        public string OrgType { get; set; } = string.Empty;
        public string? OrgTypeName { get; set; }
        public string? LeaderCode { get; set; }
        public string? LeaderName { get; set; }
        public string? Phone { get; set; }
        public string? Email { get; set; }
        public string? Address { get; set; }
        public string Status { get; set; } = string.Empty;
        public int Sort { get; set; }
        public string? Remark { get; set; }
        public DateTime CreateTime { get; set; }
        public DateTime UpdateTime { get; set; }
        public List<SubPostVo>? Posts { get; set; }

        public static ListVo From(DepartmentEntity d) => Mapper.Map(d);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapperIgnoreTarget(nameof(ListVo.Posts))]
            [MapProperty(nameof(DepartmentEntity.OrgType), nameof(ListVo.OrgType), Use = nameof(OrgTypeToString))]
            [MapProperty(nameof(DepartmentEntity.OrgType), nameof(ListVo.OrgTypeName), Use = nameof(OrgTypeToName))]
            [MapProperty(nameof(DepartmentEntity.Status), nameof(ListVo.Status), Use = nameof(StatusToString))]
            public static partial ListVo Map(DepartmentEntity d);

            private static string OrgTypeToString(DepartmentEntity.OrgTypeEnum value) => value.ToString();

            private static string? OrgTypeToName(DepartmentEntity.OrgTypeEnum value) => value switch
            {
                DepartmentEntity.OrgTypeEnum.COMPANY => "公司",
                DepartmentEntity.OrgTypeEnum.DEPARTMENT => "部门",
                DepartmentEntity.OrgTypeEnum.GROUP => "小组",
                DepartmentEntity.OrgTypeEnum.OTHER => "其他",
                _ => null
            };

            private static string StatusToString(DepartmentEntity.StatusEnum value) => value.ToString();
        }
        #endregion
    }

    /// <summary>部门树简化视图对象（选择器）</summary>
    [GenerateShape]
    public partial class TreeVo
    {
        public string Code { get; set; } = string.Empty;
        public string Name { get; set; } = string.Empty;
        public string? ParentCode { get; set; }
        public bool IsMasterOrg { get; set; }
        public string OrgType { get; set; } = string.Empty;
        public string? LeaderName { get; set; }
        public string Status { get; set; } = string.Empty;
        public int Sort { get; set; }
        public List<TreeVo>? Children { get; set; }

        public static TreeVo From(DepartmentEntity d) => Mapper.Map(d);

        /// <summary>把扁平部门列表组装成精简树（选择器用，按 ParentCode 分组）</summary>
        public static List<TreeVo> BuildTree(IEnumerable<DepartmentEntity> departments, string rootParentCode = "")
        {
            var nodes = departments.ToList();
            if (nodes.Count == 0)
                return new List<TreeVo>();

            var voByCode = nodes.ToDictionary(d => d.Code, From);
            var childrenMap = nodes
                .GroupBy(d => string.IsNullOrEmpty(d.ParentCode) ? "" : d.ParentCode!)
                .ToDictionary(g => g.Key, g => g.ToList());

            foreach (var department in nodes)
            {
                if (childrenMap.TryGetValue(department.Code, out var children) && children.Count > 0)
                    voByCode[department.Code].Children = children.Select(c => voByCode[c.Code]).ToList();
            }

            var roots = childrenMap.TryGetValue(rootParentCode, out var rootList) ? rootList : new List<DepartmentEntity>();
            return roots.Select(r => voByCode[r.Code]).ToList();
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapperIgnoreTarget(nameof(TreeVo.Children))]
            [MapProperty(nameof(DepartmentEntity.OrgType), nameof(TreeVo.OrgType), Use = nameof(OrgTypeToString))]
            [MapProperty(nameof(DepartmentEntity.Status), nameof(TreeVo.Status), Use = nameof(StatusToString))]
            public static partial TreeVo Map(DepartmentEntity d);

            private static string OrgTypeToString(DepartmentEntity.OrgTypeEnum value) => value.ToString();

            private static string StatusToString(DepartmentEntity.StatusEnum value) => value.ToString();
        }
        #endregion
    }

    /// <summary>部门岗位子表视图对象</summary>
    [GenerateShape]
    public partial class SubPostVo
    {
        public string? Code { get; set; }
        public string? DeptCode { get; set; }
        public string Name { get; set; } = string.Empty;
        public string? Category { get; set; }
        public string? Level { get; set; }
        public int? Sort { get; set; }
        public string? Status { get; set; }
        public string? Remark { get; set; }

        public static SubPostVo From(PostEntity p) => Mapper.Map(p);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapProperty(nameof(PostEntity.Level), nameof(SubPostVo.Level), Use = nameof(LevelToString))]
            [MapProperty(nameof(PostEntity.Status), nameof(SubPostVo.Status), Use = nameof(StatusToString))]
            public static partial SubPostVo Map(PostEntity p);

            private static string LevelToString(PostEntity.LevelEnum value) => value.ToString();

            private static string StatusToString(PostEntity.StatusEnum value) => value.ToString();
        }
        #endregion
    }

    /// <summary>岗位视图对象（对应前端 PostVO）</summary>
    [GenerateShape]
    public partial class PostVo
    {
        public long Id { get; set; }
        public string DeptCode { get; set; } = string.Empty;
        public string? DepartmentName { get; set; }
        public string? DepartmentCode { get; set; }
        public string Code { get; set; } = string.Empty;
        public string Name { get; set; } = string.Empty;
        public string? Category { get; set; }
        public string? Level { get; set; }
        public string? LevelName { get; set; }
        public int Sort { get; set; }
        public string? Status { get; set; }
        public string? Remark { get; set; }
        public DateTime CreateTime { get; set; }
        public DateTime UpdateTime { get; set; }

        public static PostVo From(PostEntity p, DepartmentEntity? dept) => new()
        {
            Id = p.Id,
            DeptCode = p.DeptCode,
            DepartmentName = dept?.Name,
            DepartmentCode = dept?.Code,
            Code = p.Code,
            Name = p.Name,
            Category = p.Category,
            Level = p.Level.ToString(),
            LevelName = GetLevelName(p.Level),
            Sort = p.Sort,
            Status = p.Status.ToString(),
            Remark = p.Remark,
            CreateTime = p.CreateTime,
            UpdateTime = p.UpdateTime
        };

        private static string GetLevelName(PostEntity.LevelEnum level) => level switch
        {
            PostEntity.LevelEnum.JUNIOR => "初级",
            PostEntity.LevelEnum.MIDDLE => "中级",
            PostEntity.LevelEnum.SENIOR => "高级",
            PostEntity.LevelEnum.EXPERT => "资深",
            PostEntity.LevelEnum.MASTER => "专家",
            _ => level.ToString()
        };
    }

    /// <summary>岗位等级选项视图对象</summary>
    [GenerateShape]
    public partial class PostLevelVo
    {
        public string Level { get; set; } = string.Empty;
        public string Name { get; set; } = string.Empty;
    }

    /// <summary>用户选项视图对象（负责人下拉）</summary>
    [GenerateShape]
    public partial class UserOptionVo
    {
        public string Code { get; set; } = string.Empty;
        public string Username { get; set; } = string.Empty;
        public string Name { get; set; } = string.Empty;

        public static UserOptionVo From(UserEntity u) => Mapper.Map(u);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapProperty(nameof(UserEntity.Code), nameof(UserOptionVo.Code))]
            [MapProperty(nameof(UserEntity.Code), nameof(UserOptionVo.Username))]
            [MapPropertyFromSource(nameof(UserOptionVo.Name), Use = nameof(BuildName))]
            public static partial UserOptionVo Map(UserEntity u);

            private static string BuildName(UserEntity u)
                => string.IsNullOrEmpty(u.Nickname) ? u.UserName ?? "" : u.Nickname!;
        }
        #endregion
    }
}
