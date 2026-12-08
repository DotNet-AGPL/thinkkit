package com.thinkkit.sysModule.sysPermission.controller;

import com.thinkkit.common.Result;
import com.thinkkit.sysModule.sysPermission.domain.EntityMeta;
import com.thinkkit.sysModule.sysPermission.application.EntityMetaAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.thinkkit.sysModule.sysPermission.vo.EntityMetaVo;

@Tag(name = "实体元数据", description = "实体元数据查询（纯列元数据字典，只读）")
@RestController
@RequestMapping("/entity-meta")
@RequiredArgsConstructor
public class EntityMetaController {

    private final EntityMetaAppService entityMetaService;

    @Operation(summary = "获取所有实体元数据")
    @GetMapping("/all")
    public Result<List<EntityMetaVo>> getAll() {
        var list = entityMetaService.list().stream()
                .map(this::toDetailVO)
                .toList();
        return Result.success(list);
    }

    private EntityMetaVo toDetailVO(EntityMeta m) {
        return new EntityMetaVo()
                .setId(m.getId())
                .setEntityClass(m.getEntityClass())
                .setEntityName(m.getEntityName())
                .setEntityDesc(m.getEntityDesc())
                .setTableName(m.getTableName())
                .setColumnName(m.getColumnName())
                .setColumnComment(m.getFieldDesc())
                .setFieldName(m.getFieldName())
                .setFieldType(m.getFieldType())
                .setIsPrimaryKey(m.getIsPrimaryKey())
                .setIsLogicDelete(m.getIsLogicDelete())
                .setFillStrategy(m.getFillStrategy())
                .setCreateTime(m.getCreateTime())
                .setUpdateTime(m.getUpdateTime())
                .setCreateByCode(m.getCreateByCode())
                .setUpdateByCode(m.getUpdateByCode());
    }

    @Operation(summary = "获取表的列元数据")
    @GetMapping("/table/{tableName}/columns")
    public Result<List<EntityMeta>> getTableColumns(
            @Parameter(description = "表名") @PathVariable String tableName) {
        var columns = entityMetaService.getTableColumns(tableName);
        return Result.success(columns);
    }

    @Operation(summary = "获取主键列元数据")
    @GetMapping("/table/{tableName}/primary-keys")
    public Result<List<EntityMeta>> getPrimaryKeyColumns(
            @Parameter(description = "表名") @PathVariable String tableName) {
        var columns = entityMetaService.getPrimaryKeyColumns(tableName);
        return Result.success(columns);
    }
}
