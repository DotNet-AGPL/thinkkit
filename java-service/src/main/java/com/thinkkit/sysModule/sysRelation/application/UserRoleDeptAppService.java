package com.thinkkit.sysModule.sysRelation.application;

import com.thinkkit.sysModule.sysRelation.domain.RoleMemberRepository;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartmentRepository;
import com.thinkkit.sysModule.sysUser.domain.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 用户角色/部门查询应用服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserRoleDeptAppService {

    private final RoleMemberRepository roleMemberRepository;
    private final UserDepartmentRepository userDeptRepository;
    private final UserRepository userRepository;

    /**
     * 查询用户的角色编码列表
     *
     * @param userId 用户ID
     * @return 角色编码列表
     */
    public List<String> selectRoleCodesByUserId(Long userId) {
        if (userId == null || userId <= 0) {
            return Collections.emptyList();
        }

        var user = userRepository.findById(userId);
        if (user == null) {
            return Collections.emptyList();
        }

        var userDeptList = userDeptRepository.findAllByUserCode(user.getCode());
        var userDeptCodes = userDeptList.stream().map(m -> m.getDeptCode()).collect(Collectors.toList());
        var userPostCodes = userDeptList.stream().map(m -> m.getPostCode()).collect(Collectors.toList());

        var deptRoleCodes = roleMemberRepository.findRoleCodesByDeptCodes(userDeptCodes);
        var postRoleCodes = roleMemberRepository.findRoleCodesByPostCodes(userPostCodes);
        var userRoleCodes = roleMemberRepository.findRoleCodesByUserCode(user.getCode());

        return Stream.of(deptRoleCodes, postRoleCodes, userRoleCodes)
                .flatMap(Collection::stream)
                .distinct()
                .collect(Collectors.toList());
    }
}
