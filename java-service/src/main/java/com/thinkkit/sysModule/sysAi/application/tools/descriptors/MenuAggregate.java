package com.thinkkit.sysModule.sysAi.application.tools.descriptors;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.sysModule.sysAi.application.tools.AggregateQueryBase;
import com.thinkkit.sysModule.sysAi.application.tools.ValueFilter;
import com.thinkkit.sysModule.sysMenu.domain.Menu;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 菜单聚合
 */
public class MenuAggregate extends AggregateQueryBase<Menu> {

    public MenuAggregate(MPJBaseMapper<Menu> mapper) {
        super(mapper);
    }

    @Override
    public String name() {
        return "menu";
    }

    @Override
    public String description() {
        return "查询菜单与权限码。字段：code/name/parentCode/menuType/sort/path/status/icon/permission/createTime。"
               + "过滤：code、name、path、permission、parentCode（文本），sort（整数），menuType（枚举）、status（布尔）。";
    }

    @Override
    protected Map<String, Function<Menu, Object>> projectors() {
        var map = new LinkedHashMap<String, Function<Menu, Object>>();
        map.put("code", Menu::getCode);
        map.put("name", Menu::getName);
        map.put("parentCode", Menu::getParentCode);
        map.put("menuType", x -> x.getMenuType() == null ? null : x.getMenuType().name());
        map.put("sort", Menu::getSort);
        map.put("path", Menu::getPath);
        map.put("status", Menu::getStatus);
        map.put("icon", Menu::getIcon);
        map.put("permission", Menu::getPermission);
        map.put("createTime", Menu::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, SFunction<Menu, ?>> textFilters() {
        var map = new LinkedHashMap<String, SFunction<Menu, ?>>();
        map.put("code", Menu::getCode);
        map.put("name", Menu::getName);
        map.put("path", Menu::getPath);
        map.put("permission", Menu::getPermission);
        map.put("parentCode", Menu::getParentCode);
        return map;
    }

    @Override
    protected Map<String, SFunction<Menu, ?>> dateFilters() {
        var map = new LinkedHashMap<String, SFunction<Menu, ?>>();
        map.put("createTime", Menu::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, SFunction<Menu, ?>> numberFilters() {
        var map = new LinkedHashMap<String, SFunction<Menu, ?>>();
        map.put("sort", Menu::getSort);
        return map;
    }

    @Override
    protected Map<String, ValueFilter<Menu>> fieldFilters() {
        var map = new LinkedHashMap<String, ValueFilter<Menu>>();
        map.put("menuType", ValueFilter.ofEnum(Menu.MenuTypeEnum.class, Menu::getMenuType));
        map.put("status", ValueFilter.ofBool(Menu::getStatus));
        return map;
    }

    @Override
    protected List<String> defaultFields() {
        return List.of("code", "name", "menuType", "path", "permission");
    }

    @Override
    protected Class<? extends BaseEntity> entityType() {
        return Menu.class;
    }
}
