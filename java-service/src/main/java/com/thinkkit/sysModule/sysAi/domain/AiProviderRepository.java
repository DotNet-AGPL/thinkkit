package com.thinkkit.sysModule.sysAi.domain;

import java.util.List;

/**
 * AI 模型通道仓储（领域接口）
 */
public interface AiProviderRepository {

    /** 全部当前版本通道（含停用） */
    List<AiProvider> findAllCurrent();

    /** 按编码取当前版本 */
    AiProvider findByCode(String code);

    /** 新增 */
    void insert(AiProvider provider);

    /** 版本化更新（关旧开新） */
    void update(AiProvider old, AiProvider next);
}
