package com.thinkkit.sysModule.sysPermission.application;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.sysModule.sysPermission.domain.EntityMeta;
import com.thinkkit.util.MybatisPlusUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Component
@Order(100)
@RequiredArgsConstructor
public class EntityMetaSyncRunner implements ApplicationRunner {

    private final EntityMetaAppService entityMetaService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(ApplicationArguments args) {
        log.info("开始同步实体元数据");
        try {
            syncAllEntities();
            var allMetas = entityMetaService.list();
            EntityMeta.initCache(allMetas);
            log.info("实体元数据同步完成，静态缓存初始化完成，共 {} 条", allMetas.size());
        } catch (Exception e) {
            log.error("实体元数据同步失败: {}", e.getMessage(), e);
        }
    }

    private void syncAllEntities() {
        var entityClasses = TableInfoHelper.getTableInfos().stream()
                .map(TableInfo::getEntityType)
                .filter(Objects::nonNull)
                .filter(clazz -> !clazz.equals(BaseEntity.class))
                .filter(BaseEntity.class::isAssignableFrom)
                .toList();

        log.info("发现 {} 个 BaseEntity 子类实体", entityClasses.size());

        var expectedMetaMap = entityClasses.stream()
                .flatMap(this::buildEntityMetaStream)
                .collect(Collectors.toMap(
                        m -> m.getTableName() + ":" + m.getColumnName(),
                        m -> m,
                        (existing, replacement) -> existing,
                        java.util.LinkedHashMap::new
                ));

        log.info("期望元数据共 {} 个字段", expectedMetaMap.size());

        var existingMetas = entityMetaService.list().stream().filter(m-> m.getDeleted() != true).toList();
        var existingMetaMap = existingMetas.stream()
                .collect(Collectors.toMap(
                        m -> m.getTableName() + ":" + m.getColumnName(),
                        m -> m
                ));

        var addList = expectedMetaMap.entrySet().stream()
                .filter(e -> !existingMetaMap.containsKey(e.getKey()))
                .map(Map.Entry::getValue)
                .toList();

        var updateList = expectedMetaMap.entrySet().stream()
                .filter(e -> existingMetaMap.containsKey(e.getKey()))
                .filter(e -> isMetadataChanged(e.getValue(), existingMetaMap.get(e.getKey())))
                .peek(e -> e.getValue().setId(existingMetaMap.get(e.getKey()).getId()))
                .map(Map.Entry::getValue)
                .toList();

        var deleteList = existingMetas.stream()
                .filter(m -> !expectedMetaMap.containsKey(m.getTableName() + ":" + m.getColumnName()))
                .toList();

        executeSync(addList, updateList, deleteList);

        log.info("同步完成: 新增 {} 条, 更新 {} 条, 删除 {} 条",
                addList.size(), updateList.size(), deleteList.size());
    }

    private java.util.stream.Stream<EntityMeta> buildEntityMetaStream(Class<?> entityClass) {
        var tableNameAnno = entityClass.getAnnotation(TableName.class);
        if (tableNameAnno == null) return java.util.stream.Stream.empty();

        var tableName = tableNameAnno.value();
        var fields = MybatisPlusUtils.getAllFields(entityClass);

        return fields.stream()
                .map(field -> new java.util.AbstractMap.SimpleEntry<>(field, getColumnName(field)))
                .filter(e -> e.getValue() != null && !e.getValue().isEmpty())
                .collect(Collectors.groupingBy(
                        java.util.AbstractMap.SimpleEntry::getValue,
                        Collectors.collectingAndThen(
                                Collectors.toList(),
                                list -> {
                                    var first = list.get(0);
                                    return buildEntityMeta(entityClass, tableName, first.getKey(), first.getValue());
                                }
                        )
                ))
                .values()
                .stream();
    }

    private EntityMeta buildEntityMeta(Class<?> entityClass, String tableName, Field field, String columnName) {
        var meta = new EntityMeta();
        meta.setCode(meta.generateCode());
        meta.setEntityClass(entityClass.getName());
        meta.setEntityName(entityClass.getSimpleName());
        meta.setTableName(tableName);
        meta.setColumnName(columnName);
        meta.setFieldName(field.getName());
        meta.setFieldType(field.getType().getSimpleName());
        meta.setIsPrimaryKey(field.getAnnotation(TableId.class) != null);
        meta.setIsLogicDelete("deleted".equals(field.getName()));

        var tableFieldAnno = field.getAnnotation(TableField.class);
        if (tableFieldAnno != null) {
            meta.setFillStrategy(tableFieldAnno.fill().name());
        }

        meta.setEntityDesc(getEntityDesc(entityClass));
        meta.setFieldDesc(getFieldDesc(field));

        return meta;
    }

    private boolean isMetadataChanged(EntityMeta expected, EntityMeta existing) {
        return !Objects.equals(expected.getEntityClass(), existing.getEntityClass())
                || !Objects.equals(expected.getEntityName(), existing.getEntityName())
                || !Objects.equals(expected.getEntityDesc(), existing.getEntityDesc())
                || !Objects.equals(expected.getFieldName(), existing.getFieldName())
                || !Objects.equals(expected.getFieldDesc(), existing.getFieldDesc())
                || !Objects.equals(expected.getFieldType(), existing.getFieldType())
                || !Objects.equals(expected.getIsPrimaryKey(), existing.getIsPrimaryKey())
                || !Objects.equals(expected.getIsLogicDelete(), existing.getIsLogicDelete())
                || !Objects.equals(expected.getFillStrategy(), existing.getFillStrategy());
    }

    @Transactional(rollbackFor = Exception.class)
    protected void executeSync(List<EntityMeta> addList, List<EntityMeta> updateList, List<EntityMeta> deleteList) {
        if (!addList.isEmpty()) {
            entityMetaService.saveBatch(addList);
        }
        if (!updateList.isEmpty()) {
            entityMetaService.updateBatch(updateList);
        }
        if (!deleteList.isEmpty()) {
            var deleteIds = deleteList.stream().map(EntityMeta::getId).toList();
            entityMetaService.removeByIds(deleteIds);
        }
    }

    private String getColumnName(Field field) {
        var tableId = field.getAnnotation(TableId.class);
        if (tableId != null) {
            return tableId.value();
        }
        var tableField = field.getAnnotation(TableField.class);
        if (tableField != null) {
            return tableField.value();
        }
        return null;
    }

    /**
     * 从实体类 @Schema 注解提取实体描述
     */
    private String getEntityDesc(Class<?> entityClass) {
        var schema = entityClass.getAnnotation(Schema.class);
        return schema != null && !schema.description().isEmpty() ? schema.description() : StringUtils.EMPTY;
    }

    /**
     * 从字段 @Schema 注解提取字段描述
     */
    private String getFieldDesc(Field field) {
        var schema = field.getAnnotation(Schema.class);
        return schema != null && !schema.description().isEmpty() ? schema.description() : StringUtils.EMPTY;
    }
}
