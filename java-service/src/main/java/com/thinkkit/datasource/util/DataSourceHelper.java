package com.thinkkit.datasource.util;

import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;

import java.util.function.Supplier;

/**
 * 数据源切换工具类
 *
 * <p>提供编程式数据源切换能力，支持自动清理上下文。</p>
 *
 * <p>使用示例：</p>
 * <pre>
 * // 无返回值
 * DataSourceHelper.execute("slave_1", () -> {
 *     userMapper.selectList(null);
 * });
 *
 * // 有返回值
 * List&lt;User&gt; users = DataSourceHelper.execute("slave_1", () -> {
 *     return userMapper.selectList(null);
 * });
 *
 * // 嵌套切换（自动恢复外层数据源）
 * DataSourceHelper.execute("slave_1", () -> {
 *     // 使用 slave_1
 *     DataSourceHelper.execute("slave_2", () -> {
 *         // 使用 slave_2
 *     });
 *     // 恢复 slave_1
 * });
 * </pre>
 **/
public class DataSourceHelper {

    private DataSourceHelper() {
        // 工具类不允许实例化
    }

    /**
     * 在指定数据源下执行操作
     *
     * @param ds    数据源名称
     * @param action 要执行的操作
     */
    public static void execute(String ds, Runnable action) {
        var previousDs = push(ds);
        try {
            action.run();
        } finally {
            restore(previousDs);
        }
    }

    /**
     * 在指定数据源下执行操作并返回结果
     *
     * @param ds    数据源名称
     * @param action 要执行的操作
     * @param <T>    返回类型
     * @return 操作执行结果
     */
    public static <T> T execute(String ds, Supplier<T> action) {
        var previousDs = push(ds);
        try {
            return action.get();
        } finally {
            restore(previousDs);
        }
    }

    /**
     * 切换到指定数据源
     *
     * <p>返回之前的数据源名称，用于后续恢复。</p>
     *
     * @param ds 数据源名称
     * @return 之前的数据源名称，可能为 null
     */
    public static String push(String ds) {
        var previousDs = DynamicDataSourceContextHolder.peek();
        DynamicDataSourceContextHolder.push(ds);
        return previousDs;
    }

    /**
     * 恢复到之前的数据源
     *
     * @param previousDs 之前的数据源名称
     */
    public static void restore(String previousDs) {
        DynamicDataSourceContextHolder.poll();
        if (previousDs != null) {
            DynamicDataSourceContextHolder.push(previousDs);
        }
    }

    /**
     * 获取当前数据源名称
     *
     * @return 当前数据源名称，未设置时返回 null
     */
    public static String getCurrentDs() {
        return DynamicDataSourceContextHolder.peek();
    }

    /**
     * 清除当前数据源上下文
     */
    public static void clear() {
        DynamicDataSourceContextHolder.clear();
    }

    /**
     * 判断是否设置了数据源
     *
     * @return true 表示已设置数据源
     */
    public static boolean hasDataSource() {
        return DynamicDataSourceContextHolder.peek() != null;
    }
}
