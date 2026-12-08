package com.thinkkit.common;

/**
 * 实体副本接口（对齐 .NET 端 <c>ICopyable&lt;T&gt;</c> 规范）
 *
 * <p>版本化（SCD2）"关旧开新"必须改副本，不能把 {@code old} 同时当作新版本：</p>
 *
 * <pre>
 * var old = repository.selectById(id);
 * var next = old.copy();
 * dto.applyTo(next);
 * scd2.update(old, next);
 * </pre>
 *
 * <p>每个实体自带内嵌 Mapper（MapStruct，编译期生成、运行期零反射），
 * 与 .NET 端 <c>[Mapper(UseDeepCloning = true)] private static partial class CopyMapper</c> 一一对应。</p>
 *
 * @param <T> 实体自身类型
 */
public interface Copyable<T> {

    /**
     * 生成同型副本（新实例，字段逐个复制）
     */
    T copy();
}
