# 后端代码生成模板（Java / service）

> 面向 `java-service/`（Spring Boot 3 + Java 21 + MyBatis-Plus + MyBatis-Plus-Join）。
> **核心约定**：业务标识使用 `code`；详情/更新/删除按 `code`（路由 `code/{code}`）。
> **每页一大 `{PageName}VO` + 一大 `{PageName}DTO`**（辅助结构内嵌，保留 `VO`/`DTO` 后缀）。
> **Controller 按页面命名**，路由 `{aggregate}/{page}`。
> 编码风格严格按照 `rules/code-rules.md`。

---

## 0. 文件位置与包结构

  类型   路径  
 ------ ------ 
  Domain 实体   `java-service/src/main/java/com/thinkkit/sysModule/{module}/domain/{EntityName}.java`  
  Domain 仓储接口   `java-service/src/main/java/com/thinkkit/sysModule/{module}/domain/{EntityName}Repository.java`（+ `{PageName}Query`）  
  仓储实现   `java-service/src/main/java/com/thinkkit/sysModule/{module}/infrastructure/mapper/{EntityName}Mapper.java` + `.../infrastructure/persistence/{EntityName}RepositoryImpl.java`  
  DTO   `java-service/src/main/java/com/thinkkit/sysModule/{module}/dto/{PageName}DTO.java`  
  VO   `java-service/src/main/java/com/thinkkit/sysModule/{module}/vo/{PageName}VO.java`  
  应用服务   `java-service/src/main/java/com/thinkkit/sysModule/{module}/application/{EntityName}AppService.java`  
  Controller   `java-service/src/main/java/com/thinkkit/sysModule/{module}/controller/{PageName}Controller.java`  
  建表脚本   `java-service/sql/V{version}__create_{module}_tables.sql`（SQLite 方言，手工执行）  

> `{module}` 为模块包名（camelCase，如 `sysNotice`、`sysBusinessFile`）；`{aggregate}` 为路由聚合前缀（kebab-case，如 `notice`、`business-file`）；`{page}` 为页面子路由（kebab-case，如 `manage`）；`{path}` = `{aggregate}/{page}`。

---

## 1. Entity

约定：
- 继承 `com.thinkkit.common.BaseEntity`（含 `id/code/createTime/updateTime/createByCode/updateByCode/remark/deleted/uid/validFrom/validTo`），**不重复声明**这些字段
- `@Data @Accessors(chain = true) @EqualsAndHashCode(callSuper = true) @TableName(value = "{table_name}", autoResultMap = true)`
- 每个字段 `@TableField("column_name")` + Javadoc + `@Schema(description="中文名")`
- 枚举定义为**实体内嵌枚举**，实现 `IEnum<String>` 且 `@JsonValue` 返回 value（JSON 序列化为名称字符串）
- 需要编码前缀时重写 `generateCode()`

```java
package com.thinkkit.sysModule.{module}.domain;

import com.baomidou.mybatisplus.annotation.IEnum;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonValue;
import com.thinkkit.common.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * {中文名称}实体
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "{中文名称}")
@TableName(value = "{table_name}", autoResultMap = true)
public class {EntityName} extends BaseEntity {

    /**
     * {字段中文名}
     */
    @Schema(description = "{字段中文名}")
    @TableField("name")
    private String name;

    /**
     * 状态: ENABLED-启用, DISABLED-禁用
     */
    @Schema(description = "状态: ENABLED-启用, DISABLED-禁用")
    @TableField("status")
    private Status status = Status.ENABLED;

    // ===== 关联字段（备注含"关联"时生成）=====
    /**
     * 关联{RefEntity}编码
     */
    @Schema(description = "关联{RefEntity}编码")
    @TableField("{ref_entity}_code")
    private String {refEntity}Code;

    @Override
    public String generateCode() {
        return "{PREFIX}" + super.generateCode();
    }

    /**
     * 状态枚举
     */
    public enum Status implements IEnum<String> {
        ENABLED("ENABLED", "启用"),
        DISABLED("DISABLED", "禁用");

        private final String value;
        private final String desc;

        Status(String value, String desc) {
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

        public static Status getByValue(String value) {
            if (value == null) {
                return null;
            }
            for (var s : values()) {
                if (s.value.equalsIgnoreCase(value)) {
                    return s;
                }
            }
            return null;
        }
    }
}
```

