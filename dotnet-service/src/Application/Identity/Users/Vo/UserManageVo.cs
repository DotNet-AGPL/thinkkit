using Riok.Mapperly.Abstractions;
using UserEntity = Domain.Identity.Aggregates.UserAggregate.User;
using UserDepartmentEntity = Domain.Identity.Aggregates.UserAggregate.UserDepartment;
using PolyType;

namespace Application.Identity.Users.Vo;

/// <summary>用户管理页 - 视图对象</summary>
[GenerateShape]
public partial class UserManageVo
{
    /// <summary>用户分页列表项</summary>
    [GenerateShape]
    public partial class PageVo
    {
        public long Id { get; set; }
        public string Code { get; set; } = string.Empty;
        public string Username { get; set; } = string.Empty;
        public string? Nickname { get; set; }
        public string? Phone { get; set; }
        public string? Email { get; set; }
        public string? Gender { get; set; }
        public string? Status { get; set; }
        public bool IsAdmin { get; set; }
        public string? DeptCode { get; set; }
        public string? DepartmentName { get; set; }
        public string? PostName { get; set; }
        public DateTime CreateTime { get; set; }

        public static IQueryable<PageVo> Project(IQueryable<UserEntity> query) => Mapper.Project(query);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial IQueryable<PageVo> Project(IQueryable<UserEntity> query);

            [MapProperty(nameof(UserEntity.UserName), nameof(PageVo.Username))]
            [MapProperty(nameof(UserEntity.PhoneNumber), nameof(PageVo.Phone))]
            [MapProperty(nameof(UserEntity.Gender), nameof(PageVo.Gender), Use = nameof(GenderToString))]
            [MapProperty(nameof(UserEntity.Status), nameof(PageVo.Status), Use = nameof(StatusToString))]
            // DeptCode/DepartmentName/PostName 为列表富集字段（实体无同名成员，由查询后填充）：
            // 该映射声明为"部分映射"，不参与目标全量校验，避免为每个富集字段堆 <see cref="MapperIgnoreTargetAttribute"/>
            [MapperRequiredMapping(RequiredMappingStrategy.None)]
            private static partial PageVo Map(UserEntity user);

            private static string GenderToString(UserEntity.GenderEnum value) => value.ToString();

            private static string StatusToString(UserEntity.StatusEnum value) => value.ToString();
        }
        #endregion
    }

    /// <summary>用户详情（含部门）</summary>
    [GenerateShape]
    public partial class DetailVo
    {
        public long Id { get; set; }
        public string Code { get; set; } = string.Empty;
        public string Username { get; set; } = string.Empty;
        public string? Nickname { get; set; }
        public string? Phone { get; set; }
        public string? Email { get; set; }
        public string? Gender { get; set; }
        public string? Status { get; set; }
        public bool IsAdmin { get; set; }
        public string? LastLoginIp { get; set; }
        public DateTime? LastLoginTime { get; set; }
        public string? Remarks { get; set; }
        public DateTime CreateTime { get; set; }
        public List<DepartmentVo>? Departments { get; set; }

        public static DetailVo From(UserEntity user) => Mapper.Map(user);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            [MapperIgnoreTarget(nameof(DetailVo.Departments))]
            [MapProperty(nameof(UserEntity.UserName), nameof(DetailVo.Username))]
            [MapProperty(nameof(UserEntity.PhoneNumber), nameof(DetailVo.Phone))]
            [MapProperty(nameof(UserEntity.Gender), nameof(DetailVo.Gender), Use = nameof(GenderToString))]
            [MapProperty(nameof(UserEntity.Status), nameof(DetailVo.Status), Use = nameof(StatusToString))]
            public static partial DetailVo Map(UserEntity user);

            private static string GenderToString(UserEntity.GenderEnum value) => value.ToString();

            private static string StatusToString(UserEntity.StatusEnum value) => value.ToString();
        }
        #endregion
    }

    /// <summary>用户部门</summary>
    [GenerateShape]
    public partial class DepartmentVo
    {
        public long Id { get; set; }
        public string? UserCode { get; set; }
        public string DeptCode { get; set; } = string.Empty;
        public string? DeptName { get; set; }
        public bool IsMain { get; set; }
        public string? PostCode { get; set; }
        public string? PostName { get; set; }
        public string? DirectSuperiorCode { get; set; }
        public string? DirectSuperiorName { get; set; }
        public int Sort { get; set; }
        public string? Remark { get; set; }

        /// <summary>
        /// 由用户部门实体构建。<paramref name="deptName"/>/<paramref name="directSuperiorName"/> 为
        /// 调用方按编码查得后传入的名称（映射器不查库）。
        /// </summary>
        public static DepartmentVo From(UserDepartmentEntity x, string? deptName, string? directSuperiorName)
            => Mapper.From(x, deptName, directSuperiorName);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial DepartmentVo From(UserDepartmentEntity x, string? deptName, string? directSuperiorName);
        }
        #endregion
    }
}
