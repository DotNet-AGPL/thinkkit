package com.thinkkit.sysModule.sysFile.domain;

import java.time.LocalDate;

/**
 * 文件查询条件
 */
public record SysFileQuery(String fileName, String fileType, LocalDate startDate, LocalDate endDate) {
}
