package com.thinkkit.sysModule.sysPost.application;

import com.thinkkit.sysModule.sysDept.domain.Department;
import com.thinkkit.sysModule.sysPost.domain.Post;
import com.thinkkit.sysModule.sysPost.domain.Post.Level;
import com.thinkkit.sysModule.sysDept.domain.DepartmentRepository;
import com.thinkkit.sysModule.sysPost.domain.PostRepository;
import com.thinkkit.sysModule.sysDept.vo.DepartmentManageVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 岗位服务类
 * 仅保留查询方法，CRUD操作由DepartmentService通过PostMapper直接处理
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PostAppService {

    private final PostRepository postRepository;
    private final DepartmentRepository departmentRepository;

    /** 岗位等级名称映射 */
    private static final Map<Level, String> POST_LEVEL_NAMES = Map.of(
            Level.JUNIOR, "初级",
            Level.MIDDLE, "中级",
            Level.SENIOR, "高级",
            Level.EXPERT, "资深",
            Level.MASTER, "专家"
    );

    /**
     * 根据部门编码查询岗位列表
     */
    public List<DepartmentManageVo.PostVo> getPostsByDepartmentCode(String deptCode) {
        if (deptCode == null || deptCode.isEmpty()) {
            return Collections.emptyList();
        }
        var posts = postRepository.findByDepartmentCode(deptCode);
        return convertToVOList(posts);
    }

    /**
     * 获取岗位等级名称
     */
    public String getLevelName(Level level) {
        if (level == null) {
            return "未知";
        }
        return POST_LEVEL_NAMES.getOrDefault(level, "未知");
    }

    /**
     * 将Post实体列表转换为DepartmentManageVo.PostVo列表
     */
    private List<DepartmentManageVo.PostVo> convertToVOList(List<Post> posts) {
        if (CollectionUtils.isEmpty(posts)) {
            return Collections.emptyList();
        }

        var deptCodes = posts.stream()
                .map(Post::getDeptCode)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        var departmentMap = deptCodes.isEmpty() ? Collections.<String, Department>emptyMap()
                : departmentRepository.findByCodes(deptCodes).stream()
                    .collect(Collectors.toMap(Department::getCode, d -> d));

        return posts.stream()
                .map(post -> {
                    var dept = departmentMap.get(post.getDeptCode());
                    return convertToVO(post, dept);
                })
                .collect(Collectors.toList());
    }

    /**
     * 将Post实体转换为DepartmentManageVo.PostVo
     */
    private DepartmentManageVo.PostVo convertToVO(Post post, Department department) {
        var vo = DepartmentManageVo.PostVo.from(post);
        if (department != null) {
            vo.setDepartmentName(department.getName());
            vo.setDepartmentCode(department.getCode());
        }
        vo.setLevelName(getLevelName(post.getLevel()));
        return vo;
    }
}
