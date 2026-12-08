package com.thinkkit.datasource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 数据源切换工具类测试
 *
 * <p>独立测试，不依赖 Spring 容器，使用模拟的数据源上下文。</p>
 *
 * <p>演示用法：</p>
 * <pre>
 * // 1. 无返回值切换
 * DataSourceHelper.execute("slave_1", () -> {
 *     // 使用 slave_1 数据源执行操作
 *     userMapper.selectList(null);
 * });
 *
 * // 2. 有返回值切换
 * List&lt;User&gt; users = DataSourceHelper.execute("slave_1", () -> {
 *     return userMapper.selectList(null);
 * });
 *
 * // 3. 嵌套切换
 * DataSourceHelper.execute("slave_1", () -> {
 *     // slave_1
 *     DataSourceHelper.execute("slave_2", () -> {
 *         // slave_2
 *     });
 *     // 恢复 slave_1
 * });
 * </pre>
 **/
class DataSourceHelperTest {

    /**
     * 模拟数据源上下文持有者
     * <p>实际使用时由 dynamic-datasource 提供 DynamicDataSourceContextHolder</p>
     */
    static class MockDataSourceContextHolder {
        private static final ThreadLocal<String> CURRENT_DS = new ThreadLocal<>();

        public static void push(String ds) {
            CURRENT_DS.set(ds);
        }

        public static String peek() {
            return CURRENT_DS.get();
        }

        public static void poll() {
            CURRENT_DS.remove();
        }

        public static void clear() {
            CURRENT_DS.remove();
        }
    }

    /**
     * 测试用 DataSourceHelper
     * <p>使用模拟的上下文持有者</p>
     */
    static class TestDataSourceHelper {

        public static void execute(String ds, Runnable action) {
            var previousDs = push(ds);
            try {
                action.run();
            } finally {
                restore(previousDs);
            }
        }

        public static <T> T execute(String ds, java.util.function.Supplier<T> action) {
            var previousDs = push(ds);
            try {
                return action.get();
            } finally {
                restore(previousDs);
            }
        }

        public static String push(String ds) {
            var previousDs = MockDataSourceContextHolder.peek();
            MockDataSourceContextHolder.push(ds);
            return previousDs;
        }

        public static void restore(String previousDs) {
            MockDataSourceContextHolder.poll();
            if (previousDs != null) {
                MockDataSourceContextHolder.push(previousDs);
            }
        }

        public static String getCurrentDs() {
            return MockDataSourceContextHolder.peek();
        }

        public static void clear() {
            MockDataSourceContextHolder.clear();
        }

        public static boolean hasDataSource() {
            return MockDataSourceContextHolder.peek() != null;
        }
    }

    @BeforeEach
    void setUp() {
        MockDataSourceContextHolder.clear();
    }

    @AfterEach
    void tearDown() {
        MockDataSourceContextHolder.clear();
    }

    // ========================================
    // 基础切换测试
    // ========================================

    @Nested
    @DisplayName("基础数据源切换")
    class BasicSwitchTest {

        @Test
        @DisplayName("execute Runnable - 切换数据源执行操作")
        void testExecuteRunnable() {
            // 主线程默认无数据源
            assertNull(TestDataSourceHelper.getCurrentDs());

            // 切换到 slave_1 执行操作
            var counter = new AtomicInteger(0);
            TestDataSourceHelper.execute("slave_1", () -> {
                // 在 lambda 内部应该看到 slave_1
                assertEquals("slave_1", TestDataSourceHelper.getCurrentDs());
                counter.incrementAndGet();
            });

            // 验证操作执行了
            assertEquals(1, counter.get());
            // 执行完毕后恢复原状态
            assertNull(TestDataSourceHelper.getCurrentDs());
        }

        @Test
        @DisplayName("execute Supplier - 切换数据源并返回结果")
        void testExecuteSupplier() {
            // 切换并返回结果
            String result = TestDataSourceHelper.execute("slave_2", () -> {
                return "当前数据源: " + TestDataSourceHelper.getCurrentDs();
            });

            assertEquals("当前数据源: slave_2", result);
            assertNull(TestDataSourceHelper.getCurrentDs());
        }

        @Test
        @DisplayName("手动 push/restore")
        void testManualPushRestore() {
            // 手动 push
            String previous = TestDataSourceHelper.push("master");
            assertNull(previous);
            assertEquals("master", TestDataSourceHelper.getCurrentDs());

            // 手动 restore
            TestDataSourceHelper.restore(previous);
            assertNull(TestDataSourceHelper.getCurrentDs());
        }
    }

