package com.thinkkit.sysModule.sysAi.application.tools.descriptors;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.sysModule.sysAi.application.tools.AggregateQueryBase;
import com.thinkkit.sysModule.sysAi.application.tools.ValueFilter;
import com.thinkkit.sysModule.sysUser.domain.User;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 用户聚合
 */
public class UserAggregate extends AggregateQueryBase<User> {

    public UserAggregate(MPJBaseMapper<User> mapper) {
        super(mapper);
    }

    @Override
    public String name() {
        return "user";
    }

    @Override
    public String description() {
        return "查询用户。字段：code/username/nickname/phone/email/status/isAdmin/lastLoginTime/createTime。"
               + "过滤：code、username、nickname、phone、email（文本），lastLoginTime/createTime（From/To 后缀），status/gender（枚举）、isAdmin（布尔）。";
    }

    @Override
    protected Map<String, Function<User, Object>> projectors() {
        var map = new LinkedHashMap<String, Function<User, Object>>();
        map.put("code", User::getCode);
        map.put("username", User::getUsername);
        map.put("nickname", User::getNickname);
        map.put("phone", User::getPhone);
        map.put("email", User::getEmail);
        map.put("status", x -> x.getStatus() == null ? null : x.getStatus().name());
        map.put("gender", x -> x.getGender() == null ? null : x.getGender().name());
        map.put("isAdmin", User::getIsAdmin);
        map.put("lastLoginTime", User::getLastLoginTime);
        map.put("createTime", User::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, SFunction<User, ?>> textFilters() {
        var map = new LinkedHashMap<String, SFunction<User, ?>>();
        map.put("code", User::getCode);
        map.put("username", User::getUsername);
        map.put("nickname", User::getNickname);
        map.put("phone", User::getPhone);
        map.put("email", User::getEmail);
        return map;
    }

    @Override
    protected Map<String, SFunction<User, ?>> dateFilters() {
        var map = new LinkedHashMap<String, SFunction<User, ?>>();
        map.put("lastLoginTime", User::getLastLoginTime);
        map.put("createTime", User::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, ValueFilter<User>> fieldFilters() {
        var map = new LinkedHashMap<String, ValueFilter<User>>();
        map.put("status", ValueFilter.ofEnum(User.Status.class, User::getStatus));
        map.put("gender", ValueFilter.ofEnum(User.Gender.class, User::getGender));
        map.put("isAdmin", ValueFilter.ofBool(User::getIsAdmin));
        return map;
    }

    @Override
    protected List<String> defaultFields() {
        return List.of("code", "username", "nickname", "phone", "status", "isAdmin");
    }

    @Override
    protected Class<? extends BaseEntity> entityType() {
        return User.class;
    }
}
