package com.thinkkit.common;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 实体基类
 *
 * <p>包含所有实体公共字段：</p>
 * <ul>
 *   <li>id - 主键ID</li>
 *   <li>createTime - 创建时间</li>
 *   <li>updateTime - 更新时间</li>
 *   <li>createBy - 创建人ID</li>
 *   <li>updateBy - 更新人ID</li>
 *   <li>deleted - 是否删除</li>
 * </ul>
 **/
@Data
public abstract class BaseEntity implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final AtomicInteger atomicInteger = new AtomicInteger(0);
    private static final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 创建人编码
     */
    @Schema(description = "创建人编码")
    @TableField(value = "create_by_code", fill = FieldFill.INSERT)
    private String createByCode;

    /**
     * 更新人编码
     */
    @Schema(description = "更新人编码")
    @TableField(value = "update_by_code", fill = FieldFill.INSERT_UPDATE)
    private String updateByCode;

    /**
     * 备注
     */
    @Schema(description = "备注")
    @TableField("remark")
    private String remark;

    /**
     * 是否删除：false-否，true-是
     */
    @TableLogic
    @TableField(value = "deleted", fill = FieldFill.INSERT)
    private Boolean deleted = false;

    /**
     * 版本链标识（同一业务实体的所有版本共用一个 uid）
     */
    @Schema(description = "版本链标识")
    @TableField(value = "uid", fill = FieldFill.INSERT)
    private String uid;

    /**
     * 版本生效时间
     */
    @Schema(description = "版本生效时间")
    @TableField(value = "valid_from", fill = FieldFill.INSERT)
    private LocalDateTime validFrom;

    /**
     * 版本失效时间（null 表示当前版本）
     */
    @Schema(description = "版本失效时间（null=当前版本）")
    @TableField("valid_to")
    private LocalDateTime validTo;

    /**
     * 编码
     */
    @Schema(description = "编码")
    @TableField("code")
    private String code;

    /**
     * 生成编码，子类可 override
     */
    public String generateCode() {
        // 时间戳（毫秒级） + 自增序列
        return LocalDateTime.now().format(dateTimeFormatter) + atomicInteger.incrementAndGet();
    }
}
