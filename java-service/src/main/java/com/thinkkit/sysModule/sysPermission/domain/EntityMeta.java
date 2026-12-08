package com.thinkkit.sysModule.sysPermission.domain;

import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 实体元数据（纯列元数据字典，从实体反射获取）
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@TableName("sys_entity_meta")
@Schema(description = "实体元数据")
public class EntityMeta extends BaseEntity implements Copyable<EntityMeta> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public EntityMeta copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        EntityMeta copy(EntityMeta source);
    }


    /**
     * 静态缓存：Map<tableName, Map<columnName, EntityMeta>>
     */
    private static final Map<String, Map<String, EntityMeta>> CACHE = new ConcurrentHashMap<>();

    /**
     * 初始化静态缓存（启动同步后调用）
     */
    public static void initCache(List<EntityMeta> allMetas) {
        CACHE.clear();
        CACHE.putAll(allMetas.stream()
            .collect(Collectors.groupingBy(
                EntityMeta::getTableName,
                Collectors.toMap(EntityMeta::getColumnName, m -> m)
            ))
        );
    }

    /**
     * 获取某表的列元数据映射
     */
    public static Map<String, EntityMeta> getColumnMap(String tableName) {
        return CACHE.getOrDefault(tableName, Collections.emptyMap());
    }

    /**
     * 实体类
     */
    @Schema(description = "实体类")
    @TableField("entity_class")
    private String entityClass;

    /**
     * 实体名称
     */
    @Schema(description = "实体名称")
    @TableField("entity_name")
    private String entityName;

    /**
     * 实体描述（从实体类 @Schema 注解提取）
     */
    @Schema(description = "实体描述（从实体类 @Schema 注解提取）")
    @TableField("entity_desc")
    private String entityDesc;

    /**
     * 表名
     */
    @Schema(description = "表名")
    @TableField("table_name")
    private String tableName;

    /**
     * 字段名
     */
    @Schema(description = "字段名")
    @TableField("field_name")
    private String fieldName;

    /**
     * 字段描述（从字段 @Schema 注解提取）
     */
    @Schema(description = "字段描述（从字段 @Schema 注解提取）")
    @TableField("field_desc")
    private String fieldDesc;

    /**
     * 字段类型
     */
    @Schema(description = "字段类型")
    @TableField("field_type")
    private String fieldType;

    /**
     * 列名
     */
    @Schema(description = "列名")
    @TableField("column_name")
    private String columnName;

    /**
     * 是否主键
     */
    @Schema(description = "是否主键")
    @TableField("is_primary_key")
    private Boolean isPrimaryKey;

    /**
     * 是否逻辑删除
     */
    @Schema(description = "是否逻辑删除")
    @TableField("is_logic_delete")
    private Boolean isLogicDelete;

    /**
     * 填充策略
     */
    @Schema(description = "填充策略")
    @TableField("fill_strategy")
    private String fillStrategy;

    public boolean isPrimaryKey() {
        return isPrimaryKey != null && isPrimaryKey;
    }

    public boolean isLogicDelete() {
        return isLogicDelete != null && isLogicDelete;
    }
}
