package com.thinkkit.sysModule.sysUser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory.LoginStatus;
import com.thinkkit.sysModule.sysOperation.dto.LoginHistoryManageDto;
import com.thinkkit.sysModule.sysUser.vo.UserManageVo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 前端类型契约测试：/user/me 与登录历史查询。
 */
@DisplayName("用户与登录历史契约")
class UserContractTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Test
    @DisplayName("/user/me 序列化字段与前端 UserManageVo.Detail 一致")
    void currentUserJsonMatchesFrontendContract() throws Exception {
        var dept = new UserManageVo.DepartmentVo();
        dept.setId(10L);
        dept.setUserCode("admin");
        dept.setDeptCode("1");
        dept.setIsMain(true);
        dept.setPostCode("P1");
        dept.setPostName("研发");
        dept.setDeptName("技术部");
        dept.setSort(0);

        var vo = new UserManageVo.DetailVo();
        vo.setId(1L);
        vo.setCode("admin");
        vo.setUsername("admin");
        vo.setIsAdmin(true);
        vo.setDepartments(List.of(dept));

        var json = OBJECT_MAPPER.readTree(OBJECT_MAPPER.writeValueAsString(vo));

        assertTrue(json.get("isAdmin").asBoolean(), "应返回 isAdmin，前端据此判断管理员: " + json);
        assertFalse(json.has("admin"), "不应返回 admin: " + json);

        var deptJson = json.get("departments").get(0);
        assertEquals("技术部", deptJson.get("deptName").asText(), "部门名称字段名应为 deptName: " + json);
        assertFalse(deptJson.has("departmentName"), "UserManageVo.DepartmentVo 不应再返回 departmentName: " + json);
    }

    @Test
    @DisplayName("登录历史查询的 loginStatus 接受前端字符串枚举值")
    void loginStatusDeserializesFromFrontendValue() throws Exception {
        var success = OBJECT_MAPPER.readValue("{\"loginStatus\":\"SUCCESS\"}", LoginHistoryManageDto.QueryDto.class);
        assertEquals(LoginStatus.SUCCESS, success.getLoginStatus());

        var failed = OBJECT_MAPPER.readValue("{\"loginStatus\":\"FAILED\"}", LoginHistoryManageDto.QueryDto.class);
        assertEquals(LoginStatus.FAILED, failed.getLoginStatus());
    }
}
