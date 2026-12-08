package com.thinkkit.sysModule.sysNotice.domain;

import com.baomidou.mybatisplus.annotation.IEnum;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonValue;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * 系统公告实体
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "系统公告")
@TableName(value = "sys_notice", autoResultMap = true)
public class Notice extends BaseEntity implements Copyable<Notice> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public Notice copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        Notice copy(Notice source);
    }


    /**
     * 标题
     */
    @Schema(description = "标题")
    @TableField("title")
    private String title;

    /**
     * 正文
     */
    @Schema(description = "正文")
    @TableField("content")
    private String content;

    /**
     * 公告类型
     */
    @Schema(description = "公告类型: NOTICE-通知, ANNOUNCEMENT-公告, MAINTENANCE-维护, URGENT-紧急")
    @TableField("notice_type")
    private NoticeType noticeType = NoticeType.NOTICE;

    /**
     * 公告级别
     */
    @Schema(description = "公告级别: NORMAL-普通, IMPORTANT-重要")
    @TableField("level")
    private Level level = Level.NORMAL;

    /**
     * 是否置顶
     */
    @Schema(description = "是否置顶")
    @TableField("is_top")
    private Boolean isTop = false;

    /**
     * 排序号
     */
    @Schema(description = "排序号")
    @TableField("sort")
    private Integer sort = 0;

    /**
     * 状态: true-发布, false-停用
     */
    @Schema(description = "状态: true-发布, false-停用")
    @TableField("status")
    private Boolean status = true;

    /**
     * 发布时间
     */
    @Schema(description = "发布时间")
    @TableField("publish_time")
    private LocalDateTime publishTime;

    /**
     * 过期时间
     */
    @Schema(description = "过期时间")
    @TableField("expire_time")
    private LocalDateTime expireTime;

    @Override
    public String generateCode() {
        return "NOTICE" + super.generateCode();
    }

    /**
     * 公告类型枚举
     */
    public enum NoticeType implements IEnum<String> {
        NOTICE("NOTICE", "通知"),
        ANNOUNCEMENT("ANNOUNCEMENT", "公告"),
        MAINTENANCE("MAINTENANCE", "维护"),
        URGENT("URGENT", "紧急");

        private final String value;
        private final String desc;

        NoticeType(String value, String desc) {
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

        public static NoticeType getByValue(String value) {
            if (value == null) {
                return null;
            }
            for (var t : values()) {
                if (t.value.equalsIgnoreCase(value)) {
                    return t;
                }
            }
            return null;
        }
    }

    /**
     * 公告级别枚举
     */
    public enum Level implements IEnum<String> {
        NORMAL("NORMAL", "普通"),
        IMPORTANT("IMPORTANT", "重要");

        private final String value;
        private final String desc;

        Level(String value, String desc) {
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

        public static Level getByValue(String value) {
            if (value == null) {
                return null;
            }
            for (var l : values()) {
                if (l.value.equalsIgnoreCase(value)) {
                    return l;
                }
            }
            return null;
        }
    }
}
