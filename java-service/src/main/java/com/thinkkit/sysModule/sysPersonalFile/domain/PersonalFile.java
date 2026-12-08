package com.thinkkit.sysModule.sysPersonalFile.domain;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.thinkkit.common.BaseEntity;
import com.thinkkit.common.Copyable;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * 个人文件实体
 */
@Data
@Accessors(chain = true)
@EqualsAndHashCode(callSuper = true)
@Schema(description = "个人文件")
@TableName(value = "personal_file", autoResultMap = true)
public class PersonalFile extends BaseEntity implements Copyable<PersonalFile> {

    /**
     * 版本化：生成同型副本（关旧开新用；MapStruct 编译期生成，运行期零反射）
     */
    @Override
    public PersonalFile copy() {
        return CopyMapper.INSTANCE.copy(this);
    }

    /**
     * 版本化克隆映射（对齐 .NET [Mapper(UseDeepCloning = true)] private static partial class CopyMapper）
     */
    @Mapper
    interface CopyMapper {

        CopyMapper INSTANCE = Mappers.getMapper(CopyMapper.class);

        PersonalFile copy(PersonalFile source);
    }


    /**
     * 文件数据（JSON 字符串，前端 GeneralFileUpload 产出）
     */
    @Schema(description = "文件数据（JSON 字符串）")
    @TableField("file_data")
    private String fileData;

    @Override
    public String generateCode() {
        return "PERSONALFILE" + super.generateCode();
    }
}
