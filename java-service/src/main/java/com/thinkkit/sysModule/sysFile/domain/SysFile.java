package com.thinkkit.sysModule.sysFile.domain;

import cn.hutool.json.JSONUtil;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import com.thinkkit.util.MybatisPlusUtils;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.apache.commons.lang3.StringUtils;

import java.util.List;
import java.util.ArrayList;
import java.util.function.Function;

/**
 * 系统文件实体类
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "系统文件")
@TableName(value = "sys_file", autoResultMap = true)
public class SysFile extends BaseEntity implements Copyable<SysFile> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public SysFile copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        SysFile copy(SysFile source);
    }


    @Schema(description = "文件名称")
    @TableField("file_name")
    private String fileName;

    @Schema(description = "文件路径")
    @TableField("file_path")
    private String filePath;

    @Schema(description = "文件大小(字节)")
    @TableField("file_size")
    private Long fileSize;

    @Schema(description = "文件类型")
    @TableField("file_type")
    private String fileType;

    @Schema(description = "原始文件名")
    @TableField("original_file_name")
    private String originalFileName;

    @Schema(description = "文件扩展名")
    @TableField("file_extension")
    private String fileExtension;

    @Schema(description = "文件MD5")
    @TableField("file_md5")
    private String fileMd5;

    @Schema(description = "存储方式")
    @TableField("storage_type")
    private String storageType;

    @Schema(description = "下载次数")
    @TableField("download_count")
    private Integer downloadCount;

    // ========== 静态方法 ==========

    public static String getTableField(Function<SysFile, ?> fieldGetter) {
        return MybatisPlusUtils.getTableField(SysFile.class, fieldGetter);
    }

    @Override
    public String generateCode() {
        return "FILE" + super.generateCode();
    }

    /**
     * 解析文件项
     * @param value 文件
     * @return 文件项
     */
    public static List<FileItem> ParseJsonArray(String value) {
        if(StringUtils.isBlank(value)) {
            return new ArrayList<>(0);
        }

        return JSONUtil.parseArray(value).stream().map(m-> JSONUtil.parseObj(m).toBean(FileItem.class)).toList();
    }

    /**
     * 生成文件项
     * @param values 文件集
     * @return 文件
     */
    public static String ToJsonArray(List<FileItem> values) {
        if(values == null || values.isEmpty()) {
            return "[]";
        }

        return JSONUtil.toJsonStr(values);
    }

    /**
     * 文件项格式
     */
    public static class FileItem {
        @Schema(description = "编码")
        private String code;

        @Schema(description = "名称")
        private String name;

        @Schema(description = "路径")
        private String url;

        @Schema(description = "大小")
        private Long size;
    }
}
