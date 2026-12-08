package com.thinkkit.datasource;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 数据源注解集成测试
 *
 * <p>演示 @DS 注解切换数据源的用法，需要 Spring 容器支持。</p>
 *
 * <p>使用方式：</p>
 * <pre>
 * // 1. 方法级别 - 使用指定数据源
 * &#064;DS("slave_1")
 * public List&lt;User&gt; queryFromSlave() {
 *     return userMapper.selectList(null);
 * }
 *
 * // 2. 类级别 - 整个类默认使用指定数据源
 * &#064;DS("slave_2")
 * &#064;Service
 * public class ReportService {
 *     // 默认使用 slave_2
 *     public List&lt;Report&gt; list() { ... }
 *
 *     // 方法覆盖类级别
 *     &#064;DS("master")
 *     public void save(Report report) { ... }
 * }
 *
 * // 3. 动态数据源 - SPEL 表达式
 * &#064;DS("#dsName")
 * public Object dynamicQuery(String dsName) { ... }
 * </pre>
 **/
@SpringBootTest
@ActiveProfiles("test")
@Import({DataSourceAnnotationTest.TestUserService.class, DataSourceAnnotationTest.ReportService.class})
class DataSourceAnnotationTest {

    @Autowired
    private TestUserService testUserService;

    @Autowired
    private ReportService reportService;

    @BeforeEach
    void setUp() {
        DynamicDataSourceContextHolder.clear();
    }

    @AfterEach
    void tearDown() {
        DynamicDataSourceContextHolder.clear();
    }

    // ========================================
    // 测试服务类 - 演示 @DS 注解用法
    // ========================================

    /**
     * 测试用 Service - 演示 @DS 注解的各种用法
     */
    @Service
    static class TestUserService {
        @Autowired
        JdbcTemplate jdbcTemplate;

        /**
         * 使用 master 数据源
         * 演示：方法级别注解
         */
        @DS("master")
        public String useMaster() {
            return DynamicDataSourceContextHolder.peek();
        }

        /**
         * 使用 slave_1 数据源
         * 演示：方法级别注解
         */
        @DS("slave_1")
        public String useSlave1() {


            return DynamicDataSourceContextHolder.peek();
        }

        /**
         * 使用 slave_2 数据源
         * 演示：方法级别注解
         */
        @DS("slave_2")
        public String useSlave2() {
            return DynamicDataSourceContextHolder.peek();
        }

        /**
         * 无注解 - 使用默认数据源 (master)
         */
        public String useDefault() {
            return DynamicDataSourceContextHolder.peek();
        }
    }

    /**
     * 演示类级别 @DS 注解的 Service
     * 整个类默认使用 slave_1
     */
    @DS("slave_1")
    @Service
    static class ReportService {

        /**
         * 无方法注解 - 使用类级别的 slave_1
         */
        public String queryReports() {
            return DynamicDataSourceContextHolder.peek();
        }

        /**
         * 方法注解覆盖类注解 - 使用 master
         */
        @DS("master")
        public String saveReport() {
            return DynamicDataSourceContextHolder.peek();
        }

        /**
         * 方法注解覆盖类注解 - 使用 slave_2
         */
        @DS("slave_2")
        public String queryFromOtherDb() {
            return DynamicDataSourceContextHolder.peek();
        }
    }

    // ========================================
    // 测试用例
    // ========================================

    @Test
    @DisplayName("@DS 方法级别注解 - 切换到 master")
    void testMethodLevelMaster() {
        var ds = testUserService.useMaster();
        assertEquals("master", ds);
    }

    @Test
    @DisplayName("@DS 方法级别注解 - 切换到 slave_1")
    void testMethodLevelSlave1() {
        var ds = testUserService.useSlave1();
        assertEquals("slave_1", ds);
    }

    @Test
    @DisplayName("@DS 方法级别注解 - 切换到 slave_2")
    void testMethodLevelSlave2() {
        var ds = testUserService.useSlave2();
        assertEquals("slave_2", ds);
    }

    @Test
    @DisplayName("无 @DS 注解 - peek() 返回 null（框架自动使用 primary 数据源）")
    void testNoAnnotation() {
        var ds = testUserService.useDefault();
        // peek() 返回 null 是正确的，因为上下文中没有显式设置数据源名称
        // dynamic-datasource 框架会自动使用 primary 配置的数据源 (master)
        assertNull(ds);
    }

    // ========================================
    // 类级别 @DS 注解测试
    // ========================================