---

## 2. Domain 仓储接口 + Infrastructure 实现

约定：
- **仓储接口在 `domain`**：只返回领域对象与 `com.thinkkit.common.page.Paged<T>`，**不出现** `Page` / `MPJLambdaWrapper`；查询条件用 `{PageName}Query` record 传入
- **查询构造在 `infrastructure`**：`{EntityName}Mapper`（包名必须以 `.mapper` 结尾，供 `@MapperScan("com.thinkkit.**.mapper")` 扫描）+ `{EntityName}RepositoryImpl`
- **写路径**：新增用 `mapper.insert`（`code` 为空由仓储自动生成）；更新**必须**走 `Scd2Template.update(old, next)`（关旧开新），**禁止 `updateById`**
- 一个聚合一个仓储；关联表（`sys_role_menu` 等）不单独建仓储，作为所属聚合的仓储方法
- 需要关联显示名时：Impl 内二次查询补名（返回实体），或由应用层批量调关联仓储取名；**不要**让仓储返回 VO

```java
// domain/{PageName}Query.java
package com.thinkkit.sysModule.{module}.domain;

import java.time.LocalDate;

/**
 * {中文名称}查询条件（领域无关的查询入参）
 */
public record {PageName}Query(String keyword,
                              {EntityName}.Status status,
                              String {refEntity}Code,
                              LocalDate startDate,
                              LocalDate endDate) {

    public static {PageName}Query of(String keyword, {EntityName}.Status status, String {refEntity}Code) {
        return new {PageName}Query(keyword, status, {refEntity}Code, null, null);
    }
}
```

```java
// domain/{EntityName}Repository.java
package com.thinkkit.sysModule.{module}.domain;

import com.thinkkit.common.page.Paged;

import java.util.List;

/**
 * {中文名称}仓储（领域接口）
 */
public interface {EntityName}Repository {

    {EntityName} findByCode(String code);

    Paged<{EntityName}> findPage({PageName}Query query, int pageNo, int size);

    List<{EntityName}> findAll();

    /** 新增（写入首版） */
    void insert({EntityName} entity);

    /** 更新（SCD2：关旧版本、开新版本） */
    void update({EntityName} entity);

    /** 逻辑删除 */
    void delete({EntityName} entity);
}
```

```java
// infrastructure/mapper/{EntityName}Mapper.java
package com.thinkkit.sysModule.{module}.infrastructure.mapper;

import com.github.yulichang.base.MPJBaseMapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.sysModule.{module}.domain.{EntityName};
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface {EntityName}Mapper extends MPJBaseMapper<{EntityName}> {

    default {EntityName} selectByCode(String code) {
        return selectOne(new MPJLambdaWrapper<{EntityName}>()
                .eq({EntityName}::getCode, code)
                .eq({EntityName}::getDeleted, false));
    }
}
```

```java
// infrastructure/persistence/{EntityName}RepositoryImpl.java
package com.thinkkit.sysModule.{module}.infrastructure.persistence;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.page.Paged;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.{module}.domain.{EntityName};
import com.thinkkit.sysModule.{module}.domain.{EntityName}Repository;
import com.thinkkit.sysModule.{module}.domain.{PageName}Query;
import org.apache.commons.lang3.StringUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class {EntityName}RepositoryImpl extends BaseRepositoryImpl<{EntityName}, {EntityName}Mapper> implements {EntityName}Repository {

    public {EntityName}RepositoryImpl({EntityName}Mapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public {EntityName} findByCode(String code) {
        return {entityName}Mapper.selectByCode(code);
    }

    @Override
    public Paged<{EntityName}> findPage({PageName}Query query, int pageNo, int size) {
        var wrapper = new MPJLambdaWrapper<{EntityName}>()
                .selectAll({EntityName}.class)
                .eq({EntityName}::getDeleted, false)
                .like(StringUtils.isNotBlank(query.keyword()), {EntityName}::getName, query.keyword())
                .eq(query.status() != null, {EntityName}::getStatus, query.status())
                .eq(StringUtils.isNotBlank(query.{refEntity}Code()), {EntityName}::get{RefEntity}Code, query.{refEntity}Code())
                .orderByDesc({EntityName}::getCreateTime);
        var result = {entityName}Mapper.selectPage(new Page<>(pageNo, size), wrapper);
        return Paged.of(result.getRecords(), result.getTotal());
    }

    @Override
    public List<{EntityName}> findAll() {
        return {entityName}Mapper.selectList(new MPJLambdaWrapper<{EntityName}>()
                .eq({EntityName}::getDeleted, false));
    }

    // insert（code 为空自动生成）/ update(old, next) / delete 由 BaseRepositoryImpl 提供，无需重写
}
```

