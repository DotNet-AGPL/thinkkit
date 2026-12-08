package com.thinkkit.sysModule.sysAi.infrastructure.mapper;

import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysAi.domain.AiProvider;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 模型通道 Mapper
 */
@Mapper
public interface AiProviderMapper extends MPJBaseMapper<AiProvider> {
}
