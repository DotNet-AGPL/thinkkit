package com.thinkkit.common.scd2;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * SCD2（拉链表）版本化更新模板
 *
 * <p>对齐 .NET 端 <c>RepositoryBase&lt;T&gt;.Update(old, next)</c> 语义：</p>
 * <ul>
 *   <li>新增：插入一行新版本（uid 新建，valid_to = null）</li>
 *   <li>更新：把当前行 <c>valid_to</c> 置为当前时间（关旧），再插入一条同 uid 的新行（开新）</li>
 *   <li>删除：逻辑删除（deleted = true），不新增版本行；当前版本仍可通过历史回溯</li>
 * </ul>
 *
 * <p>业务层写法（与 .NET 完全一致）：改副本，不改当前行。</p>
 *
 * <pre>
 * var old = repository.findById(id);      // 当前版本
 * var next = old.copy();                  // 实体自带的 MapStruct 副本
 * next.setXxx(...);                       // 或 dto.applyTo(next)
 * scd2.update(old, next);                 // 关旧开新
 * </pre>
 *
 * <p>约束 <c>T extends BaseEntity &amp; Copyable&lt;T&gt;</c>，与 .NET
 * <c>where T : class, IBaseEntity, ICopyable&lt;T&gt;</c> 对应：实体漏实现 copy() 直接编译失败。</p>
 */
@Slf4j
@Component
public class Scd2Template {

    /** 实体类型 -> 对应 Mapper（启动时由 Spring 注入的全部 Mapper 反射解析） */
    private final Map<Class<?>, BaseMapper<?>> mapperByEntity = new HashMap<>();

    public Scd2Template(java.util.List<BaseMapper<?>> mappers) {
        for (var mapper : mappers) {
            var entityClass = resolveEntityClass(mapper);
            if (entityClass != null) {
                mapperByEntity.putIfAbsent(entityClass, mapper);
            }
        }
        log.info("SCD2 版本化模板初始化完成，已注册实体 {} 个", mapperByEntity.size());
    }

    /**
     * 版本化更新：关旧开新
     *
     * @param old 已加载的当前版本行（不会被当作新版本入库）
     * @param next 由 <c>old.copy()</c> 生成并修改后的副本
     * @return 是否更新成功（当前版本不存在时返回 false）
     */
    @Transactional(rollbackFor = Exception.class)
    @SuppressWarnings("unchecked")
    public <T extends BaseEntity & Copyable<T>> boolean update(T old, T next) {
        if (old.getId() == null) {
            throw new IllegalArgumentException("SCD2 更新必须提供当前版本 id");
        }
        if (old == next) {
            throw new IllegalArgumentException("SCD2 更新必须传入 old.copy() 生成的副本，不能把 old 同时当作新版本");
        }
        var mapper = (BaseMapper<T>) mapperByEntity.get(old.getClass());
        if (mapper == null) {
            throw new IllegalStateException("未找到实体对应的 Mapper: " + old.getClass().getName());
        }

        var current = mapper.selectById(old.getId());
        if (current == null) {
            return false;
        }

        var now = LocalDateTime.now();

        // 1) 关旧行（仅置 valid_to / update_time，其余列一律不动）
        mapper.update(null, new UpdateWrapper<T>()
                .eq("id", old.getId())
                .set("valid_to", now)
                .set("update_time", now));
        old.setValidTo(now);
        old.setUpdateTime(now);

        // 2) 开新行（新物理 id、同 uid、衔接旧行 valid_to）
        next.setId(null);
        next.setUid(current.getUid());
        next.setValidFrom(now);
        next.setValidTo(null);
        next.setUpdateTime(now);
        next.setDeleted(false);
        next.setCreateTime(current.getCreateTime());
        next.setCreateByCode(current.getCreateByCode());

        mapper.insert(next);
        return true;
    }

    /**
     * 解析 Mapper 对应的实体类型
     */
    private static Class<?> resolveEntityClass(Object mapper) {
        for (var itf : mapper.getClass().getInterfaces()) {
            if (!BaseMapper.class.isAssignableFrom(itf)) {
                continue;
            }
            var resolved = org.springframework.core.GenericTypeResolver.resolveTypeArgument(itf, BaseMapper.class);
            if (resolved != null) {
                return resolved;
            }
        }
        return null;
    }
}
