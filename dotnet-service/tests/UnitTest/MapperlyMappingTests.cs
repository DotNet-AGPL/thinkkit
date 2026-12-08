using Application.Audit.OperationConfigs.Dto;
using Application.Audit.OperationConfigs.Vo;
using Application.BI.BiReports.Vo;
using Application.Identity.Departments.Dto;
using Application.Identity.Departments.Vo;
using Application.Identity.Menus.Dto;
using Application.Identity.Menus.Vo;
using Application.Identity.Roles.Vo;
using Application.Identity.Users.Dto;
using Application.Identity.Users.Vo;
using Application.Notice.Notice.Dto;
using Application.Permission.Vo;
using Application.Storage.BusinessFile.Dto;
using Application.Storage.PersonalFile.Dto;
using Domain.BI.Aggregates.BiReportAggregate;
using Domain.Identity.Aggregates.MenuAggregate;
using Domain.Identity.Aggregates.RoleAggregate;
using Domain.Permission.Aggregates.EntityMetaAggregate;
using MenuEntity = Domain.Identity.Aggregates.MenuAggregate.Menu;
using DepartmentEntity = Domain.Identity.Aggregates.DepartmentAggregate.Department;
using PostEntity = Domain.Identity.Aggregates.DepartmentAggregate.Post;
using RoleEntity = Domain.Identity.Aggregates.RoleAggregate.Role;
using UserEntity = Domain.Identity.Aggregates.UserAggregate.User;
using UserDepartmentEntity = Domain.Identity.Aggregates.UserAggregate.UserDepartment;
using NoticeEntity = Domain.Notice.Aggregates.NoticeAggregate.Notice;
using BusinessFileEntity = Domain.Storage.Aggregates.BusinessFileAggregate.BusinessFile;
using PersonalFileEntity = Domain.Storage.Aggregates.PersonalFileAggregate.PersonalFile;

namespace UnitTest;

public class MapperlyMappingTests
{
    [Fact]
    public void MenuManageDto_Create_And_ApplyTo()
    {
        var entity = new MenuManageDto.SaveDto { Name = "菜单", MenuType = "BUTTON", Sort = null, Status = null }.ToEntity();
        Assert.Equal(MenuEntity.MenuTypeEnum.BUTTON, entity.MenuType);
        Assert.Equal(0, entity.Sort);
        Assert.True(entity.Status);
        Assert.False(string.IsNullOrEmpty(entity.Code));

        var menu = new MenuEntity { Name = "old", Description = "old", MenuType = MenuEntity.MenuTypeEnum.MENU, Sort = 1, Status = true };
        new MenuManageDto.SaveDto { Name = "新", Description = "d", MenuType = "BUTTON", Sort = 3, Status = false }.ApplyTo(menu);
        Assert.Equal("新", menu.Name);
        Assert.Equal("d", menu.Description);
        Assert.Equal(MenuEntity.MenuTypeEnum.BUTTON, menu.MenuType);
        Assert.Equal(3, menu.Sort);
        Assert.False(menu.Status);
    }

    [Fact]
    public void MenuManageVo_MapTypeToString()
    {
        var menu = new MenuEntity { Code = "M", Name = "菜单", MenuType = MenuEntity.MenuTypeEnum.MENU, Status = true };
        Assert.Equal("MENU", MenuManageVo.MenuVo.From(menu).MenuType);
        Assert.Equal("MENU", MenuManageVo.ListVo.From(menu).MenuType);
    }

    [Fact]
    public void Department_ListDto_OrgTypeAndStatus()
    {
        var dept = new DepartmentEntity
        {
            Code = "D1",
            Name = "总部",
            OrgType = DepartmentEntity.OrgTypeEnum.COMPANY,
            Status = DepartmentEntity.StatusEnum.ENABLED,
            IsMasterOrg = true
        };

        var dto = DepartmentManageVo.ListVo.From(dept);
        Assert.Equal("COMPANY", dto.OrgType);
        Assert.Equal("公司", dto.OrgTypeName);
        Assert.Equal("ENABLED", dto.Status);
        Assert.True(dto.IsMasterOrg);

        var tree = DepartmentManageVo.TreeVo.From(dept);
        Assert.Equal("COMPANY", tree.OrgType);
        Assert.Equal("ENABLED", tree.Status);

        var post = DepartmentManageVo.SubPostVo.From(new PostEntity
        {
            Code = "P1",
            Name = "岗位",
            Level = PostEntity.LevelEnum.JUNIOR,
            Status = PostEntity.StatusEnum.ENABLED
        });
        Assert.Equal("JUNIOR", post.Level);
        Assert.Equal("ENABLED", post.Status);
    }

