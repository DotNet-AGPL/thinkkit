package com.thinkkit.common;

import com.thinkkit.sysModule.sysBiReport.domain.BiReport;
import com.thinkkit.sysModule.sysBiReport.dto.BiReportManageDto;
import com.thinkkit.sysModule.sysOperation.domain.OperationConfig;
import com.thinkkit.sysModule.sysOperation.dto.OperationConfigManageDto;
import com.thinkkit.sysModule.sysDept.domain.Department;
import com.thinkkit.sysModule.sysDept.domain.Department.OrgType;
import com.thinkkit.sysModule.sysDept.domain.Department.Status;
import com.thinkkit.sysModule.sysDept.dto.DepartmentManageDto;
import com.thinkkit.sysModule.sysMenu.domain.Menu;
import com.thinkkit.sysModule.sysMenu.domain.Menu.MenuTypeEnum;
import com.thinkkit.sysModule.sysMenu.dto.MenuManageDto;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartment;
import com.thinkkit.sysModule.sysRole.domain.Role;
import com.thinkkit.sysModule.sysRole.dto.RoleManageDto;
import com.thinkkit.sysModule.sysUser.dto.UserManageDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DTO → 实体映射语义契约（对齐 .NET Mapperly 的 ApplyTo）
 *
 * <p>两条规则：</p>
 * <ol>
 *   <li>普通可空字段：null 覆盖 —— 支持清空（例：icon / remark / description）</li>
 *   <li>不可改或"null 表示不改"的字段：保持原值（id / code / ancestors / status / sort / 枚举）</li>
 * </ol>
 *
 * <p>注意：{@link BaseEntity} 的 setter 不带链式返回（@Data 无 @Accessors），
 * 因此继承字段（id/code/remark…）需单独赋值。</p>
 */
@DisplayName("DTO ApplyTo 语义（清空 vs 保持）")
class DtoApplyToSemanticsTest {

    // ==================== 菜单 ====================

    @Test
    @DisplayName("菜单：icon 传 null 可清空；menuType/sort/status 传 null 保持原值")
    void menuApplyToClearsNullableAndKeepsDefaults() {
        var menu = new Menu()
                .setAncestors("A1")
                .setIcon("HomeFilled")
                .setMenuType(MenuTypeEnum.DIRECTORY)
                .setSort(3)
                .setStatus(true);
        menu.setCode("HOME");

        var dto = new MenuManageDto.SaveDto()
                .setAncestors("B1")
                .setName("首页")
                .setIcon(null)
                .setMenuType(null)
                .setSort(null)
                .setStatus(null);
        dto.setCode("OTHER");

        dto.applyTo(menu);

        assertNull(menu.getIcon(), "icon 传 null 应被清空");
        assertEquals("首页", menu.getName());
        assertEquals(MenuTypeEnum.DIRECTORY, menu.getMenuType(), "menuType 传 null 应保持原值");
        assertEquals(3, menu.getSort(), "sort 传 null 应保持原值");
        assertTrue(menu.getStatus(), "status 传 null 应保持原值");
        assertEquals("HOME", menu.getCode(), "code 不可被覆盖");
        assertEquals("A1", menu.getAncestors(), "ancestors 由业务计算，映射时不可覆盖");
    }

    @Test
    @DisplayName("菜单：menuType/sort/status 有值时正常覆盖")
    void menuApplyToOverwritesWhenProvided() {
        var menu = new Menu()
                .setMenuType(MenuTypeEnum.DIRECTORY)
                .setSort(1)
                .setStatus(true);

        new MenuManageDto.SaveDto()
                .setMenuType(MenuTypeEnum.BUTTON)
                .setSort(9)
                .setStatus(false)
                .applyTo(menu);

        assertEquals(MenuTypeEnum.BUTTON, menu.getMenuType());
        assertEquals(9, menu.getSort());
        assertEquals(Boolean.FALSE, menu.getStatus());
    }

    // ==================== 部门 ====================

