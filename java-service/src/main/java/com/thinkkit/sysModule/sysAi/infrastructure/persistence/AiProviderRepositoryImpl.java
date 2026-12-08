package com.thinkkit.sysModule.sysAi.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysAi.domain.AiProvider;
import com.thinkkit.sysModule.sysAi.domain.AiProviderRepository;
import com.thinkkit.sysModule.sysAi.infrastructure.mapper.AiProviderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * AI 模型通道仓储实现
 */
@Repository
@RequiredArgsConstructor
public class AiProviderRepositoryImpl implements AiProviderRepository {

    private final AiProviderMapper mapper;
    private final Scd2Template scd2;

    @Override
    public List<AiProvider> findAllCurrent() {
        var wrapper = new MPJLambdaWrapper<AiProvider>()
                .eq(AiProvider::getDeleted, false)
                .orderByAsc(AiProvider::getCode);
        return mapper.selectList(wrapper);
    }

    @Override
    public AiProvider findByCode(String code) {
        var wrapper = new LambdaQueryWrapper<AiProvider>()
                .eq(AiProvider::getCode, code)
                .eq(AiProvider::getDeleted, false);
        return mapper.selectOne(wrapper);
    }

    @Override
    public void insert(AiProvider provider) {
        if (provider.getCode() == null || provider.getCode().isEmpty()) {
            provider.setCode(provider.generateCode());
        }
        mapper.insert(provider);
    }

    @Override
    public void update(AiProvider old, AiProvider next) {
        scd2.update(old, next);
    }
}
