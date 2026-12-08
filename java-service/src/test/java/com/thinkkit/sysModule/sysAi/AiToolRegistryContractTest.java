package com.thinkkit.sysModule.sysAi;

import com.thinkkit.sysModule.sysAi.application.AiToolRegistry;
import com.thinkkit.sysModule.sysAi.config.AiProperties;
import com.thinkkit.sysModule.sysMenu.infrastructure.mapper.MenuMapper;
import com.thinkkit.sysModule.sysNotice.infrastructure.mapper.NoticeMapper;
import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.OperationLogMapper;
import com.thinkkit.sysModule.sysOperation.infrastructure.mapper.UserLoginHistoryMapper;
import com.thinkkit.sysModule.sysRole.infrastructure.mapper.RoleMapper;
import com.thinkkit.sysModule.sysUser.infrastructure.mapper.UserMapper;
import dev.langchain4j.agent.tool.ToolSpecification;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AI 工具面契约")
class AiToolRegistryContractTest {

    private static AiToolRegistry newRegistry() {
        // 工具构造只用到 Mapper 引用，不需要真实数据库连接
        var properties = new AiProperties();
        return new AiToolRegistry(properties,
                proxy(NoticeMapper.class),
                proxy(UserMapper.class),
                proxy(UserLoginHistoryMapper.class),
                proxy(OperationLogMapper.class),
                proxy(RoleMapper.class),
                proxy(MenuMapper.class));
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (p, m, a) -> null);
    }

    @Test
    @DisplayName("常驻工具固定为 search_tools + query_aggregate")
    void builtToolsMatchAudit() {
        List<ToolSpecification> tools = newRegistry().buildTools();

        assertEquals(2, tools.size());
        assertEquals("search_tools", tools.get(0).name());
        assertEquals("query_aggregate", tools.get(1).name());
        AiToolRegistry.verify(tools);
    }

    @Test
    @DisplayName("历史查询语义标注为不含已删除")
    void historyScopeMentionsDeletedExcluded() {
        var description = newRegistry().buildTools().get(1).description();

        assertTrue(description.contains("全部历史版本，不含已删除"));
        assertTrue(description.contains("scope=all / asOf 返回的版本不含已逻辑删除的记录"));
        assertFalse(description.contains("全部版本）"));
    }

    @Test
    @DisplayName("聚合清单为 7 个系统域")
    void catalogHasSevenAggregates() {
        var registry = newRegistry();

        assertEquals("notice、user、login_history、online_user、operation_log、role、menu", registry.catalog());
        assertEquals(7, registry.describe().size());
    }
}
