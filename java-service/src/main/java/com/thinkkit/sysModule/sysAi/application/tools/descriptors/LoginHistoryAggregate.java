package com.thinkkit.sysModule.sysAi.application.tools.descriptors;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.sysModule.sysAi.application.tools.AggregateQueryBase;
import com.thinkkit.sysModule.sysAi.application.tools.ValueFilter;
import com.thinkkit.sysModule.sysOperation.domain.UserLoginHistory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * 登录历史聚合
 */
public class LoginHistoryAggregate extends AggregateQueryBase<UserLoginHistory> {

    public LoginHistoryAggregate(MPJBaseMapper<UserLoginHistory> mapper) {
        super(mapper);
    }

    @Override
    public String name() {
        return "login_history";
    }

    @Override
    public String description() {
        return "查询登录历史。字段：userCode/username/loginIp/loginLocation/browser/operatingSystem/deviceType/loginStatus/loginTime/logoutTime/createTime。"
               + "过滤：userCode、username、loginIp、browser、operatingSystem（文本），loginTime/logoutTime/createTime（From/To 后缀），deviceType/loginStatus（枚举）。";
    }

    @Override
    protected Map<String, Function<UserLoginHistory, Object>> projectors() {
        var map = new LinkedHashMap<String, Function<UserLoginHistory, Object>>();
        map.put("userCode", UserLoginHistory::getUserCode);
        map.put("username", UserLoginHistory::getUsername);
        map.put("loginIp", UserLoginHistory::getLoginIp);
        map.put("loginLocation", UserLoginHistory::getLoginLocation);
        map.put("browser", UserLoginHistory::getBrowser);
        map.put("operatingSystem", UserLoginHistory::getOperatingSystem);
        map.put("deviceType", x -> x.getDeviceType() == null ? null : x.getDeviceType().name());
        map.put("loginStatus", x -> x.getLoginStatus() == null ? null : x.getLoginStatus().name());
        map.put("loginTime", UserLoginHistory::getLoginTime);
        map.put("logoutTime", UserLoginHistory::getLogoutTime);
        map.put("createTime", UserLoginHistory::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, SFunction<UserLoginHistory, ?>> textFilters() {
        var map = new LinkedHashMap<String, SFunction<UserLoginHistory, ?>>();
        map.put("userCode", UserLoginHistory::getUserCode);
        map.put("username", UserLoginHistory::getUsername);
        map.put("loginIp", UserLoginHistory::getLoginIp);
        map.put("browser", UserLoginHistory::getBrowser);
        map.put("operatingSystem", UserLoginHistory::getOperatingSystem);
        return map;
    }

    @Override
    protected Map<String, SFunction<UserLoginHistory, ?>> dateFilters() {
        var map = new LinkedHashMap<String, SFunction<UserLoginHistory, ?>>();
        map.put("loginTime", UserLoginHistory::getLoginTime);
        map.put("logoutTime", UserLoginHistory::getLogoutTime);
        map.put("createTime", UserLoginHistory::getCreateTime);
        return map;
    }

    @Override
    protected Map<String, ValueFilter<UserLoginHistory>> fieldFilters() {
        var map = new LinkedHashMap<String, ValueFilter<UserLoginHistory>>();
        map.put("deviceType", ValueFilter.ofEnum(UserLoginHistory.DeviceType.class, UserLoginHistory::getDeviceType));
        map.put("loginStatus", ValueFilter.ofEnum(UserLoginHistory.LoginStatus.class, UserLoginHistory::getLoginStatus));
        return map;
    }

    @Override
    protected List<String> defaultFields() {
        return List.of("userCode", "username", "loginIp", "loginTime", "logoutTime");
    }

    @Override
    protected Class<? extends BaseEntity> entityType() {
        return UserLoginHistory.class;
    }
}
