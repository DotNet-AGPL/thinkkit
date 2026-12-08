package com.thinkkit.sysModule.sysPost.infrastructure.persistence;

import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysPost.domain.Post;
import com.thinkkit.sysModule.sysPost.domain.PostRepository;
import com.thinkkit.sysModule.sysPost.infrastructure.mapper.PostMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 岗位仓储实现（MyBatis-Plus）
 */
@Repository
public class PostRepositoryImpl extends BaseRepositoryImpl<Post, PostMapper> implements PostRepository {

    public PostRepositoryImpl(PostMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public List<Post> findByDepartmentCode(String deptCode) {
        return mapper.selectByDepartmentCode(deptCode);
    }

    @Override
    public List<Post> findAllEnabled() {
        return mapper.selectAllEnabledPosts();
    }

    @Override
    public List<Post> findByCategory(String category) {
        return mapper.selectByCategory(category);
    }

    @Override
    public List<Post> findByLevel(Integer level) {
        return mapper.selectByLevel(level);
    }

    @Override
    public boolean existsByNameAndDepartmentCode(String name, String deptCode, Long excludeId) {
        return mapper.existsByNameAndDepartmentCode(name, deptCode, excludeId);
    }

    @Override
    public boolean existsByCode(String code, Long excludeId) {
        return mapper.existsByCode(code, excludeId);
    }

    @Override
    public Integer maxSortByDepartmentCode(String deptCode) {
        return mapper.selectMaxSortByDepartmentCode(deptCode);
    }

    @Override
    public List<Post> findByUserCode(String userCode) {
        return mapper.selectByUserCode(userCode);
    }

    @Override
    public List<Post> findByDepartmentCodes(List<String> deptCodes) {
        return mapper.selectByDepartmentCodes(deptCodes);
    }

    @Override
    public List<String> allCategories() {
        return mapper.selectAllCategories();
    }

    @Override
    public List<Post> findByConditions(String deptCode, String category, Integer level, Integer status) {
        return mapper.selectByConditions(deptCode, category, level, status);
    }

    @Override
    public int batchUpdateStatus(List<Long> ids, Post.Status status) {
        return mapper.batchUpdateStatus(ids, status);
    }
}
