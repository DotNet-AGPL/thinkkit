using System.Text.Json.Serialization;

namespace Domain.Common.Enums;

/// <summary>
/// 单据状态（审批生命周期，全项目单据统一）
///
/// 与业务状态（如订单「待支付/已支付」）是两个维度，二者并存：
/// <c>BillStatus</c> 管审批流转，实体自己的 Status 管业务含义。
///
/// 流转白名单（其余全部拒绝）：
///   DRAFT       → IN_APPROVAL（提交）/ CLOSED（作废）
///   IN_APPROVAL → ARCHIVED（通过）/ DRAFT（驳回）/ CLOSED（终止）
///   ARCHIVED    → 终态（不可作废、不可重开）
///   CLOSED      → 终态（不可重开，只能新建）
///
/// 三条硬约定：有效性只认 ARCHIVED；关联引用只允许选 ARCHIVED；
/// 只有 DRAFT 可编辑。
/// </summary>
[JsonConverter(typeof(JsonStringEnumConverter))]
public enum BillStatusEnum
{
    /// <summary>待提交（草稿，可编辑）</summary>
    DRAFT,

    /// <summary>审批中（流转中，锁定编辑）</summary>
    IN_APPROVAL,

    /// <summary>已归档（审批通过，正式生效，终态）</summary>
    ARCHIVED,

    /// <summary>已关闭（主动终止/作废，永不生效，终态）</summary>
    CLOSED
}

/// <summary>单据状态语义与流转规则（对齐 Java 端 BillStatusEnum）</summary>
public static class BillStatusEnumExtensions
{
    /// <summary>是否可编辑（仅待提交）</summary>
    public static bool IsEditable(this BillStatusEnum status) => status == BillStatusEnum.DRAFT;

    /// <summary>是否已生效（仅已归档；有效性判断只认这个）</summary>
    public static bool IsEffective(this BillStatusEnum status) => status == BillStatusEnum.ARCHIVED;

    /// <summary>是否终态（已归档 / 已关闭）</summary>
    public static bool IsTerminal(this BillStatusEnum status) =>
        status is BillStatusEnum.ARCHIVED or BillStatusEnum.CLOSED;

    /// <summary>是否允许从当前状态流转到目标状态（白名单）</summary>
    public static bool CanTransitTo(this BillStatusEnum from, BillStatusEnum to) => from switch
    {
        BillStatusEnum.DRAFT => to is BillStatusEnum.IN_APPROVAL or BillStatusEnum.CLOSED,
        BillStatusEnum.IN_APPROVAL => to is BillStatusEnum.ARCHIVED or BillStatusEnum.DRAFT or BillStatusEnum.CLOSED,
        _ => false,
    };
}