---

> 无关联字段时可省略 `leftJoin`/`selectAs`，仅 `selectAll`。

---

## 3. DTO / VO（每页一大 Vo + 一大 Dto）

### 3.1 VO（出参）

一个页面的**所有出参**内嵌到大 VO：
- 列表 → `PageVO`；详情 → `DetailVO`
- 下拉选项 → 语义化 `*OptionVO`（如 `RoomOptionVO`）
- 子实体 → `{SubEntity}VO`

```java
package com.thinkkit.sysModule.{module}.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * {中文名称}管理页 - 视图对象
 */
public class {PageName}VO {

    /** 列表项（分页查询专用，不含子实体） */
    @Data
    @Accessors(chain = true)
    @Schema(description = "{中文名称}列表项")
    public static class PageVO {
        private Long id;
        private String code;
        private String name;
        /** 关联{RefEntity}显示名 */
        private String {refEntity}Name;
        private String status;
        private Integer sort;
        private LocalDateTime createTime;
    }

    /** 详情 */
    @Data
    @Accessors(chain = true)
    @Schema(description = "{中文名称}详情")
    public static class DetailVO {
        private Long id;
        private String code;
        private String name;
        private String status;
        private String {refEntity}Code;
        private String {refEntity}Name;
        private Integer sort;
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
        /** 子实体（有子实体时生成） */
        // private List<{SubEntity}VO> {subEntities};
    }

    /** 自身下拉选项 */
    @Data
    @Accessors(chain = true)
    @Schema(description = "{中文名称}下拉选项")
    public static class OptionVO {
        private String value;
        private String label;
    }

    /** 关联实体下拉（按需，语义化命名） */
    // @Data
    // @Accessors(chain = true)
    // public static class {RefEntity}OptionVO { private String value; private String label; }

    /** 子实体 VO（有子实体时生成） */
    // @Data
    // @Accessors(chain = true)
    // public static class {SubEntity}VO { private String code; private String name; }
}
```

### 3.2 DTO（入参）

```java
package com.thinkkit.sysModule.{module}.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * {中文名称}管理页 - 入参 DTO
 */
public class {PageName}DTO {

    /** 保存（创建/更新共用） */
    @Data
    @Accessors(chain = true)
    @Schema(description = "{中文名称}保存请求")
    public static class SaveDTO {
        private String code;
        private String name;
        private String status;
        private String {refEntity}Code;
        private Integer sort;
        /** 子实体列表（有子实体时生成） */
        // private List<{SubEntity}DTO> {subEntities};
    }

    /** 子实体 DTO（有子实体时生成） */
    // @Data
    // @Accessors(chain = true)
    // public static class {SubEntity}DTO { private String code; private String name; }

    /** 导入结果 */
    @Data
    @Accessors(chain = true)
    @Schema(description = "导入结果")
    public static class ImportResultDTO {
        private int total;
        private int success;
        private int failed;
        private List<ImportErrorDTO> errors;
    }

    /** 导入错误项 */
    @Data
    @Accessors(chain = true)
    @Schema(description = "导入错误项")
    public static class ImportErrorDTO {
        private int row;
        private String field;
        private String message;
    }
}
```

> 无请求体的页面不建 DTO；无子实体时不生成子实体内嵌类。

---

## 4. Application 应用服务

