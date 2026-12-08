package com.thinkkit.sysModule.sysAi.application.tools;

import com.baomidou.mybatisplus.core.toolkit.support.SFunction;

import java.util.Arrays;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 强类型字段过滤器（枚举 / 布尔）
 */
public record ValueFilter<T>(SFunction<T, ?> column, Function<String, Object> parser) {

    /** 枚举按名称解析（大小写不敏感） */
    public static <T, E extends Enum<E>> ValueFilter<T> ofEnum(Class<E> type, SFunction<T, ?> column) {
        var constants = type.getEnumConstants();
        var names = Arrays.stream(constants).map(Enum::name).collect(Collectors.joining("、"));
        return new ValueFilter<>(column, raw -> {
            for (var constant : constants) {
                if (constant.name().equalsIgnoreCase(raw)) {
                    return constant;
                }
            }
            throw new QueryValidationException("INVALID_ENUM_VALUE", "字段值不合法：" + raw, "可用：" + names);
        });
    }

    /** 布尔：true / false / 1 / 0 */
    public static <T> ValueFilter<T> ofBool(SFunction<T, ?> column) {
        return new ValueFilter<>(column, raw -> {
            if ("true".equalsIgnoreCase(raw) || "1".equals(raw)) {
                return Boolean.TRUE;
            }
            if ("false".equalsIgnoreCase(raw) || "0".equals(raw)) {
                return Boolean.FALSE;
            }
            throw new QueryValidationException("INVALID_BOOL_VALUE", "字段值不合法：" + raw, "可用：true / false / 1 / 0");
        });
    }
}
