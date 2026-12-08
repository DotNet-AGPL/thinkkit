package com.thinkkit.sysModule.sysAi.application.tools.descriptors;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.sysModule.sysAi.application.tools.AggregateQueryBase;
import com.thinkkit.sysModule.sysAi.application.tools.ValueFilter;
import com.thinkkit.sysModule.sysRole.domain.Role;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 角色聚合
 */
public class RoleAggregate extends AggregateQueryBase<Role> {

    public RoleAggregate(MPJBaseMapper<Role> mapper) {
        super(mapper);
    }

    @Override
    public String name() {
        return "role";
    }

    @Override
    public String description() {
        return "查询角色。字段：code/name/description/status/sort/homeMenuCode/createTime。"
               + "过滤：code、name（文本），sort（整数），status（布尔）。";
    }

    @Override
    protected Map<String, Function<Role, Object>> projectors() {
        var map = new LinkedHashMap<String, Function<Role, Object>>();
        map.put("code", Role::getCode);
        map.put("name", Role::getName);
        map.put("description", Role::getDescription);
        map.put("status", Role::getStatus);
        map.put("sort", Role::getSort);
        map.put("homeMenuCode", Role::getHomeMenuCode);
        map.put("createTime", Role::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, SFunction<Role, ?>> textFilters() {
        var map = new LinkedHashMap<String, SFunction<Role, ?>>();
        map.put("code", Role::getCode);
        map.put("name", Role::getName);
        return map;
    }

    @Override
    protected Map<String, SFunction<Role, ?>> dateFilters() {
        var map = new LinkedHashMap<String, SFunction<Role, ?>>();
        map.put("createTime", Role::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, SFunction<Role, ?>> numberFilters() {
        var map = new LinkedHashMap<String, SFunction<Role, ?>>();
        map.put("sort", Role::getSort);
        return map;
    }

    @Override
    protected Map<String, ValueFilter<Role>> fieldFilters() {
        var map = new LinkedHashMap<String, ValueFilter<Role>>();
        map.put("status", ValueFilter.ofBool(Role::getStatus));
        return map;
    }

    @Override
    protected List<String> defaultFields() {
        return List.of("code", "name", "status", "sort");
    }

    @Override
    protected Class<? extends BaseEntity> entityType() {
        return Role.class;
    }
}