约定：
- `@Slf4j @Service @RequiredArgsConstructor`（**不建接口**，直接实现类），类名 `{EntityName}AppService`，包 `application`
- **只注入 Domain 仓储**（`{EntityName}Repository` + 关联聚合仓储），**禁止注入 Mapper**、禁止拼接 Wrapper/SQL
- 写操作 `@Transactional(rollbackFor = Exception.class)`
- 不存在抛 `BusinessException(404, "…不存在")`；参数错误抛 `BusinessException(400, "…")`
- 创建：`entity.setCode(entity.generateCode())` → `repository.insert(entity)`
- 更新/改状态：`repository.update(old, next)`（改 `old.copy()` 副本，内部走 SCD2 关旧开新）
- 删除：`repository.delete(entity)`（`@TableLogic` 自动软删除）
- 应用层可以使用 MyBatis-Plus `Page` 作为**返回容器**（控制器契约），但不得直接使用 Mapper/Wrapper

```java
package com.thinkkit.sysModule.{module}.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.page.Paged;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.{module}.domain.{EntityName};
import com.thinkkit.sysModule.{module}.domain.{EntityName}Repository;
import com.thinkkit.sysModule.{module}.domain.{PageName}Query;
import com.thinkkit.sysModule.{module}.dto.{PageName}DTO;
import com.thinkkit.sysModule.{module}.vo.{PageName}VO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * {中文名称}应用服务（编排 + 事务 + DTO/VO 映射）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class {EntityName}AppService {

    private final {EntityName}Repository {entityName}Repository;

    /** 分页查询（列表专用 VO） */
    public Page<{PageName}VO.PageVO> getPage(int page, int size, String keyword, String status, String {refEntity}Code) {
        var safePage = Math.max(page, 1);
        var safeSize = Math.min(Math.max(size, 1), 500);
        var query = {PageName}Query.of(keyword, {EntityName}.Status.getByValue(status), {refEntity}Code);
        var paged = {entityName}Repository.findPage(query, safePage, safeSize);

        var voPage = new Page<{PageName}VO.PageVO>(safePage, safeSize, paged.total());
        voPage.setRecords(paged.records().stream().map(this::toPageVO).collect(Collectors.toList()));
        return voPage;
    }

    /** 按编码获取详情（含子实体） */
    public {PageName}VO.DetailVO getDetailByCode(String code) {
        var entity = requireByCode(code);
        var vo = {PageName}VO.DetailVO.from(entity);
        vo.setStatus(entity.getStatus() != null ? entity.getStatus().getValue() : null);
        // vo.set{SubEntities}(load{SubEntities}(entity.getCode()));  // 有子实体时
        return vo;
    }

    /** 创建 */
    @Transactional(rollbackFor = Exception.class)
    public {PageName}VO.DetailVO create({PageName}DTO.SaveDTO dto) {
        var entity = dto.toEntity();
        {entityName}Repository.insert(entity);
        // save{SubEntities}(entity.getCode(), dto.get{SubEntities}());  // 有子实体时
        log.info("{中文名称}创建成功: {}", entity.getCode());
        return getDetailByCode(entity.getCode());
    }

    /** 更新（按编码，SCD2 关旧开新） */
    @Transactional(rollbackFor = Exception.class)
    public {PageName}VO.DetailVO update(String code, {PageName}DTO.SaveDTO dto) {
        var old = requireByCode(code);
        var next = old.copy();
        dto.applyTo(next);
        {entityName}Repository.update(old, next);
        // save{SubEntities}(code, dto.get{SubEntities}());  // 有子实体时（差异增删改）
        log.info("{中文名称}更新成功: {}", code);
        return getDetailByCode(code);
    }

    /** 删除（按编码，级联软删除子表） */
    @Transactional(rollbackFor = Exception.class)
    public void delete(String code) {
        var entity = requireByCode(code);
        {entityName}Repository.delete(entity);
        // delete{SubEntities}(code);  // 有子实体时级联软删除
        log.info("{中文名称}删除成功: {}", code);
    }

    /** 自身下拉选项 */
    public List<{PageName}VO.OptionVO> getOptions() {
        return {entityName}Repository.findAll().stream()
                .map(e -> new {PageName}VO.OptionVO().setValue(e.getCode()).setLabel(e.getName()))
                .collect(Collectors.toList());
    }

    /** 批量创建（导入用） */
    @Transactional(rollbackFor = Exception.class)
    public {PageName}DTO.ImportResultDTO batchCreate(List<{PageName}DTO.SaveDTO> list) {
        var result = new {PageName}DTO.ImportResultDTO();
        result.setTotal(list != null ? list.size() : 0);
        var errors = new java.util.ArrayList<{PageName}DTO.ImportErrorDTO>();
        var success = 0;
        if (list != null) {
            for (var i = 0; i < list.size(); i++) {
                try {
                    create(list.get(i));
                    success++;
                } catch (Exception e) {
                    errors.add(new {PageName}DTO.ImportErrorDTO().setRow(i + 1).setMessage(e.getMessage()));
                }
            }
        }
        result.setSuccess(success);
        result.setFailed(result.getTotal() - success);
        result.setErrors(errors);
        return result;
    }

    // ==================== 辅助方法 ====================

    private {EntityName} requireByCode(String code) {
        var entity = {entityName}Repository.findByCode(code);
        if (entity == null) {
            throw new BusinessException(404, "{中文名称}不存在");
        }
        return entity;
    }

    private {PageName}VO.PageVO toPageVO({EntityName} entity) {
        var vo = {PageName}VO.PageVO.from(entity);
        vo.setStatus(entity.getStatus() != null ? entity.getStatus().getValue() : null);
        return vo;
    }

}
```

