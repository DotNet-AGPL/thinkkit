package com.thinkkit.common.page;

import java.util.List;

/**
 * 分页结果（框架无关）。
 * <p>Domain / Repository 层只暴露本类型，不依赖 MyBatis-Plus 的 {@code Page}；
 * 由 Application 层转换成分页 VO 或框架分页对象。</p>
 *
 * @param records 当前页记录
 * @param total   总记录数
 */
public record Paged<T>(List<T> records, long total) {

    /**
     * 构造分页结果
     */
    public static <T> Paged<T> of(List<T> records, long total) {
        return new Paged<>(records == null ? List.of() : records, total);
    }

    /**
     * 空结果
     */
    public static <T> Paged<T> empty() {
        return new Paged<>(List.of(), 0L);
    }
}
