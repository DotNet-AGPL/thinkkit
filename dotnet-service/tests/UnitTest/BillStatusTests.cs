using Domain.Common;
using Domain.Common.Enums;

namespace UnitTest;

/// <summary>
/// 单据状态契约（对齐 docs/单据审批规范.md 与 Java 端 BillStatusEnum）
/// </summary>
public class BillStatusTests
{
    [Fact]
    public void Values_ShouldMatchContract()
    {
        Assert.Equal(new[]
        {
            BillStatusEnum.DRAFT,
            BillStatusEnum.IN_APPROVAL,
            BillStatusEnum.ARCHIVED,
            BillStatusEnum.CLOSED,
        }, Enum.GetValues<BillStatusEnum>());
    }

    [Fact]
    public void Semantics_ShouldMatchContract()
    {
        // 仅 DRAFT 可编辑
        Assert.True(BillStatusEnum.DRAFT.IsEditable());
        Assert.False(BillStatusEnum.IN_APPROVAL.IsEditable());
        Assert.False(BillStatusEnum.ARCHIVED.IsEditable());
        Assert.False(BillStatusEnum.CLOSED.IsEditable());

        // 仅 ARCHIVED 生效
        Assert.True(BillStatusEnum.ARCHIVED.IsEffective());
        Assert.False(BillStatusEnum.DRAFT.IsEffective());
        Assert.False(BillStatusEnum.IN_APPROVAL.IsEffective());
        Assert.False(BillStatusEnum.CLOSED.IsEffective());

        // 终态
        Assert.True(BillStatusEnum.ARCHIVED.IsTerminal());
        Assert.True(BillStatusEnum.CLOSED.IsTerminal());
        Assert.False(BillStatusEnum.DRAFT.IsTerminal());
        Assert.False(BillStatusEnum.IN_APPROVAL.IsTerminal());
    }

    [Fact]
    public void Transitions_ShouldFollowWhitelist()
    {
        // 允许
        Assert.True(BillStatusEnum.DRAFT.CanTransitTo(BillStatusEnum.IN_APPROVAL));
        Assert.True(BillStatusEnum.DRAFT.CanTransitTo(BillStatusEnum.CLOSED));
        Assert.True(BillStatusEnum.IN_APPROVAL.CanTransitTo(BillStatusEnum.ARCHIVED));
        Assert.True(BillStatusEnum.IN_APPROVAL.CanTransitTo(BillStatusEnum.DRAFT));
        Assert.True(BillStatusEnum.IN_APPROVAL.CanTransitTo(BillStatusEnum.CLOSED));

        // 终态不可流转
        foreach (var target in Enum.GetValues<BillStatusEnum>())
        {
            Assert.False(BillStatusEnum.ARCHIVED.CanTransitTo(target), "已归档不可再流转");
            Assert.False(BillStatusEnum.CLOSED.CanTransitTo(target), "已关闭不可再流转");
        }

        // 跨级 / 自环
        Assert.False(BillStatusEnum.DRAFT.CanTransitTo(BillStatusEnum.ARCHIVED));
        Assert.False(BillStatusEnum.DRAFT.CanTransitTo(BillStatusEnum.DRAFT));
    }

    [Fact]
    public void ParseOrNull_ShouldBeCaseInsensitive()
    {
        Assert.Equal(BillStatusEnum.IN_APPROVAL, "in_approval".ParseOrNull<BillStatusEnum>());
        Assert.Equal(BillStatusEnum.ARCHIVED, "ARCHIVED".ParseOrNull<BillStatusEnum>());
        Assert.Null("UNKNOWN".ParseOrNull<BillStatusEnum>());
        Assert.Null(((string?)null).ParseOrNull<BillStatusEnum>());
    }
}
