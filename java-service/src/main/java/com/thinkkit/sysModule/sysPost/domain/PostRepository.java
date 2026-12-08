package com.thinkkit.sysModule.sysPost.domain;

import com.thinkkit.common.repository.BaseRepository;

import java.util.List;

/**
 * 岗位仓储（领域接口）
 */
public interface PostRepository extends BaseRepository<Post> {

    List<Post> findByDepartmentCode(String deptCode);

    List<Post> findAllEnabled();

    List<Post> findByCategory(String category);

    List<Post> findByLevel(Integer level);

    boolean existsByNameAndDepartmentCode(String name, String deptCode, Long excludeId);

    boolean existsByCode(String code, Long excludeId);

    Integer maxSortByDepartmentCode(String deptCode);

    List<Post> findByUserCode(String userCode);

    List<Post> findByDepartmentCodes(List<String> deptCodes);

    List<String> allCategories();

    List<Post> findByConditions(String deptCode, String category, Integer level, Integer status);

    int batchUpdateStatus(List<Long> ids, Post.Status status);
}
