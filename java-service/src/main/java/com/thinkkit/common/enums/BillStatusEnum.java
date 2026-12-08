package com.thinkkit.common.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.baomidou.mybatisplus.annotation.IEnum;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 单据状态（审批生命周期，全项目单据统一）
 *
 * <p>与业务状态（如订单「待支付/已支付」）是两个维度，二者并存：
 * {@code bill_status} 管审批流转，实体自己的 {@code status} 管业务含义。</p>
 *
 * <p>流转白名单（其余全部拒绝）：</p>
 * <pre>
 * DRAFT       → IN_APPROVAL（提交） / CLOSED（作废）
 * IN_APPROVAL → ARCHIVED（通过） / DRAFT（驳回） / CLOSED（终止）
 * ARCHIVED    → 终态（不可作废、不可重开）
 * CLOSED      → 终态（不可重开，只能新建）
 * </pre>
 *
 * <p>三条硬约定：</p>
 * <ol>
 *   <li>有效性判断只认 {@code ARCHIVED}（不要写 {@code != DRAFT}）</li>
 *   <li>关联引用只允许选 {@code ARCHIVED} 的单据</li>
 *   <li>只有 {@code DRAFT} 可编辑，其余三态服务端拒绝写操作</li>
 * </ol>
 */
public enum BillStatusEnum implements IEnum<String> {

    /** 待提交（草稿，可编辑） */
    DRAFT("DRAFT", "待提交"),
    /** 审批中（流转中，锁定编辑） */
    IN_APPROVAL("IN_APPROVAL", "审批中"),
    /** 已归档（审批通过，正式生效，终态） */
    ARCHIVED("ARCHIVED", "已归档"),
    /** 已关闭（主动终止/作废，永不生效，终态） */
    CLOSED("CLOSED", "已关闭");

    @EnumValue
    private final String value;

    private final String desc;

    BillStatusEnum(String value, String desc) {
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

    /** 是否可编辑（仅待提交） */
    public boolean isEditable() {
        return this == DRAFT;
    }

    /** 是否已生效（仅已归档；有效性判断只认这个） */
    public boolean isEffective() {
        return this == ARCHIVED;
    }

    /** 是否终态（已归档 / 已关闭） */
    public boolean isTerminal() {
        return this == ARCHIVED || this == CLOSED;
    }

    /**
     * 是否允许从当前状态流转到目标状态（白名单）
     */
    public boolean canTransitTo(BillStatusEnum target) {
        if (target == null) {
            return false;
        }
        return switch (this) {
            case DRAFT -> target == IN_APPROVAL || target == CLOSED;
            case IN_APPROVAL -> target == ARCHIVED || target == DRAFT || target == CLOSED;
            case ARCHIVED, CLOSED -> false;
        };
    }

    /**
     * 根据 value 获取枚举
     */
    public static BillStatusEnum getByValue(String value) {
        for (var status : values()) {
            if (status.value.equals(value)) {
                return status;
            }
        }
        return null;
    }
}
