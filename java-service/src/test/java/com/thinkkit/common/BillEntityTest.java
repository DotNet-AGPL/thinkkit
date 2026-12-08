package com.thinkkit.common;

import com.thinkkit.common.enums.BillStatusEnum;
import com.thinkkit.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 单据基类契约（对齐 docs/单据审批规范.md）
 */
@DisplayName("单据基类 BillEntity")
class BillEntityTest {

    /** 测试用单据实体 */
    private static class TestBill extends BillEntity {
    }

    @Test
    @DisplayName("默认待提交且可编辑")
    void defaultsToDraft() {
        var bill = new TestBill();
        assertEquals(BillStatusEnum.DRAFT, bill.getBillStatus());
        assertTrue(bill.isEditable());
        bill.ensureEditable();
    }

    @Test
    @DisplayName("提交 → 通过：待提交 → 审批中 → 已归档")
    void submitThenApprove() {
        var bill = new TestBill();
        bill.submit();
        assertEquals(BillStatusEnum.IN_APPROVAL, bill.getBillStatus());
        assertFalse(bill.isEditable());

        bill.approve();
        assertEquals(BillStatusEnum.ARCHIVED, bill.getBillStatus());
        assertTrue(bill.getBillStatus().isEffective());
    }

    @Test
    @DisplayName("驳回：审批中 → 待提交")
    void rejectReturnsToDraft() {
        var bill = new TestBill();
        bill.submit();
        bill.reject();
        assertEquals(BillStatusEnum.DRAFT, bill.getBillStatus());
        assertTrue(bill.isEditable());
    }

    @Test
    @DisplayName("关闭：待提交 / 审批中均可关闭")
    void closeFromDraftOrInApproval() {
        var fromDraft = new TestBill();
        fromDraft.close();
        assertEquals(BillStatusEnum.CLOSED, fromDraft.getBillStatus());

        var fromApproval = new TestBill();
        fromApproval.submit();
        fromApproval.close();
        assertEquals(BillStatusEnum.CLOSED, fromApproval.getBillStatus());
    }

    @Test
    @DisplayName("非法流转抛 4008")
    void illegalTransitionsThrow() {
        var draft = new TestBill();
        assertEquals(4008, assertThrows(BusinessException.class, draft::approve).getCode());
        assertEquals(4008, assertThrows(BusinessException.class, draft::reject).getCode());

        var archived = new TestBill();
        archived.submit();
        archived.approve();
        assertEquals(4008, assertThrows(BusinessException.class, archived::close).getCode());
        assertEquals(4008, assertThrows(BusinessException.class, archived::submit).getCode());

        var closed = new TestBill();
        closed.close();
        assertEquals(4008, assertThrows(BusinessException.class, closed::submit).getCode());
        assertEquals(4008, assertThrows(BusinessException.class, closed::reject).getCode());
    }

    @Test
    @DisplayName("非待提交状态 ensureEditable 抛 4009")
    void ensureEditableRejectsNonDraft() {
        var bill = new TestBill();
        bill.submit();
        var ex = assertThrows(BusinessException.class, bill::ensureEditable);
        assertEquals(4009, ex.getCode());
    }
}
