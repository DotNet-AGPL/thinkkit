package com.thinkkit.sysModule.sysDept;

import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysDept.domain.Department;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 部门领域行为契约（对齐 .NET Department.ChangeParent / SetStatus / MarkMasterOrg）
 */
@DisplayName("部门领域行为")
class DepartmentDomainTest {

    private static Department dept(String code, String ancestors) {
        var d = new Department();
        d.setCode(code);
        d.setAncestors(ancestors);
        return d;
    }

    @Test
    @DisplayName("changeParent(null) 归为顶级部门")
    void changeParentToRoot() {
        var d = dept("A", "A1,A2");
        d.changeParent(null);
        assertEquals("", d.getParentCode());
        assertEquals("", d.getAncestors());
    }

    @Test
    @DisplayName("changeParent 派生 ancestors")
    void changeParentDerivesAncestors() {
        var d = dept("C", "");
        var parent = dept("B", "A");
        d.changeParent(parent);
        assertEquals("B", d.getParentCode());
        assertEquals("A,B", d.getAncestors());
    }

    @Test
    @DisplayName("不能将自己设为父部门（4007）")
    void cannotBeOwnParent() {
        var d = dept("A", "");
        var e = assertThrows(BusinessException.class, () -> d.changeParent(d));
        assertEquals(4007, e.getCode());
    }

    @Test
    @DisplayName("不能将子孙设为父部门（4008）")
    void cannotUseDescendantAsParent() {
        var d = dept("A", "");
        var descendant = dept("B", "A");   // B 的祖级路径包含 A
        var e = assertThrows(BusinessException.class, () -> d.changeParent(descendant));
        assertEquals(4008, e.getCode());
    }

    @Test
    @DisplayName("主组织不能禁用（4011）")
    void masterOrgCannotBeDisabled() {
        var d = dept("A", "");
        d.setIsMasterOrg(true);
        var e = assertThrows(BusinessException.class,
                () -> d.changeStatus(Department.Status.DISABLED));
        assertEquals(4011, e.getCode());
        assertTrue(d.getStatus() == null || d.getStatus() != Department.Status.DISABLED);
    }

    @Test
    @DisplayName("非主组织可禁用，主组织可取消标记")
    void nonMasterOrgCanBeDisabled() {
        var d = dept("A", "");
        d.setIsMasterOrg(false);
        d.changeStatus(Department.Status.DISABLED);
        assertEquals(Department.Status.DISABLED, d.getStatus());

        d.markMasterOrg(true);
        assertTrue(d.getIsMasterOrg());
    }
}