    // ========================================
    // 嵌套切换测试
    // ========================================

    @Nested
    @DisplayName("嵌套数据源切换")
    class NestedSwitchTest {

        @Test
        @DisplayName("两层嵌套 - 正确恢复各层数据源")
        void testTwoLevelNesting() {
            TestDataSourceHelper.execute("slave_1", () -> {
                // 第一层：slave_1
                assertEquals("slave_1", TestDataSourceHelper.getCurrentDs());

                TestDataSourceHelper.execute("slave_2", () -> {
                    // 第二层：slave_2
                    assertEquals("slave_2", TestDataSourceHelper.getCurrentDs());
                });

                // 恢复第一层：slave_1
                assertEquals("slave_1", TestDataSourceHelper.getCurrentDs());
            });

            // 全部恢复
            assertNull(TestDataSourceHelper.getCurrentDs());
        }

        @Test
        @DisplayName("三层嵌套 - 正确恢复各层数据源")
        void testThreeLevelNesting() {
            TestDataSourceHelper.execute("master", () -> {
                assertEquals("master", TestDataSourceHelper.getCurrentDs());

                TestDataSourceHelper.execute("slave_1", () -> {
                    assertEquals("slave_1", TestDataSourceHelper.getCurrentDs());

                    TestDataSourceHelper.execute("slave_2", () -> {
                        assertEquals("slave_2", TestDataSourceHelper.getCurrentDs());
                    });

                    assertEquals("slave_1", TestDataSourceHelper.getCurrentDs());
                });

                assertEquals("master", TestDataSourceHelper.getCurrentDs());
            });

            assertNull(TestDataSourceHelper.getCurrentDs());
        }

        @Test
        @DisplayName("嵌套切换中异常 - 仍然正确恢复")
        void testExceptionInNestedSwitch() {
            assertThrows(RuntimeException.class, () -> {
                TestDataSourceHelper.execute("slave_1", () -> {
                    assertEquals("slave_1", TestDataSourceHelper.getCurrentDs());

                    TestDataSourceHelper.execute("slave_2", () -> {
                        throw new RuntimeException("测试异常");
                    });
                });
            });

            // 异常后仍然正确清理
            assertNull(TestDataSourceHelper.getCurrentDs());
        }
    }

    // ========================================
    // 多线程测试
    // ========================================

    @Nested
    @DisplayName("多线程场景")
    class MultiThreadTest {

        @Test
        @DisplayName("各线程独立的数据源 - 互不干扰")
        void testIndependentThreadDataSources() throws Exception {
            int threadCount = 5;
            var executor = Executors.newFixedThreadPool(threadCount);
            var startLatch = new CountDownLatch(1);
            var endLatch = new CountDownLatch(threadCount);
            var results = new HashMap<String, String>();

            for (int i = 0; i < threadCount; i++) {
                final String dsName = "ds_" + i;
                executor.submit(() -> {
                    try {
                        startLatch.await();
                        TestDataSourceHelper.execute(dsName, () -> {
                            // 模拟工作
                            try {
                                Thread.sleep(50);
                            } catch (InterruptedException e) {
                                Thread.currentThread().interrupt();
                            }
                            synchronized (results) {
                                results.put(dsName, TestDataSourceHelper.getCurrentDs());
                            }
                        });
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        endLatch.countDown();
                    }
                });
            }

            startLatch.countDown();
            assertTrue(endLatch.await(10, TimeUnit.SECONDS));
            executor.shutdown();

            // 验证每个线程看到自己的数据源
            assertEquals(threadCount, results.size());
            for (int i = 0; i < threadCount; i++) {
                assertEquals("ds_" + i, results.get("ds_" + i));
            }
        }

        @Test
        @DisplayName("主线程数据源不影响子线程")
        void testMainThreadDoesNotAffectChild() throws Exception {
            // 主线程设置数据源
            TestDataSourceHelper.push("master");

            var executor = Executors.newSingleThreadExecutor();
            var childDs = new AtomicReference<String>();

            var latch = new CountDownLatch(1);
            executor.submit(() -> {
                childDs.set(TestDataSourceHelper.getCurrentDs());
                latch.countDown();
            });

            assertTrue(latch.await(5, TimeUnit.SECONDS));
            executor.shutdown();

            // 子线程不应该看到主线程的数据源（因为使用普通 ThreadLocal）
            assertNull(childDs.get());
            // 主线程仍然保持
            assertEquals("master", TestDataSourceHelper.getCurrentDs());
        }
    }

