package com.thinkkit.common.enums;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.*;

/**
 * 是否枚举
 */
public enum YesNoEnum implements IEnum<String> {
    YES("YES", "是"),
    NO("NO", "否");

    @EnumValue
    private final String value;
    private final String desc;

    YesNoEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    @Override
    @JsonValue
    public String getValue() {
        return value;
    }

    public String getDesc() {
        return desc;
    }

    /**
     * 根据 value 获取枚举
     */
    public static YesNoEnum getByValue(String value) {
        for (var yesNo : values()) {
            if (yesNo.value.equals(value)) {
                return yesNo;
            }
        }
        return null;
    }
}