    [Fact]
    public void UserManageVo_And_UserManageDto()
    {
        var user = new UserEntity
        {
            Id = 3,
            Code = "U1",
            UserName = "alice",
            Nickname = "Alice",
            PhoneNumber = "138",
            Email = "a@b.c",
            Gender = UserEntity.GenderEnum.FEMALE,
            IsAdmin = true
        };

        var vo = UserManageVo.DetailVo.From(user);
        Assert.Equal("alice", vo.Username);
        Assert.Equal("138", vo.Phone);
        Assert.Equal("FEMALE", vo.Gender);
        Assert.True(vo.IsAdmin);

        var created = new UserManageDto.CreateDto
        {
            Code = "U2",
            Username = "bob",
            Phone = "139",
            Email = "b@c.d",
            Gender = "male",
            IsAdmin = false
        }.ToEntity();

        Assert.Equal("U2", created.Code);
        Assert.Equal("bob", created.UserName);
        Assert.Equal("139", created.PhoneNumber);
        Assert.Equal(UserEntity.GenderEnum.MALE, created.Gender);
    }

    [Fact]
    public void RoleManageVo_DetailVo_StatusName()
    {
        var role = new RoleEntity { Id = 1, Code = "R1", Name = "管理员", Status = true, Sort = 2 };
        Assert.Equal("启用", RoleManageVo.DetailVo.From(role).StatusName);
        Assert.Equal("R1", RoleManageVo.DetailVo.From(role).Code);
    }

    [Fact]
    public void EntityMetaVo_ColumnComment_Rename()
    {
        var meta = new EntityMeta { Id = 1, FieldDesc = "描述", ColumnName = "col", FieldName = "字段" };
        var vo = EntityMetaVo.From(meta);
        Assert.Equal("描述", vo.ColumnComment);
        Assert.Equal("col", vo.ColumnName);
        Assert.Equal("字段", vo.FieldName);
    }

    [Fact]
    public void BI_ReportVo_EnumToString()
    {
        var report = new BiReport
        {
            Code = "B1",
            ReportName = "报表",
            ReportType = BiReport.ReportTypeEnum.CHART,
            Status = BiReport.StatusEnum.DISABLED
        };
        var reportVo = BiReportManageVo.ReportVo.From(report, 0, null);
        Assert.Equal("CHART", reportVo.ReportType);
        Assert.Equal("DISABLED", reportVo.Status);
        Assert.Null(reportVo.TenantId);
    }

    [Fact]
    public void NoticeManageDto_Create_And_ApplyTo()
    {
        var entity = new NoticeManageDto.SaveDto
        {
            Title = "停服",
            Content = "内容",
            NoticeType = "urgent",
            Level = "important",
            IsTop = null,
            Sort = null,
            Status = null,
            PublishTime = new DateTime(2026, 10, 5)
        }.ToEntity("N1");

        Assert.Equal("N1", entity.Code);
        Assert.Equal("停服", entity.Title);
        Assert.Equal("内容", entity.Content);
        Assert.Equal(NoticeEntity.NoticeTypeEnum.URGENT, entity.NoticeType);   // 大小写不敏感解析
        Assert.Equal(NoticeEntity.LevelEnum.IMPORTANT, entity.Level);
        Assert.False(entity.IsTop);                                            // 可空缺省
        Assert.Equal(0, entity.Sort);
        Assert.True(entity.Status);
        Assert.Equal(new DateTime(2026, 10, 5), entity.PublishTime);

        // ApplyTo：覆盖业务字段、保留 Code 不变
        var target = new NoticeEntity
        {
            Code = "KEEP",
            Title = "old",
            NoticeType = NoticeEntity.NoticeTypeEnum.NOTICE,
            Level = NoticeEntity.LevelEnum.NORMAL
        };
        new NoticeManageDto.SaveDto
        {
            Title = "新标题",
            Content = "新内容",
            NoticeType = "maintenance",
            Level = "normal",
            IsTop = true,
            Sort = 9,
            Status = false
        }.ApplyTo(target);

        Assert.Equal("KEEP", target.Code);
        Assert.Equal("新标题", target.Title);
        Assert.Equal("新内容", target.Content);
        Assert.Equal(NoticeEntity.NoticeTypeEnum.MAINTENANCE, target.NoticeType);
        Assert.True(target.IsTop);
        Assert.Equal(9, target.Sort);
        Assert.False(target.Status);
    }