    @Test
    @DisplayName("部门：remark 传 null 可清空；status/sort/isMasterOrg/orgType 保持原值")
    void departmentApplyToClearsNullableAndKeepsDefaults() {
        var dept = new Department()
                .setParentCode("P1")
                .setStatus(Status.ENABLED)
                .setSort(7)
                .setIsMasterOrg(true)
                .setOrgType(OrgType.DEPARTMENT);
        dept.setRemark("待清空");
        dept.setCode("D1");

        var dto = new DepartmentManageDto.SaveDto()
                .setParentCode("P2")
                .setName("市场部")
                .setRemark(null)
                .setStatus(null)
                .setSort(null)
                .setIsMasterOrg(null)
                .setOrgType(null);
        dto.setCode("D2");

        dto.applyTo(dept);

        assertNull(dept.getRemark(), "remark 传 null 应被清空");
        assertEquals("市场部", dept.getName());
        assertEquals(Status.ENABLED, dept.getStatus(), "status 传 null 应保持原值");
        assertEquals(7, dept.getSort(), "sort 传 null 应保持原值");
        assertEquals(Boolean.TRUE, dept.getIsMasterOrg(), "isMasterOrg 传 null 应保持原值");
        assertEquals(OrgType.DEPARTMENT, dept.getOrgType(), "orgType 传 null 应保持原值");
        assertEquals("D1", dept.getCode(), "code 不可被覆盖");
        assertEquals("P1", dept.getParentCode(), "parentCode 由领域方法处理，映射时不可覆盖");
    }

    // ==================== 角色 ====================

    @Test
    @DisplayName("角色：description 传 null 可清空；name 空白不覆盖；status/sort 保持原值")
    void roleApplyToClearsDescriptionAndKeepsNameWhenBlank() {
        var role = new Role()
                .setName("角色A")
                .setDescription("待清空")
                .setStatus(true)
                .setSort(5);
        role.setCode("R1");

        new RoleManageDto.UpdateDto()
                .setName("  ")
                .setDescription(null)
                .setStatus(null)
                .setSort(null)
                .applyTo(role);

        assertNull(role.getDescription(), "description 传 null 应被清空");
        assertEquals("角色A", role.getName(), "name 空白时不应覆盖");
        assertEquals(Boolean.TRUE, role.getStatus(), "status 传 null 应保持原值");
        assertEquals(5, role.getSort(), "sort 传 null 应保持原值");
    }

    @Test
    @DisplayName("角色：name 有值时正常覆盖")
    void roleApplyToOverwritesNameWhenProvided() {
        var role = new Role().setName("角色A");
        new RoleManageDto.UpdateDto().setName("角色B").applyTo(role);
        assertEquals("角色B", role.getName());
    }

    // ==================== BI 报表 ====================

    @Test
    @DisplayName("BI 报表：description 传 null 可清空；code 不可被覆盖")
    void biReportApplyToClearsDescriptionAndKeepsCode() {
        var report = new BiReport()
                .setReportName("报表A")
                .setDescription("待清空");
        report.setCode("BR1");

        var dto = new BiReportManageDto.SaveDto()
                .setReportName("报表B")
                .setDescription(null);
        dto.setCode("BR2");

        dto.applyTo(report);

        assertNull(report.getDescription(), "description 传 null 应被清空");
        assertEquals("报表B", report.getReportName());
        assertEquals("BR1", report.getCode(), "code 不可被覆盖");
    }

    // ==================== 操作配置 ====================

    @Test
    @DisplayName("操作配置：remark 传 null 可清空；id 不可被覆盖")
    void operationConfigApplyToClearsRemarkAndKeepsId() {
        var config = new OperationConfig().setTableName("sys_user");
        config.setId(5L);
        config.setRemark("待清空");

        var dto = new OperationConfigManageDto.ConfigDto()
                .setTableName("sys_user")
                .setRemark(null);
        dto.setId(6L);

        dto.applyTo(config);

        assertNull(config.getRemark(), "remark 传 null 应被清空");
        assertEquals(5L, config.getId(), "id 不可被覆盖");
        assertEquals("sys_user", config.getTableName());
    }

    // ==================== 用户部门关系 ====================

    @Test
    @DisplayName("用户部门：remark 传 null 可清空；id 不可被覆盖")
    void userDepartmentApplyToClearsRemarkAndKeepsId() {
        var relation = new UserDepartment()
                .setUserCode("U1")
                .setDeptCode("D1")
                .setPostName("工程师");
        relation.setRemark("待清空");
        relation.setId(9L);

        new UserManageDto.DepartmentDto()
                .setUserCode("U1")
                .setDeptCode("D1")
                .setPostName(null)
                .setRemark(null)
                .applyTo(relation);

        // dto.id = 99 但映射应忽略 id
        assertEquals(9L, relation.getId(), "id 不可被覆盖");
        assertNull(relation.getPostName(), "postName 传 null 应被清空");
        assertNull(relation.getRemark(), "remark 传 null 应被清空");
        assertEquals("U1", relation.getUserCode());
    }
}
