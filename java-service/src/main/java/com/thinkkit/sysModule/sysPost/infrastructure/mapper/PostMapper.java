package com.thinkkit.sysModule.sysPost.infrastructure.mapper;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.*;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysPost.domain.Post;
import com.thinkkit.sysModule.sysPost.domain.Post.Status;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartment;
import org.apache.commons.collections4.*;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 岗位Mapper接口
 * 提供岗位数据的CRUD操作及与部门的联动查询
 */
@Mapper
public interface PostMapper extends MPJBaseMapper<Post> {

    /**
     * 根据部门编码查询岗位列表
     *
     * @param deptCode 部门编码
     * @return 岗位列表
     */
    default List<Post> selectByDepartmentCode(String deptCode) {
        return selectList(new MPJLambdaWrapper<Post>()
                .eq(Post::getDeptCode, deptCode)
                .orderByAsc(Post::getSort));
    }

    /**
     * 查询所有启用的岗位（按排序号升序）
     *
     * @return 岗位列表
     */
    default List<Post> selectAllEnabledPosts() {
        return selectList(new MPJLambdaWrapper<Post>()
                .eq(Post::getStatus, Status.ENABLED)
                .orderByAsc(Post::getSort));
    }

/**
     * 根据编码查询岗位
     *
     * @param code 编码
     * @return 岗位信息
     */
    default Post selectByCode(String code) {
        return selectOne(new MPJLambdaWrapper<Post>()
                .eq(Post::getCode, code));
    }

    /**
     * 根据分类查询岗位列表
     *
     * @param category 分类
     * @return 岗位列表
     */
    default List<Post> selectByCategory(String category) {
        return selectList(new MPJLambdaWrapper<Post>()
                .eq(Post::getCategory, category)
                .orderByAsc(Post::getSort));
    }

    /**
     * 根据等级查询岗位列表
     *
     * @param level 等级
     * @return 岗位列表
     */
    default List<Post> selectByLevel(Integer level) {
        return selectList(new MPJLambdaWrapper<Post>()
                .eq(Post::getLevel, level)
                .orderByAsc(Post::getSort));
    }

    /**
     * 检查岗位名称是否已存在（同一部门下）
     *
     * @param name     名称
     * @param deptCode 部门编码
     * @param excludeId    排除的岗位ID（用于更新时）
     * @return 存在返回true
     */
    default boolean existsByNameAndDepartmentCode(String name,
                                                  String deptCode,
                                                  Long excludeId) {
        var wrapper = new MPJLambdaWrapper<Post>()
                .eq(Post::getName, name)
                .eq(Post::getDeptCode, deptCode);
        if (excludeId != null) {
            wrapper.ne(Post::getId, excludeId);
        }
        return selectCount(wrapper) > 0;
    }

    /**
     * 检查编码是否已存在
     *
     * @param code  编码
     * @param excludeId 排除的岗位ID（用于更新时）
     * @return 存在返回true
     */
    default boolean existsByCode(String code,
                                 Long excludeId) {
        var wrapper = new MPJLambdaWrapper<Post>()
                .eq(Post::getCode, code);
        if (excludeId != null) {
            wrapper.ne(Post::getId, excludeId);
        }
        return selectCount(wrapper) > 0;
    }

    /**
     * 查询部门下的最大排序号（用于新增时自动计算）
     *
     * @param deptCode 部门编码
     * @return 最大排序号
     */
    default Integer selectMaxSortByDepartmentCode(String deptCode) {
        var wrapper = new MPJLambdaWrapper<Post>()
                .selectAs(Post::getSort, "post_sort")
                .eq(Post::getDeptCode, deptCode)
                .orderByDesc(Post::getSort);

        return selectMapsPage(new Page<>(1, 1, false), wrapper).getRecords().stream()
                .map(m-> MapUtils.getInteger(m, "post_sort"))
                .findFirst().orElse(0);
    }

    /**
     * 根据用户ID查询岗位列表（通过 sys_user_department 关联）
     *
     * @param userCode 用户编码
     * @return 岗位列表
     */
    default List<Post> selectByUserCode(String userCode) {
        return selectList(new MPJLambdaWrapper<Post>()
                .selectAll(Post.class)
                .leftJoin(UserDepartment.class, UserDepartment::getPostCode, Post::getCode)
                .eq(UserDepartment::getUserCode, userCode)
                .isNotNull(UserDepartment::getPostCode)
                .eq(Post::getDeleted, false)
                .eq(UserDepartment::getDeleted, false));
    }

    /**
     * 根据部门编码列表查询岗位
     *
     * @param deptCodes 部门编码列表
     * @return 岗位列表
     */
    default List<Post> selectByDepartmentCodes(List<String> deptCodes) {
        return selectList(new MPJLambdaWrapper<Post>()
                .in(Post::getDeptCode, deptCodes)
                .orderByAsc(Post::getSort));
    }

    /**
     * 查询所有分类
     *
     * @return 分类列表
     */
    default List<String> selectAllCategories() {
        return selectObjs(new MPJLambdaWrapper<Post>()
                .select(Post::getCategory)
                .isNotNull(Post::getCategory))
                .stream().map(m->(String)m).distinct().collect(Collectors.toList());
    }

    /**
     * 根据条件查询岗位列表
     *
     * @param deptCode 部门编码
     * @param category 分类
     * @param level    等级
     * @param status       状态
     * @return 岗位列表
     */
    default List<Post> selectByConditions(String deptCode,
                                          String category,
                                          Integer level,
                                          Integer status) {
        var wrapper = new MPJLambdaWrapper<Post>()
                .eq(Post::getDeleted, false);

        if (deptCode != null && !deptCode.isEmpty()) {
            wrapper.eq(Post::getDeptCode, deptCode);
        }
        if (category != null && !category.isEmpty()) {
            wrapper.eq(Post::getCategory, category);
        }
        if (level != null) {
            wrapper.eq(Post::getLevel, level);
        }
        if (status != null) {
            wrapper.eq(Post::getStatus, status);
        }

        wrapper.orderByAsc(Post::getSort).orderByAsc(Post::getId);
        return selectList(wrapper);
    }

    /**
     * 批量更新岗位状态
     *
     * @param ids    岗位ID列表
     * @param status 状态
     * @return 影响行数
     */
    default int batchUpdateStatus(List<Long> ids, Status status) {
        if (CollectionUtils.isEmpty(ids)) {
            return 0;
        }
        return update(null, new LambdaUpdateWrapper<Post>()
                .in(Post::getId, ids)
                .set(Post::getStatus, status));
    }
}
