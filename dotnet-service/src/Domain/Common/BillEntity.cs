using System.ComponentModel;
using Domain.Common.Enums;

namespace Domain.Common;

/// <summary>
/// 单据实体基类（需要审批的单据继承它）
///
/// 统一承载审批生命周期：<c>BillStatus</c> 列 <c>bill_status</c>（由
/// <c>AppDbContext.OnModelCreating</c> 统一映射，实体配置无需重复声明）。
/// 子类不要重复声明该属性，也不要与业务状态 Status 混用。
///
/// 流转白名单见 <see cref="BillStatusEnumExtensions.CanTransitTo"/>：
/// 非法流转统一抛 <see cref="BusinessException"/>（4008）；非「待提交」状态
/// 写操作前先调 <see cref="EnsureEditable"/>。
/// </summary>
[Description("单据实体基类")]
public abstract class BillEntity : BaseEntity
{
    /// <summary>单据状态（DRAFT / IN_APPROVAL / ARCHIVED / CLOSED）</summary>
    [Description("单据状态")]
    public BillStatusEnum BillStatus { get; set; } = BillStatusEnum.DRAFT;

    /// <summary>是否可编辑（仅待提交）</summary>
    public bool IsEditable() => BillStatus.IsEditable();

    /// <summary>非待提交状态拒绝写操作</summary>
    public void EnsureEditable()
    {
        if (!IsEditable())
            throw new BusinessException(4009, "当前单据状态不可编辑");
    }

    /// <summary>提交审批：待提交 → 审批中</summary>
    public void Submit() => TransitTo(BillStatusEnum.IN_APPROVAL);

    /// <summary>审批通过：审批中 → 已归档</summary>
    public void Approve() => TransitTo(BillStatusEnum.ARCHIVED);

    /// <summary>驳回：审批中 → 待提交</summary>
    public void Reject() => TransitTo(BillStatusEnum.DRAFT);

    /// <summary>关闭：待提交/审批中 → 已关闭</summary>
    public void Close() => TransitTo(BillStatusEnum.CLOSED);

    /// <summary>按白名单流转，非法流转抛 4008</summary>
    protected void TransitTo(BillStatusEnum target)
    {
        if (!BillStatus.CanTransitTo(target))
            throw new BusinessException(4008, $"不允许的状态流转: {BillStatus} → {target}");
        BillStatus = target;
    }
}