> 对象映射一律用 MapStruct（对齐 .NET Riok.Mapperly），**禁止 `BeanUtils.copyProperties`**：
> 出参 VO 提供 `public static XxxVo from(Entity e)`，入参 DTO 提供 `toEntity()` / `applyTo(entity)`。
> `applyTo` 默认 **null 覆盖**（可清空字段），**不要**加 `NullValuePropertyMappingStrategy.IGNORE`；
> `id` / `code` / `parentCode` / `ancestors` 等用 `@Mapping(ignore = true)`；
> `status` / `sort` / 布尔 / 枚举在 `applyTo` 里手动判空保持原值（对齐 .NET `if (x.HasValue)`）。
> 完整约定见 `java-service/docs/guides/mapstruct-usage.md`。
> `Paged` 来自 `com.thinkkit.common.page.Paged`（`records` + `total`），避免领域层依赖 MyBatis-Plus 分页类型。

---


---

## 5. Controller（按页面命名）

约定：
- `@Tag` + `@SecurityRequirement(name = "bearerAuth")` + `@RestController @RequestMapping("/{path}") @RequiredArgsConstructor`
- 路由 `{aggregate}/{page}`；详情/更新/删除按 `code/{code}`
- 统一返回 `Result<T>`；分页 `Result<Page<{PageName}VO.PageVO>>`

### 授权（重要）

- principal 的 authorities 为 **null**，**禁止使用 `@PreAuthorize` / `hasAuthority`**（会全部 403）。
- 取当前用户：Controller 参数 `@AuthenticationPrincipal User user`（`com.thinkkit.sysModule.sysUser.domain.User`）。
- 管理员判定：`user.isAdmin()`；权限码校验：`roleAppService.hasPermissionByCode(user.getCode(), "system:xxx")`。
- 无权限抛 `BusinessException(403, "无权限访问")`；未登录抛 `BusinessException(401, "未授权访问，请先登录")`。
- **删除是敏感操作**：DELETE 端点必须校验 `{aggregate}:{page}:delete`，与前端删除按钮 `v-auth="'{aggregate}:{page}:delete'"` 使用同一权限码（管理员放行）。
- 参考实现：`sysModule/sysAi/application/AiPermissionGuard`（管理员放行 + 权限码校验，可复用同一写法）。

```java
@PostMapping
public Result<{PageName}VO.DetailVO> create(@RequestBody {PageName}DTO.SaveDTO dto,
                                            @AuthenticationPrincipal User user) {
    requirePermission(user, "system:xxx:create");
    return Result.success({entityName}AppService.create(dto));
}

private void requirePermission(User user, String permission) {
    if (user == null) throw new BusinessException(401, "未授权访问，请先登录");
    if (user.isAdmin()) return;
    if (!roleAppService.hasPermissionByCode(user.getCode(), permission)) {
        throw new BusinessException(403, "无权限访问");
    }
}
```

