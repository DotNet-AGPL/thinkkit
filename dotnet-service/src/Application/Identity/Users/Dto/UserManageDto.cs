using System.ComponentModel.DataAnnotations;
using Riok.Mapperly.Abstractions;
using UserEntity = Domain.Identity.Aggregates.UserAggregate.User;
using UserDepartmentEntity = Domain.Identity.Aggregates.UserAggregate.UserDepartment;
using PolyType;

namespace Application.Identity.Users.Dto;

/// <summary>用户管理页 - 入参 DTO</summary>
[GenerateShape]
public partial class UserManageDto
{
    /// <summary>创建用户请求</summary>
    [GenerateShape]
    public partial class CreateDto
    {
        /// <summary>编码，必填，3-50字符，只能包含字母数字下划线</summary>
        [Required(ErrorMessage = "编码不能为空")]
        [StringLength(50, MinimumLength = 3)]
        [RegularExpression("^[a-zA-Z0-9_]+$")]
        public string Code { get; set; } = string.Empty;

        /// <summary>用户名/姓名，必填，2-50字符</summary>
        [Required(ErrorMessage = "用户名不能为空")]
        public string Username { get; set; } = string.Empty;

        /// <summary>密码，必填，6-100字符</summary>
        [Required(ErrorMessage = "密码不能为空")]
        public string Password { get; set; } = string.Empty;

        /// <summary>手机号</summary>
        public string? Phone { get; set; }

        /// <summary>邮箱</summary>
        public string? Email { get; set; }

        /// <summary>昵称</summary>
        public string? Nickname { get; set; }

        /// <summary>性别</summary>
        public string? Gender { get; set; }

        /// <summary>是否管理员</summary>
        public bool IsAdmin { get; set; }

        /// <summary>用户部门（含岗位、直属上级）</summary>
        public List<DepartmentDto>? Departments { get; set; }

        public UserEntity ToEntity()
        {
            var user = Mapper.Create(this);
            user.Gender = UserEntity.ParseGender(Gender) ?? UserEntity.GenderEnum.UNKNOWN;
            return user;
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Source)]
        private static partial class Mapper
        {
            [MapperIgnoreSource(nameof(CreateDto.Password))]
            [MapperIgnoreSource(nameof(CreateDto.Gender))]
            [MapperIgnoreSource(nameof(CreateDto.Departments))]
            [MapProperty(nameof(CreateDto.Username), nameof(UserEntity.UserName))]
            [MapProperty(nameof(CreateDto.Phone), nameof(UserEntity.PhoneNumber))]
            public static partial UserEntity Create(CreateDto request);
        }
        #endregion
    }

    /// <summary>更新用户请求</summary>
    [GenerateShape]
    public partial class UpdateDto
    {
        /// <summary>用户编码（业务主键，不可修改）</summary>
        public string Code { get; set; } = string.Empty;

        /// <summary>用户名/姓名</summary>
        public string? Username { get; set; }

        /// <summary>手机号</summary>
        public string? Phone { get; set; }

        /// <summary>邮箱</summary>
        public string? Email { get; set; }

        /// <summary>昵称</summary>
        public string? Nickname { get; set; }

        /// <summary>性别</summary>
        public string? Gender { get; set; }

        /// <summary>是否管理员</summary>
        public bool? IsAdmin { get; set; }

        /// <summary>用户部门（含岗位、直属上级）；为空表示不修改</summary>
        public List<DepartmentDto>? Departments { get; set; }
    }

    /// <summary>修改密码请求</summary>
    [GenerateShape]
    public partial class ChangePasswordDto
    {
        /// <summary>旧密码</summary>
        [Required(ErrorMessage = "旧密码不能为空")]
        public string OldPassword { get; set; } = string.Empty;

        /// <summary>新密码</summary>
        [Required(ErrorMessage = "新密码不能为空")]
        [StringLength(100, MinimumLength = 6)]
        public string NewPassword { get; set; } = string.Empty;
    }

    /// <summary>更新个人资料请求</summary>
    [GenerateShape]
    public partial class UpdateProfileDto
    {
        /// <summary>个人简介（备注）</summary>
        public string? Remarks { get; set; }
    }

    /// <summary>用户部门项（创建/更新用户时提交，支持部门维度直属上级）</summary>
    [GenerateShape]
    public partial class DepartmentDto
    {
        /// <summary>关联ID（更新时用于差异同步；新增为空）</summary>
        public long? Id { get; set; }

        /// <summary>用户编码</summary>
        public string? UserCode { get; set; }

        /// <summary>部门编码</summary>
        public string DeptCode { get; set; } = string.Empty;

        /// <summary>岗位编码</summary>
        public string? PostCode { get; set; }

        /// <summary>岗位名称</summary>
        public string? PostName { get; set; }

        /// <summary>直属上级编码（该部门维度，上级的用户编码）</summary>
        public string? DirectSuperiorCode { get; set; }

        /// <summary>是否主部门</summary>
        public bool IsMain { get; set; }

        /// <summary>排序</summary>
        public int Sort { get; set; }

        /// <summary>备注</summary>
        public string? Remark { get; set; }

        public UserDepartmentEntity ToEntity(string code, string userCode)
        {
            var row = Mapper.Create(this);
            row.Code = code;
            row.UserCode = userCode;
            return row;
        }

        public void ApplyTo(UserDepartmentEntity row, string userCode)
        {
            Mapper.Apply(this, row);
            row.UserCode = userCode;
        }

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Source)]
        private static partial class Mapper
        {
            [MapperIgnoreSource(nameof(DepartmentDto.Id))]
            [MapperIgnoreSource(nameof(DepartmentDto.UserCode))]
            public static partial UserDepartmentEntity Create(DepartmentDto dto);

            [MapperIgnoreSource(nameof(DepartmentDto.Id))]
            [MapperIgnoreSource(nameof(DepartmentDto.UserCode))]
            public static partial void Apply(DepartmentDto dto, UserDepartmentEntity row);
        }
        #endregion
    }
}
