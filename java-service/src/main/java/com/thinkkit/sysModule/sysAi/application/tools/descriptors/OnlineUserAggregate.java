package com.thinkkit.sysModule.sysAi.application.tools.descriptors;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.github.yulichang.base.MPJBaseMapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.sysModule.sysAi.application.tools.AggregateQueryBase;
import com.thinkkit.sysModule.sysAi.application.tools.ValueFilter;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 在线用户聚合（登录历史中仍有效的会话）
 */
public class OnlineUserAggregate extends AggregateQueryBase<UserLoginHistory> {

    public OnlineUserAggregate(MPJBaseMapper<UserLoginHistory> mapper) {
        super(mapper);
    }

    @Override
    public String name() {
        return "online_user";
    }

    @Override
    public String description() {
        return "查询当前在线用户（未登出且登录成功）。字段与 login_history 相同。过滤：userCode/username/loginIp（文本），loginTime（From/To 后缀），deviceType（枚举）。"
               + "注意：按登录会话计数，同一用户可能有多条；统计人数请用 distinct=true 且 fields=[\"userCode\"]，或 groupBy=userCode。";
    }

    @Override
    protected String note() {
        return "本聚合是「登录会话」而非人数：同一用户可能有多条未登出会话；统计人数请 distinct=true + fields=[\"userCode\"] 或 groupBy=userCode。";
    }

    @Override
    protected void applySource(MPJLambdaWrapper<UserLoginHistory> wrapper) {
        wrapper.isNull(UserLoginHistory::getLogoutTime)
                .eq(UserLoginHistory::getLoginStatus, UserLoginHistory.LoginStatus.SUCCESS);
    }

    @Override
    protected Map<String, Function<UserLoginHistory, Object>> projectors() {
        var map = new LinkedHashMap<String, Function<UserLoginHistory, Object>>();
        map.put("userCode", UserLoginHistory::getUserCode);
        map.put("username", UserLoginHistory::getUsername);
        map.put("loginIp", UserLoginHistory::getLoginIp);
        map.put("loginLocation", UserLoginHistory::getLoginLocation);
        map.put("deviceType", x -> x.getDeviceType() == null ? null : x.getDeviceType().name());
        map.put("loginTime", UserLoginHistory::getLoginTime);
        map.put("lastAccessTime", UserLoginHistory::getLastAccessTime);
        return map;
    }

    @Override
    protected Map<String, SFunction<UserLoginHistory, ?>> textFilters() {
        var map = new LinkedHashMap<String, SFunction<UserLoginHistory, ?>>();
        map.put("userCode", UserLoginHistory::getUserCode);
        map.put("username", UserLoginHistory::getUsername);
        map.put("loginIp", UserLoginHistory::getLoginIp);
        return map;
    }

    @Override
    protected Map<String, SFunction<UserLoginHistory, ?>> dateFilters() {
        var map = new LinkedHashMap<String, SFunction<UserLoginHistory, ?>>();
        map.put("loginTime", UserLoginHistory::getLoginTime);
        return map;
    }

    @Override
    protected Map<String, ValueFilter<UserLoginHistory>> fieldFilters() {
        var map = new LinkedHashMap<String, ValueFilter<UserLoginHistory>>();
        map.put("deviceType", ValueFilter.ofEnum(UserLoginHistory.DeviceType.class, UserLoginHistory::getDeviceType));
        return map;
    }

    @Override
    protected List<String> defaultFields() {
        return List.of("userCode", "username", "loginIp", "loginTime");
    }

    @Override
    protected Class<? extends BaseEntity> entityType() {
        return UserLoginHistory.class;
    }
}
