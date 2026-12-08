using Domain.Common;
using Domain.Common.Enums;

namespace UnitTest;

/// <summary>
/// 单据基类契约（对齐 docs/单据审批规范.md 与 Java 端 BillEntity）
/// </summary>
public class BillEntityTests
{
    /// <summary>测试用单据实体</summary>
    private sealed class TestBill : BillEntity
    {
    }

    [Fact]
    public void Defaults_ToDraft_And_Editable()
    {
        var bill = new TestBill();
        Assert.Equal(BillStatusEnum.DRAFT, bill.BillStatus);
        Assert.True(bill.IsEditable());
        bill.EnsureEditable();
    }

    [Fact]
    public void Submit_Then_Approve()
    {
        var bill = new TestBill();
        bill.Submit();
        Assert.Equal(BillStatusEnum.IN_APPROVAL, bill.BillStatus);
        Assert.False(bill.IsEditable());

        bill.Approve();
        Assert.Equal(BillStatusEnum.ARCHIVED, bill.BillStatus);
        Assert.True(bill.BillStatus.IsEffective());
    }

    [Fact]
    public void Reject_Returns_ToDraft()
    {
        var bill = new TestBill();
        bill.Submit();
        bill.Reject();
        Assert.Equal(BillStatusEnum.DRAFT, bill.BillStatus);
        Assert.True(bill.IsEditable());
    }

    [Fact]
    public void Close_From_Draft_Or_InApproval()
    {
        var fromDraft = new TestBill();
        fromDraft.Close();
        Assert.Equal(BillStatusEnum.CLOSED, fromDraft.BillStatus);

        var fromApproval = new TestBill();
        fromApproval.Submit();
        fromApproval.Close();
        Assert.Equal(BillStatusEnum.CLOSED, fromApproval.BillStatus);
    }

    [Fact]
    public void IllegalTransitions_Throw4008()
    {
        var draft = new TestBill();
        Assert.Equal(4008, Assert.Throws<BusinessException>(draft.Approve).Code);
        Assert.Equal(4008, Assert.Throws<BusinessException>(draft.Reject).Code);

        var archived = new TestBill();
        archived.Submit();
        archived.Approve();
        Assert.Equal(4008, Assert.Throws<BusinessException>(archived.Close).Code);
        Assert.Equal(4008, Assert.Throws<BusinessException>(archived.Submit).Code);

        var closed = new TestBill();
        closed.Close();
        Assert.Equal(4008, Assert.Throws<BusinessException>(closed.Submit).Code);
        Assert.Equal(4008, Assert.Throws<BusinessException>(closed.Reject).Code);
    }

    [Fact]
    public void EnsureEditable_RejectsNonDraft()
    {
        var bill = new TestBill();
        bill.Submit();
        Assert.Equal(4009, Assert.Throws<BusinessException>(bill.EnsureEditable).Code);
    }
}