    @Test
    @DisplayName("类级别 @DS 注解 - 无方法注解使用类级别数据源")
    void testClassLevelDefault() {
        var ds = reportService.queryReports();
        assertEquals("slave_1", ds);
    }

    @Test
    @DisplayName("类级别 @DS 注解 - 方法注解覆盖类注解 (master)")
    void testClassLevelMethodOverrideMaster() {
        var ds = reportService.saveReport();
        assertEquals("master", ds);
    }

    @Test
    @DisplayName("类级别 @DS 注解 - 方法注解覆盖类注解 (slave_2)")
    void testClassLevelMethodOverrideSlave2() {
        var ds = reportService.queryFromOtherDb();
        assertEquals("slave_2", ds);
    }

    // ========================================
    // 实际使用示例
    // ========================================

    /**
     * 示例：读写分离 Service
     *
     * <pre>
     * &#064;Service
     * public class UserService {
     *
     *     &#064;Autowired
     *     private UserMapper userMapper;
     *
     *     // 读操作 - 使用从库
     *     &#064;DS("slave_1")
     *     public List&lt;User&gt; listUsers() {
     *         return userMapper.selectList(null);
     *     }
     *
     *     // 写操作 - 使用主库
     *     &#064;DS("master")
     *     public void saveUser(User user) {
     *         userMapper.insert(user);
     *     }
     *
     *     // 事务写操作
     *     &#064;Transactional
     *     &#064;DS("master")
     *     public void updateUserWithTransaction(User user) {
     *         userMapper.updateById(user);
     *         // 其他操作...
     *     }
     * }
     * </pre>
     */
    static class ReadWriteSeparationExample {
        // 示例代码，无需实现
    }

    /**
     * 示例：报表服务 - 类级别注解
     *
     * <pre>
     * &#064;DS("slave_2")  // 默认使用 slave_2（报表专用库）
     * &#064;Service
     * public class ReportService {
     *
     *     &#064;Autowired
     *     private ReportMapper reportMapper;
     *
     *     // 默认使用 slave_2
     *     public List&lt;Report&gt; listReports() {
     *         return reportMapper.selectList(null);
     *     }
     *
     *     // 覆盖使用 master
     *     &#064;DS("master")
     *     public void saveReport(Report report) {
     *         reportMapper.insert(report);
     *     }
     *
     *     // 覆盖使用 slave_1
     *     &#064;DS("slave_1")
     *     public Report queryFromMainDb(Long id) {
     *         return reportMapper.selectById(id);
     *     }
     * }
     * </pre>
     */
    static class ClassLevelAnnotationExample {
        // 示例代码，无需实现
    }

    /**
     * 示例：动态数据源 - SPEL 表达式
     *
     * <pre>
     * &#064;Service
     * public class DynamicDataSourceService {
     *
     *     // 根据参数动态选择数据源
     *     &#064;DS("#dsName")
     *     public Object queryByDs(String dsName, Long id) {
     *         return someMapper.selectById(id);
     *     }
     *
     *     // 根据请求头动态选择数据源
     *     &#064;DS("#header.tenantDs")
     *     public Object queryByTenantHeader() {
     *         return someMapper.selectList(null);
     *     }
     *
     *     // 根据对象属性动态选择数据源
     *     &#064;DS("#user.tenantDs")
     *     public void saveUser(User user) {
     *         userMapper.insert(user);
     *     }
     * }
     * </pre>
     */
    static class DynamicDataSourceExample {
        // 示例代码，无需实现
    }

    /**
     * 示例：结合事务使用
     *
     * <pre>
     * &#064;Service
     * public class OrderService {
     *
     *     &#064;Autowired
     *     private OrderMapper orderMapper;
     *     &#064;Autowired
     *     private InventoryMapper inventoryMapper;
     *
     *     // 事务 + 数据源注解
     *     // 注意：@DS 应该放在 @Transactional 外面或同一层级
     *     &#064;Transactional
     *     &#064;DS("master")
     *     public void createOrder(Order order) {
     *         orderMapper.insert(order);
     *         inventoryMapper.decreaseStock(order.getProductId(), order.getQuantity());
     *     }
     *
     *     // 只读事务 + 从库
     *     &#064;Transactional(readOnly = true)
     *     &#064;DS("slave_1")
     *     public Order getOrder(Long id) {
     *         return orderMapper.selectById(id);
     *     }
     * }
     * </pre>
     */
    static class TransactionExample {
        // 示例代码，无需实现
    }
}
