package com.thinkkit.sysModule.sysUser.infrastructure.persistence;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.page.Paged;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysUser.domain.UserQuery;
import com.thinkkit.sysModule.sysUser.domain.UserRepository;
import com.thinkkit.sysModule.sysUser.infrastructure.mapper.UserMapper;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户仓储实现（MyBatis-Plus）
 */
@Repository
public class UserRepositoryImpl extends BaseRepositoryImpl<User, UserMapper> implements UserRepository {

    public UserRepositoryImpl(UserMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public User findByPhone(String phone) {
        return mapper.selectByPhone(phone);
    }

    @Override
    public User findByUsername(String loginName) {
        return mapper.selectByUsername(loginName);
    }

    @Override
    public boolean existsByCode(String code) {
        return mapper.selectCount(new MPJLambdaWrapper<User>()
                .eq(User::getCode, code)
                .eq(User::getStatus, User.Status.ENABLED)
                .eq(User::getDeleted, false)) > 0;
    }

    @Override
    public boolean existsByEmail(String email) {
        return mapper.selectCount(new MPJLambdaWrapper<User>()
                .eq(User::getEmail, email)
                .eq(User::getStatus, User.Status.ENABLED)
                .eq(User::getDeleted, false)) > 0;
    }

    @Override
    public boolean existsByPhone(String phone) {
        return mapper.selectCount(new MPJLambdaWrapper<User>()
                .eq(User::getPhone, phone)
                .eq(User::getStatus, User.Status.ENABLED)
                .eq(User::getDeleted, false)) > 0;
    }

    @Override
    public List<User> findByCodes(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return mapper.selectList(new MPJLambdaWrapper<User>()
                .in(User::getCode, codes)
                .eq(User::getDeleted, false));
    }

    @Override
    public List<User> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return mapper.selectBatchIds(ids);
    }

    @Override
    public int updateLastLoginInfo(Long userId, LocalDateTime loginTime, String loginIp) {
        return mapper.updateLastLoginInfo(userId, loginTime, loginIp);
    }

    @Override
    public List<User> findEnabledOptions() {
        return mapper.selectList(new MPJLambdaWrapper<User>()
                .select(User::getCode, User::getUsername)
                .eq(User::getDeleted, false)
                .eq(User::getStatus, User.Status.ENABLED)
                .orderByAsc(User::getUsername));
    }

    @Override
    public Paged<User> page(UserQuery query, int pageNo, int size) {
        var wrapper = new MPJLambdaWrapper<User>();

        if (StringUtils.isNotBlank(query.keyword())) {
            wrapper.and(w -> w.like(User::getUsername, query.keyword())
                    .or()
                    .like(User::getNickname, query.keyword())
                    .or()
                    .like(User::getCode, query.keyword())
                    .or()
                    .like(User::getPhone, query.keyword()));
        }

        if (query.userCodes() != null) {
            if (query.userCodes().isEmpty()) {
                wrapper.eq(User::getId, -1L);
            } else {
                wrapper.in(User::getCode, query.userCodes());
            }
        }

        if (query.status() != null) {
            wrapper.eq(User::getStatus, query.status());
        }

        wrapper.orderByDesc(User::getCreateTime);

        var result = mapper.selectPage(new Page<>(pageNo, size), wrapper);
        return Paged.of(result.getRecords(), result.getTotal());
    }
}