    [Fact]
    public void FileManageDto_Create_And_ApplyTo()
    {
        var pf = new PersonalFileManageDto.SaveDto { FileData = "{\"a\":1}", Remark = "个人" }.ToEntity("PF1");
        Assert.Equal("PF1", pf.Code);
        Assert.Equal("{\"a\":1}", pf.FileData);
        Assert.Equal("个人", pf.Remark);

        var pfTarget = new PersonalFileEntity { Code = "KEEP", FileData = "old", Remark = "old" };
        new PersonalFileManageDto.SaveDto { FileData = "{\"a\":2}", Remark = "改" }.ApplyTo(pfTarget);
        Assert.Equal("KEEP", pfTarget.Code);          // Code 不被覆盖
        Assert.Equal("{\"a\":2}", pfTarget.FileData);
        Assert.Equal("改", pfTarget.Remark);

        var bf = new BusinessFileManageDto.SaveDto { FileData = "{\"b\":1}", Remark = "业务" }.ToEntity("BF1");
        Assert.Equal("BF1", bf.Code);
        Assert.Equal("业务", bf.Remark);

        var bfTarget = new BusinessFileEntity { Code = "KEEP2", Remark = "old" };
        new BusinessFileManageDto.SaveDto { Remark = "改2" }.ApplyTo(bfTarget);
        Assert.Equal("KEEP2", bfTarget.Code);
        Assert.Equal("改2", bfTarget.Remark);
        Assert.Null(bfTarget.FileData);               // 未传即置空
    }


    [Fact]
    public void OperationConfigManageVo_EntityInfoVo_From_EntityMeta()
    {
        var vo = OperationConfigManageVo.EntityInfoVo.From(new EntityMeta
        {
            TableName = "notice",
            EntityClass = "A.B.C",
            EntityName = "会议信息"
        });

        Assert.Equal("notice", vo.TableName);
        Assert.Equal("A.B.C", vo.EntityClass);
        Assert.Equal("会议信息", vo.EntityName);
        Assert.Equal("会议信息", vo.TableComment);   // 直接取实体名
        Assert.Equal("C", vo.ModuleName);            // 派生：类名第 3 段（领域 EntityMeta.GetModuleName）

        var field = OperationConfigManageVo.FieldInfoVo.From(new EntityMeta
        {
            ColumnName = "phone",
            FieldName = "手机号",
            FieldType = "varchar",
            IsPrimaryKey = true,
            IsLogicDelete = false,
            FillStrategy = "manual"
        });

        Assert.Equal("phone", field.ColumnName);
        Assert.Equal("手机号", field.FieldName);
        Assert.Equal("varchar", field.FieldType);
        Assert.True(field.IsPrimaryKey);
        Assert.False(field.IsLogicDelete);
        Assert.Equal("manual", field.FillStrategy);
    }