    // ========================================
    // 边界情况测试
    // ========================================

    @Nested
    @DisplayName("边界情况")
    class EdgeCaseTest {

        @Test
        @DisplayName("hasDataSource 判断")
        void testHasDataSource() {
            assertFalse(TestDataSourceHelper.hasDataSource());

            TestDataSourceHelper.push("master");
            assertTrue(TestDataSourceHelper.hasDataSource());

            TestDataSourceHelper.clear();
            assertFalse(TestDataSourceHelper.hasDataSource());
        }

        @Test
        @DisplayName("clear 后重新设置")
        void testClearAndReset() {
            TestDataSourceHelper.push("slave_1");
            assertEquals("slave_1", TestDataSourceHelper.getCurrentDs());

            TestDataSourceHelper.clear();
            assertNull(TestDataSourceHelper.getCurrentDs());

            TestDataSourceHelper.push("slave_2");
            assertEquals("slave_2", TestDataSourceHelper.getCurrentDs());
        }

        @Test
        @DisplayName("空数据源名称")
        void testEmptyDataSourceName() {
            TestDataSourceHelper.execute("", () -> {
                assertEquals("", TestDataSourceHelper.getCurrentDs());
            });
            assertNull(TestDataSourceHelper.getCurrentDs());
        }
    }

    // ========================================
    // 实际使用示例
    // ========================================

    @Nested
    @DisplayName("实际使用示例")
    class UsageExampleTest {

        @Test
        @DisplayName("示例：读写分离场景")
        void testReadWriteSeparation() {
            // 模拟 Service 层的读写分离

            // 写操作 - 使用主库
            TestDataSourceHelper.execute("master", () -> {
                System.out.println("[写操作] 使用数据源: " + TestDataSourceHelper.getCurrentDs());
                // userMapper.insert(user);
                assertEquals("master", TestDataSourceHelper.getCurrentDs());
            });

            // 读操作 - 使用从库
            TestDataSourceHelper.execute("slave_1", () -> {
                System.out.println("[读操作] 使用数据源: " + TestDataSourceHelper.getCurrentDs());
                // userMapper.selectList(null);
                assertEquals("slave_1", TestDataSourceHelper.getCurrentDs());
            });

            // 复杂查询 - 使用另一个从库
            TestDataSourceHelper.execute("slave_2", () -> {
                System.out.println("[复杂查询] 使用数据源: " + TestDataSourceHelper.getCurrentDs());
                // reportMapper.complexQuery();
                assertEquals("slave_2", TestDataSourceHelper.getCurrentDs());
            });
        }

        @Test
        @DisplayName("示例：跨数据源数据同步")
        void testCrossDataSourceSync() {
            // 从 slave_2 读取数据
            String dataFromSlave2 = TestDataSourceHelper.execute("slave_2", () -> {
                System.out.println("[源数据库] 读取数据: " + TestDataSourceHelper.getCurrentDs());
                return "data_from_pg";
            });

            // 写入 master
            TestDataSourceHelper.execute("master", () -> {
                System.out.println("[目标数据库] 写入数据: " + TestDataSourceHelper.getCurrentDs());
                System.out.println("写入内容: " + dataFromSlave2);
                assertEquals("master", TestDataSourceHelper.getCurrentDs());
            });

            assertNull(TestDataSourceHelper.getCurrentDs());
        }

        @Test
        @DisplayName("示例：多数据源事务场景（单数据源事务）")
        void testSingleDataSourceTransaction() {
            // 在 master 上执行事务操作
            TestDataSourceHelper.execute("master", () -> {
                System.out.println("[事务开始] 数据源: " + TestDataSourceHelper.getCurrentDs());

                // 模拟事务内多个操作
                TestDataSourceHelper.execute("master", () -> {
                    // 嵌套但同一数据源
                    System.out.println("[事务操作1] 插入订单");
                });

                TestDataSourceHelper.execute("master", () -> {
                    System.out.println("[事务操作2] 更新库存");
                });

                System.out.println("[事务提交]");

                // 始终在 master 上
                assertEquals("master", TestDataSourceHelper.getCurrentDs());
            });
        }
    }
}
