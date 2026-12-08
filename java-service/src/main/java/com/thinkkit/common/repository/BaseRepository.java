package com.thinkkit.common.repository;

import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;

import java.util.List;

/**
 * 聚合仓储基础契约（领域层）。
 * <p>只定义所有聚合都需要的持久化能力；聚合特有查询写在各自的 Repository 接口里。</p>
 *
 * @param <T> 聚合实体
 */
public interface BaseRepository<T extends BaseEntity & Copyable<T>> {

    /**
     * 按主键查询当前版本（未删除）
     */
    T findById(Long id);

    /**
     * 按业务编码查询当前版本（未删除）
     */
    T findByCode(String code);

    /**
     * 查询全部当前版本（未删除）
     */
    List<T> findAll();

    /**
     * 新增（写入首版）
     */
    void insert(T entity);

    /**
     * 更新（SCD2：关旧版本、开新版本）
     *
     * <p>约定（与 .NET 一致）：<c>var next = old.copy(); 改 next; update(old, next);</c></p>
     *
     * @param old 已加载的当前版本行
     * @param next {@code old.copy()} 生成并修改后的副本
     */
    void update(T old, T next);

    /**
     * 逻辑删除
     */
    void delete(T entity);

    /**
     * 按主键逻辑删除
     */
    void deleteById(Long id);
}
