package com.thinkkit.sysModule.sysData.application;

import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysRelation.application.RoleAppService;
import com.thinkkit.sysModule.sysUser.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 数据管理授权：管理员直接放行，其余按菜单权限码判断。
 * <p>项目里 principal 的 authorities 为空，不能使用 @PreAuthorize。</p>
 */
@Component
@RequiredArgsConstructor
public class DataPermissionGuard {

    /** 数据管理（浏览 / 查询） */
    public static final String DATA = "sys:data";

    /** 数据管理 - 执行写操作（危险） */
    public static final String DATA_WRITE = "sys:data:write";

    private final RoleAppService roleAppService;

    public void require(User user, String permission) {
        if (user == null) {
            throw new BusinessException(401, "未授权访问，请先登录");
        }

        if (user.isAdmin()) {
            return;
        }

        if (!roleAppService.hasPermissionByCode(user.getCode(), permission)) {
            throw new BusinessException(403, "无权限访问");
        }
    }
}