```java
package com.thinkkit.sysModule.{module}.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.common.Result;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.{module}.dto.{PageName}DTO;
import com.thinkkit.sysModule.{module}.application.{EntityName}AppService;
import com.thinkkit.sysModule.{module}.vo.{PageName}VO;
import com.thinkkit.sysModule.sysRelation.application.RoleAppService;
import com.thinkkit.sysModule.sysUser.domain.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * {中文名称}管理控制器
 */
@Tag(name = "{中文名称}管理", description = "{中文名称}管理接口")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/{path}")
@RequiredArgsConstructor
public class {PageName}Controller {

    private final {EntityName}AppService {entityName}AppService;
    private final RoleAppService roleAppService;

    /** 分页查询 */
    @Operation(summary = "分页查询{中文名称}")
    @GetMapping("/page")
    public Result<Page<{PageName}VO.PageVO>> getPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String {refEntity}Code) {
        return Result.success({entityName}AppService.getPage(page, size, keyword, status, {refEntity}Code));
    }

    /** 按编码获取详情 */
    @Operation(summary = "按编码获取{中文名称}详情")
    @GetMapping("/code/{code}")
    public Result<{PageName}VO.DetailVO> getByCode(@PathVariable String code) {
        return Result.success({entityName}AppService.getDetailByCode(code));
    }

    /** 创建 */
    @Operation(summary = "创建{中文名称}")
    @PostMapping
    public Result<{PageName}VO.DetailVO> create(@RequestBody {PageName}DTO.SaveDTO dto) {
        return Result.success({entityName}AppService.create(dto));
    }

    /** 更新（按编码） */
    @Operation(summary = "更新{中文名称}")
    @PutMapping("/code/{code}")
    public Result<{PageName}VO.DetailVO> update(@PathVariable String code, @RequestBody {PageName}DTO.SaveDTO dto) {
        return Result.success({entityName}AppService.update(code, dto));
    }

    /** 删除（软删除，按编码） */
    @Operation(summary = "删除{中文名称}")
    @DeleteMapping("/code/{code}")
    public Result<Void> delete(@PathVariable String code, @AuthenticationPrincipal User user) {
        requirePermission(user, "{aggregate}:{page}:delete");
        {entityName}AppService.delete(code);
        return Result.success();
    }

    /** 自身下拉选项 */
    @Operation(summary = "获取{中文名称}下拉选项")
    @GetMapping("/options")
    public Result<List<{PageName}VO.OptionVO>> getOptions() {
        return Result.success({entityName}AppService.getOptions());
    }

    /** 批量创建（导入用） */
    @Operation(summary = "批量创建{中文名称}")
    @PostMapping("/batch-create")
    public Result<{PageName}DTO.ImportResultDTO> batchCreate(@RequestBody List<{PageName}DTO.SaveDTO> list) {
        return Result.success({entityName}AppService.batchCreate(list));
    }

    /** 权限校验：管理员放行，其余按菜单权限码判断（principal 无 authorities，禁止 @PreAuthorize） */
    private void requirePermission(User user, String permission) {
        if (user == null) {
            throw new BusinessException(401, "未授权访问，请先登录");
        }
        if (user.isAdmin()) {
            return;
        }
        if (!roleAppService.hasPermissionByCode(user.getCode(), permission)) {
            throw new BusinessException(403, "无权限访问");
        }
    }
}
```

---

## 6. 子实体处理规范

当 MD 文档包含“子实体”章节时：

- 子实体 `VO`/`DTO` 作为主 `{PageName}VO`/`{PageName}DTO` 的**内嵌类**（保留 `VO`/`DTO` 后缀），不建独立文件
- 应用服务中生成**独立方法**（禁止内联到 `create`/`update`）；子实体持久化在 `{EntityName}RepositoryImpl` 内部完成（SCD2 同样适用），应用层不直接持有 Mapper：
  - `save{SubEntities}(String {entityName}Code, List<{SubEntity}DTO> list)`：差异增/改/删（软删除）
  - `load{SubEntities}(String {entityName}Code)`：查询子实体列表并转 VO
  - `delete{SubEntities}(String {entityName}Code)`：级联软删除
