package com.thinkkit.sysModule.sysFile.vo;

import com.thinkkit.sysModule.sysFile.domain.SysFile;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import org.mapstruct.factory.Mappers;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 文件信息VO
 */
@Data
@Accessors(chain = true)
@Schema(description = "文件信息")
public class SysFileVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 文件ID
     */
    @Schema(description = "文件ID")
    private Long id;

    /**
     * 文件编码
     */
    @Schema(description = "文件编码")
    private String code;

    /**
     * 文件名称
     */
    @Schema(description = "文件名称")
    private String name;

    /**
     * 文件路径URL
     */
    @Schema(description = "文件路径URL")
    private String url;

    /**
     * 文件大小
     */
    @Schema(description = "文件大小(字节)")
    private Long size;

    /**
     * 文件大小显示
     */
    @Schema(description = "文件大小(格式化显示)")
    private String fileSizeDisplay;

    /**
     * 文件类型
     */
    @Schema(description = "文件类型")
    private String fileType;

    /**
     * MIME类型
     */
    @Schema(description = "MIME类型")
    private String mimeType;

    /**
     * 创建时间
     */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    /**
     * 实体 → 文件 VO（名称/链接/大小展示等由业务回填）
     */
    public static SysFileVo from(SysFile entity) {
        return Mapper.INSTANCE.from(entity);
    }

    @org.mapstruct.Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
    interface Mapper {

        Mapper INSTANCE = Mappers.getMapper(Mapper.class);

        @Mapping(target = "name", ignore = true)
        @Mapping(target = "url", ignore = true)
        @Mapping(target = "size", ignore = true)
        @Mapping(target = "fileSizeDisplay", ignore = true)
        @Mapping(target = "fileType", ignore = true)
        @Mapping(target = "mimeType", ignore = true)
        SysFileVo from(SysFile entity);
    }
}
