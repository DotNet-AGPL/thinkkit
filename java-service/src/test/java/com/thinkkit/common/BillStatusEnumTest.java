package com.thinkkit.common;

import com.thinkkit.common.enums.BillStatusEnum;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 单据状态契约（对齐 docs/单据审批规范.md）
 */
@DisplayName("单据状态 BillStatus")
class BillStatusEnumTest {

    @Test
    @DisplayName("枚举值 / 中文 / 反查")
    void valuesAndLookup() {
        assertEquals("DRAFT", BillStatusEnum.DRAFT.getValue());
        assertEquals("IN_APPROVAL", BillStatusEnum.IN_APPROVAL.getValue());
        assertEquals("ARCHIVED", BillStatusEnum.ARCHIVED.getValue());
        assertEquals("CLOSED", BillStatusEnum.CLOSED.getValue());

        assertEquals("待提交", BillStatusEnum.DRAFT.getDesc());
        assertEquals("审批中", BillStatusEnum.IN_APPROVAL.getDesc());
        assertEquals("已归档", BillStatusEnum.ARCHIVED.getDesc());
        assertEquals("已关闭", BillStatusEnum.CLOSED.getDesc());

        assertEquals(BillStatusEnum.DRAFT, BillStatusEnum.getByValue("DRAFT"));
        assertEquals(BillStatusEnum.CLOSED, BillStatusEnum.getByValue("CLOSED"));
        assertNull(BillStatusEnum.getByValue("UNKNOWN"));
        assertNull(BillStatusEnum.getByValue(null));
    }

    @Test
    @DisplayName("语义：仅 DRAFT 可编辑、仅 ARCHIVED 生效、ARCHIVED/CLOSED 为终态")
    void semantics() {
        assertTrue(BillStatusEnum.DRAFT.isEditable());
        assertFalse(BillStatusEnum.IN_APPROVAL.isEditable());
        assertFalse(BillStatusEnum.ARCHIVED.isEditable());
        assertFalse(BillStatusEnum.CLOSED.isEditable());

        assertTrue(BillStatusEnum.ARCHIVED.isEffective());
        assertFalse(BillStatusEnum.DRAFT.isEffective());
        assertFalse(BillStatusEnum.IN_APPROVAL.isEffective());
        assertFalse(BillStatusEnum.CLOSED.isEffective());

        assertTrue(BillStatusEnum.ARCHIVED.isTerminal());
        assertTrue(BillStatusEnum.CLOSED.isTerminal());
        assertFalse(BillStatusEnum.DRAFT.isTerminal());
        assertFalse(BillStatusEnum.IN_APPROVAL.isTerminal());
    }

    @Test
    @DisplayName("流转白名单")
    void transitions() {
        // 允许
        assertTrue(BillStatusEnum.DRAFT.canTransitTo(BillStatusEnum.IN_APPROVAL));
        assertTrue(BillStatusEnum.DRAFT.canTransitTo(BillStatusEnum.CLOSED));
        assertTrue(BillStatusEnum.IN_APPROVAL.canTransitTo(BillStatusEnum.ARCHIVED));
        assertTrue(BillStatusEnum.IN_APPROVAL.canTransitTo(BillStatusEnum.DRAFT));
        assertTrue(BillStatusEnum.IN_APPROVAL.canTransitTo(BillStatusEnum.CLOSED));

        // 拒绝：终态不可流转
        for (var target : BillStatusEnum.values()) {
            assertFalse(BillStatusEnum.ARCHIVED.canTransitTo(target), "已归档不可再流转");
            assertFalse(BillStatusEnum.CLOSED.canTransitTo(target), "已关闭不可再流转");
        }

        // 拒绝：跨级 / 自环 / 空
        assertFalse(BillStatusEnum.DRAFT.canTransitTo(BillStatusEnum.ARCHIVED));
        assertFalse(BillStatusEnum.DRAFT.canTransitTo(BillStatusEnum.DRAFT));
        assertFalse(BillStatusEnum.DRAFT.canTransitTo(null));
    }
}