    [Fact]
    public void DepartmentManageDto_ToEntity_And_ApplyTo_Conditional()
    {
        var entity = new DepartmentManageDto.SaveDto
        {
            Name = "研发",
            IsMasterOrg = null,
            OrgType = "company",
            Status = "disabled",
            Sort = null,
            LeaderCode = "U1"
        }.ToEntity();

        Assert.Equal("研发", entity.Name);
        Assert.False(entity.IsMasterOrg);                                              // 可空缺省
        Assert.Equal(DepartmentEntity.OrgTypeEnum.COMPANY, entity.OrgType);            // 枚举解析
        Assert.Equal(DepartmentEntity.StatusEnum.DISABLED, entity.Status);
        Assert.Equal(0, entity.Sort);                                                  // 可空缺省
        Assert.Equal("U1", entity.LeaderCode);

        // ApplyTo：可空字段"仅传才改"
        var target = new DepartmentEntity
        {
            Name = "old",
            IsMasterOrg = true,
            OrgType = DepartmentEntity.OrgTypeEnum.GROUP,
            Status = DepartmentEntity.StatusEnum.ENABLED,
            Sort = 9
        };
        new DepartmentManageDto.SaveDto { Name = "新", LeaderName = "张三" }.ApplyTo(target);
        Assert.Equal("新", target.Name);
        Assert.Equal("张三", target.LeaderName);
        Assert.True(target.IsMasterOrg);                                               // 未传 → 不改
        Assert.Equal(DepartmentEntity.OrgTypeEnum.GROUP, target.OrgType);              // 未传 → 不改
        Assert.Equal(DepartmentEntity.StatusEnum.ENABLED, target.Status);
        Assert.Equal(9, target.Sort);
    }

    [Fact]
    public void DepartmentManageDto_PostDto_ToEntity_And_ApplyTo_Conditional()
    {
        var post = new DepartmentManageDto.PostDto
        {
            Name = "主持",
            Level = "senior",
            Status = null,
            Sort = null
        }.ToEntity("D1");

        Assert.Equal("D1", post.DeptCode);                                             // 额外参数 deptCode
        Assert.Equal("主持", post.Name);
        Assert.Equal(PostEntity.LevelEnum.SENIOR, post.Level);                         // 枚举解析
        Assert.Equal(PostEntity.StatusEnum.ENABLED, post.Status);                      // 可空缺省
        Assert.Equal(0, post.Sort);

        var target = new PostEntity { Level = PostEntity.LevelEnum.JUNIOR, Status = PostEntity.StatusEnum.DISABLED, Sort = 5 };
        new DepartmentManageDto.PostDto { Name = "改", Category = "C" }.ApplyTo(target);
        Assert.Equal("改", target.Name);
        Assert.Equal("C", target.Category);
        Assert.Equal(PostEntity.LevelEnum.JUNIOR, target.Level);                       // 未传 → 不改
        Assert.Equal(PostEntity.StatusEnum.DISABLED, target.Status);
        Assert.Equal(5, target.Sort);
    }

    [Fact]
    public void MenuManageVo_NavVo_From_Menu()
    {
        var nav = MenuManageVo.NavVo.From(new MenuEntity
        {
            Code = "M1",
            Name = "会议管理",
            Icon = "Calendar",
            Path = "/sys/NoticeManage"
        });

        Assert.Equal("M1", nav.Code);
        Assert.Equal("会议管理", nav.Name);
        Assert.Equal("Calendar", nav.Icon);
        Assert.Equal("/sys/NoticeManage", nav.Path);
        Assert.Null(nav.Children);                                                     // 子节点由树构建填充
    }

    [Fact]
    public void UserManageVo_DepartmentVo_From_UserDepartment_WithLookedUpNames()
    {
        var vo = UserManageVo.DepartmentVo.From(new UserDepartmentEntity
        {
            Id = 5,
            UserCode = "U1",
            DeptCode = "D1",
            IsMain = true,
            PostCode = "P1",
            PostName = "主持",
            DirectSuperiorCode = "U9",
            Sort = 3,
            Remark = "r"
        }, "研发部", "张三");

        Assert.Equal(5, vo.Id);
        Assert.Equal("U1", vo.UserCode);
        Assert.Equal("D1", vo.DeptCode);
        Assert.Equal("研发部", vo.DeptName);          // 额外参数 deptName
        Assert.True(vo.IsMain);
        Assert.Equal("P1", vo.PostCode);
        Assert.Equal("主持", vo.PostName);
        Assert.Equal("U9", vo.DirectSuperiorCode);
        Assert.Equal("张三", vo.DirectSuperiorName);   // 额外参数 directSuperiorName
        Assert.Equal(3, vo.Sort);
        Assert.Equal("r", vo.Remark);
    }
}
