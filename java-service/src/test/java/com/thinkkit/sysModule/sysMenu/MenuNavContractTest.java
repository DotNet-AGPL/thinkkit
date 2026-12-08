package com.thinkkit.sysModule.sysMenu;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.thinkkit.sysModule.sysMenu.application.MenuAppService;
import com.thinkkit.sysModule.sysMenu.domain.Menu;
import com.thinkkit.sysModule.sysMenu.domain.Menu.MenuTypeEnum;
import com.thinkkit.sysModule.sysMenu.domain.MenuRepository;
import com.thinkkit.sysModule.sysMenu.vo.MenuManageVo;
import com.thinkkit.sysModule.sysRelation.domain.RoleMemberRepository;
import com.thinkkit.sysModule.sysRelation.domain.RoleMenuRepository;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartmentRepository;
import com.thinkkit.sysModule.sysUser.domain.UserRepository;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 导航菜单（/menu/nav）契约测试。
 * <p>前端以 {@code code} 作为 el-menu 的 index，缺失会导致所有菜单项共用一个 index（联动高亮/展开失效）。</p>
 * <p>不启动 Spring、不连数据库，仅用 Proxy 桩替换仓储依赖。</p>
 */
@DisplayName("导航菜单契约")
class MenuNavContractTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static MenuAppService newService(List<Menu> enabledMenus) {
        var menuRepository = proxy(MenuRepository.class, method ->
                "findAllEnabledExcludeButton".equals(method.getName()) ? enabledMenus : null);
        return new MenuAppService(
                menuRepository,
                proxy(UserRepository.class, method -> null),
                proxy(RoleMemberRepository.class, method -> null),
                proxy(RoleMenuRepository.class, method -> null),
                proxy(UserDepartmentRepository.class, method -> null));
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, Function<Method, Object> handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> handler.apply(method));
    }

    private static Menu menu(Long id, String code, String parentCode, String name,
                             String icon, String path, MenuTypeEnum menuType) {
        var menu = new Menu();
        menu.setId(id);
        menu.setCode(code);
        menu.setParentCode(parentCode);
        menu.setName(name);
        menu.setIcon(icon);
        menu.setPath(path);
        menu.setMenuType(menuType);
        return menu;
    }

    private static void assertCodePresentAndUnique(List<MenuManageVo.NavVo> nodes, Set<String> codes) {
        for (var node : nodes) {
            assertTrue(StringUtils.isNotBlank(node.getCode()),
                    "导航菜单节点 code 不能为空，否则前端 el-menu index 为 undefined: " + node.getName());
            assertTrue(codes.add(node.getCode()), "导航菜单 code 重复: " + node.getCode());
            if (node.getChildren() != null) {
                assertCodePresentAndUnique(node.getChildren(), codes);
            }
        }
    }

    @Test
    @DisplayName("每个导航节点都带非空且全局唯一的 code，并正确组装父子关系")
    void navTreeCarriesCode() {
        var nav = newService(List.of(
                menu(1L, "SYS", "", "系统管理", "Setting", null, MenuTypeEnum.DIRECTORY),
                menu(2L, "SYS_NOTICE", "SYS", "系统公告", "Bell", "sys/NoticeManage", MenuTypeEnum.MENU),
                menu(3L, "SYS_USER", "SYS", "用户管理", "User", "sys/UserManagement", MenuTypeEnum.MENU),
                menu(4L, "FILE", "", "文件管理", "Folder", null, MenuTypeEnum.DIRECTORY),
                menu(5L, "FILE_PERSONAL", "FILE", "个人文件", "Document", "file/PersonalFile", MenuTypeEnum.MENU)))
                .getSimpleMenuTree();

        assertEquals(2, nav.size(), "应返回 2 个根节点");

        var codes = new HashSet<String>();
        assertCodePresentAndUnique(nav, codes);
        assertEquals(5, codes.size(), "全树 code 数量应与菜单数量一致");

        var system = nav.get(0);
        assertEquals("SYS", system.getCode());
        assertEquals(2, system.getChildren().size());

        var notice = system.getChildren().get(0);
        assertEquals("SYS_NOTICE", notice.getCode());
        assertEquals("系统公告", notice.getName());
        assertEquals("sys/NoticeManage", notice.getPath());
        assertNull(notice.getChildren(), "叶子菜单 children 应为 null（前端已判空）");
    }

    @Test
    @DisplayName("序列化后的 JSON 字段名与前端 Nav 契约一致（code）")
    void serializedJsonContainsCode() throws Exception {
        var nav = newService(List.of(
                menu(1L, "SYS", "", "系统管理", "Setting", null, MenuTypeEnum.DIRECTORY),
                menu(2L, "SYS_NOTICE", "SYS", "系统公告", "Bell", "sys/NoticeManage", MenuTypeEnum.MENU)))
                .getSimpleMenuTree();

        var json = OBJECT_MAPPER.writeValueAsString(nav);

        assertTrue(json.contains("\"code\":\"SYS\""), "根节点 JSON 应包含 code: " + json);
        assertTrue(json.contains("\"code\":\"SYS_NOTICE\""), "子节点 JSON 应包含 code: " + json);
        assertNotNull(nav.get(0).getChildren());
    }
}