- `create`/`update` 末尾调用 `save{SubEntities}(...)`；`getDetailByCode` 调用 `load{SubEntities}(...)`；`delete` 调用 `delete{SubEntities}(...)`
- 子表通过外键列关联主表（`{parent}_code`），存 `code`，无外键约束

```java
// 以下方法位于 {EntityName}RepositoryImpl（或子实体所属聚合的 RepositoryImpl）
private void save{SubEntities}(String parentCode, List<{PageName}DTO.{SubEntity}DTO> list) {
    if (list == null) {
        return;
    }
    var existing = {subEntity}Mapper.selectList(new MPJLambdaWrapper<{SubEntity}>()
            .eq({SubEntity}::get{Parent}Code, parentCode));
    var existingMap = existing.stream().collect(Collectors.toMap({SubEntity}::getId, o -> o));
    var keepIds = new java.util.HashSet<Long>();

    for (var dto : list) {
        if (dto.getId() != null && existingMap.containsKey(dto.getId())) {
            var current = existingMap.get(dto.getId());
            var next = current.copy();
            next.setName(dto.getName());
            scd2.update(current, next);   // SCD2 关旧开新（改副本）
            keepIds.add(current.getId());
        } else {
            var entity = new {SubEntity}();
            entity.setCode(entity.generateCode());
            entity.set{Parent}Code(parentCode);
            entity.setName(dto.getName());
            {subEntity}Mapper.insert(entity);
            keepIds.add(entity.getId());
        }
    }
    // 数据库有但前端无 -> 软删除
    for (var o : existing) {
        if (!keepIds.contains(o.getId())) {
            {subEntity}Mapper.deleteById(o.getId());
        }
    }
}
```

---

## 7. 关联下拉（接口聚合原则）

Vue 页面**仅调用自身 Controller 端点**。若需关联实体下拉：
- 在被关联实体的 Controller 提供 `/{refAggregate}/{refPage}/options`
- 或在本页新增语义化端点（如 `/{path}/{refEntity}-options`），应用服务注入**关联聚合的 Repository** 进行聚合（禁止注入其他应用的 AppService、禁止跨模块 import）

```java
/** 关联{RefEntity}下拉选项（本页专用，按需授权过滤时使用） */
@Operation(summary = "获取{RefEntity}下拉选项")
@GetMapping("/{refEntity}-options")
public Result<List<{PageName}VO.{RefEntity}OptionVO>> get{RefEntity}Options() {
    return Result.success({entityName}AppService.get{RefEntity}Options());
}
```

---

## 8. 响应封装与分页

  类型   用途   结构  
 ------ ------ ------ 
  `com.thinkkit.common.Result<T>`   统一响应   `{ code, message, data }`  
  `com.baomidou.mybatisplus.extension.plugins.pagination.Page<T>`   分页   `{ records, total, size, current, pages }`  
  `com.thinkkit.exception.BusinessException`   业务异常   `new BusinessException(404, "…不存在")`  

- 序列化 `camelCase`；`LocalDateTime` 序列化为 `yyyy-MM-dd HH:mm:ss`（`JacksonConfig`）
- 布尔字段序列化为 `true/false`
- 枚举序列化为名称字符串（`IEnum` + `@JsonValue`）

---

## 9. 代码规范速查

  场景   写法  
 ------ ------ 
  变量声明   `var result = ...`  
  单表查询   `selectList(new MPJLambdaWrapper<>().eq(...))`  
  连表查询   `selectJoinList(VO.class, new MPJLambdaWrapper<>()...)`  
  连表分页   `selectJoinPage(page, VO.class, wrapper)`  
  逻辑删除   `deleted = false`（MyBatis-Plus `@TableLogic` 自动处理）  
  状态   存字符串枚举名称（`ENABLED`/`DISABLED`）  
  类注解   `@Data @Accessors(chain = true)`（Entity 另加 `@EqualsAndHashCode(callSuper = true)`）  
  业务标识   `code`；详情/更新/删除路径 `code/{code}`  
  命名   方法名 camelCase 纯 ASCII；类名 PascalCase；常量 SCREAMING_SNAKE  

> 参考项目内既有实现可读：`spring-boot` 的 `sysNotice`、`sysBusinessFile` 等模块，但**编码风格以 `rules/code-rules.md` 为准**，模板是唯一生成依据。
