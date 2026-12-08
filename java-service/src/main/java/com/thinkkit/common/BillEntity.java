package com.thinkkit.common;

import com.baomidou.mybatisplus.annotation.TableField;
import com.thinkkit.common.enums.BillStatusEnum;
import com.thinkkit.exception.BusinessException;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 单据实体基类（需要审批的单据继承它）
 *
 * <p>统一承载审批生命周期：{@code billStatus} 列 {@code bill_status}。
 * **子类不要重复声明该字段**，也不要与业务状态 {@code status} 混用。</p>
 *
 * <p>流转白名单见 {@link BillStatusEnum#canTransitTo}：
 * 非法流转统一抛 {@code BusinessException(4008)}；非「待提交」状态写操作前
 * 先调 {@link #ensureEditable()}。</p>
 *
 * <p>标准写法：</p>
 * <pre>
 * public class Reimburse extends BillEntity implements Copyable&lt;Reimburse&gt; {
 *     // 业务字段...
 * }
 *
 * // 更新：改副本 → 关旧开新
 * var next = old.copy();
 * dto.applyTo(next);
 * next.submit();              // 状态流转在实体上完成
 * repository.update(old, next);
 * </pre>
 *
 * <p>注意：不加 {@code @Accessors(chain = true)}，与 {@link BaseEntity} 保持一致，
 * 避免子类链式构建时 setter 返回基类类型。</p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
public abstract class BillEntity extends BaseEntity {

    /**
     * 单据状态（DRAFT / IN_APPROVAL / ARCHIVED / CLOSED）
     */
    @Schema(description = "单据状态：DRAFT/IN_APPROVAL/ARCHIVED/CLOSED")
    @TableField("bill_status")
    private BillStatusEnum billStatus = BillStatusEnum.DRAFT;

    /** 是否可编辑（仅待提交） */
    public boolean isEditable() {
        return BillStatusEnum.DRAFT == billStatus;
    }

    /** 非待提交状态拒绝写操作 */
    public void ensureEditable() {
        if (!isEditable()) {
            throw new BusinessException(4009, "当前单据状态不可编辑");
        }
    }

    /** 提交审批：待提交 → 审批中 */
    public void submit() {
        transitTo(BillStatusEnum.IN_APPROVAL);
    }

    /** 审批通过：审批中 → 已归档 */
    public void approve() {
        transitTo(BillStatusEnum.ARCHIVED);
    }

    /** 驳回：审批中 → 待提交 */
    public void reject() {
        transitTo(BillStatusEnum.DRAFT);
    }

    /** 关闭：待提交/审批中 → 已关闭 */
    public void close() {
        transitTo(BillStatusEnum.CLOSED);
    }

    /**
     * 按白名单流转，非法流转抛 {@code 4008}
     */
    protected void transitTo(BillStatusEnum target) {
        if (billStatus == null || !billStatus.canTransitTo(target)) {
            throw new BusinessException(4008,
                    "不允许的状态流转: " + (billStatus == null ? "null" : billStatus.getValue())
                            + " → " + (target == null ? "null" : target.getValue()));
        }
        this.billStatus = target;
    }
}
