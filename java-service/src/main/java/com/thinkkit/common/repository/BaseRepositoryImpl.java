package com.thinkkit.common.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import com.thinkkit.common.scd2.Scd2Template;

import java.util.List;

/**
 * 仓储实现基类（基础设施层）。
 * <p>收敛所有聚合通用的 CRUD / SCD2 写路径；子类只实现聚合特有查询。</p>
 *
 * @param <T> 聚合实体
 * @param <M> 对应 Mapper
 */
public abstract class BaseRepositoryImpl<T extends BaseEntity & Copyable<T>, M extends BaseMapper<T>>
        implements BaseRepository<T> {

    protected final M mapper;

    protected final Scd2Template scd2;

    protected BaseRepositoryImpl(M mapper, Scd2Template scd2) {
        this.mapper = mapper;
        this.scd2 = scd2;
    }

    @Override
    public T findById(Long id) {
        if (id == null) {
            return null;
        }
        var entity = mapper.selectById(id);
        if (entity != null && !Boolean.TRUE.equals(((BaseEntity) entity).getDeleted())) {
            return entity;
        }
        // 对齐 .NET RepositoryBase.GetByIdAsync：命中历史版本（旧 id）时按 uid 回到当前有效版本。
        // 注意：查询里显式出现 valid_to 时 SCD2 拦截器不注入 valid_to IS NULL，才能读到历史行。
        var historical = mapper.selectOne(new QueryWrapper<T>()
                .eq("id", id)
                .isNotNull("valid_to")
                .last("LIMIT 1"));
        if (historical == null || historical.getUid() == null) {
            return null;
        }
        return mapper.selectOne(new QueryWrapper<T>()
                .eq("uid", historical.getUid())
                .eq("deleted", false)
                .last("LIMIT 1"));
    }

    @Override
    public T findByCode(String code) {
        var wrapper = new QueryWrapper<T>()
                .eq("code", code)
                .eq("deleted", false)
                .last("LIMIT 1");
        return mapper.selectOne(wrapper);
    }

    @Override
    public List<T> findAll() {
        return mapper.selectList(new QueryWrapper<T>().eq("deleted", false));
    }

    @Override
    public void insert(T entity) {
        // 与 .NET RepositoryBase.AddVersioned 对齐：Code 为空时按实体规则生成
        // （uid / validFrom / 审计字段由 MyBatisMetaObjectHandler 填充）
        if (!org.springframework.util.StringUtils.hasText(entity.getCode())) {
            entity.setCode(entity.generateCode());
        }
        mapper.insert(entity);
    }

    @Override
    public void update(T old, T next) {
        // SCD2：旧版本写 valid_to，插入同 uid 的新版本
        scd2.update(old, next);
    }

    @Override
    public void delete(T entity) {
        deleteById(entity.getId());
    }

    @Override
    public void deleteById(Long id) {
        if (id == null) {
            return;
        }
        // 对齐 .NET SoftDelete()：逻辑删除当前行并刷新 update_time（不关旧、不产生新版本行）
        mapper.update(null, Wrappers.<T>update()
                .eq("id", id)
                .set("deleted", true)
                .set("update_time", java.time.LocalDateTime.now()));
    }
}
