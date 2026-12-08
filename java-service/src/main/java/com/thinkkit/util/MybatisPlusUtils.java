package com.thinkkit.util;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import org.apache.commons.collections4.keyvalue.*;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.*;

import java.lang.reflect.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.stream.Collectors;

public class MybatisPlusUtils {
    private static final ConcurrentHashMap<String, Map<String, String>> cache = new ConcurrentHashMap<>(1024);

    public static <T> String getTableField(Class<T> typeClass, Function<T, ?> entityFieldGetter) {
        var tableFields = getTableFields(typeClass);

        var name = de.mobiuscode.nameof.Name.of(typeClass, entityFieldGetter);

        return tableFields.getOrDefault(name.toLowerCase(), "");
    }

    public static <T> List<String> getTableFields(Class<T> typeClass, List<Field> properies) {
        var tableFields = getTableFields(typeClass);

        if (properies == null) {
            return new ArrayList<>();
        }

        return properies.stream()
                .map(m -> tableFields.getOrDefault(m.getName().toLowerCase(), ""))
                .filter(m -> !m.isEmpty())
                .collect(Collectors.toList());
    }

    public static Map<String, String> getTableFields(Class<?> modelClass) {
        var fullName = modelClass.getName();

        if (!cache.containsKey(fullName)) {
            var tableFields = getAllFields(modelClass).stream()
                    .map(m -> {
                        var value = StringUtils.EMPTY;

                        var tableField = m.getAnnotation(TableField.class);

                        if (tableField != null) {
                            value = tableField.value();
                        } else {
                            var tableId = m.getAnnotation(TableId.class);

                            if (tableId != null) {
                                value = tableId.value();
                            }
                        }

                        //return new DefaultKeyValue<>(m.getName(), m.getAnnotation(TableField.class));
                        return new DefaultKeyValue<>(m.getName(), value);
                    })
                    .filter(m -> StringUtils.isNotBlank(m.getValue()))
                    .collect(Collectors.toMap(k -> k.getKey().toLowerCase(), v -> v.getValue()));

            cache.put(fullName, tableFields);
        }

        return cache.get(fullName);
    }

    public static List<Field> getAllFields(Class<?> clazz) {
        var fieldList = new ArrayList<Field>();

        // 循环遍历所有父类，直到 Object
        while (clazz != null && clazz != Object.class) {
            var declaredFields = clazz.getDeclaredFields();

            for (var field : declaredFields) {
                // ✅ 过滤：排除 static 字段
                if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                fieldList.add(field);
            }

            // 向上找父类
            clazz = clazz.getSuperclass();
        }

        return fieldList;
    }
}
