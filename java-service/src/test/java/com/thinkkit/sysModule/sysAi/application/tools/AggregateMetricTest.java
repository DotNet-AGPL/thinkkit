package com.thinkkit.sysModule.sysAi.application.tools;

import com.thinkkit.sysModule.sysOperation.domain.OperationLog;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("AI 聚合 sum 指标（只认显式登记字段）")
class AggregateMetricTest {

    /** 测试用聚合：不触库，只验证指标计算契约 */
    private static final class TestAggregate extends AggregateQueryBase<OperationLog> {

        TestAggregate() {
            super(null);
        }

        @Override
        public String name() {
            return "operation_log";
        }

        @Override
        public String description() {
            return "测试聚合";
        }

        @Override
        protected Map<String, Function<OperationLog, Object>> projectors() {
            return Map.of();
        }

        @Override
        protected List<String> defaultFields() {
            return List.of("responseCode");
        }

        @Override
        protected Map<String, Function<OperationLog, ? extends Number>> metricFields() {
            var map = new LinkedHashMap<String, Function<OperationLog, ? extends Number>>();
            map.put("responseCode", OperationLog::getResponseCode);
            return map;
        }
    }

    @Test
    @DisplayName("sum 使用显式登记的指标字段")
    void sumUsesRegisteredMetricFields() {
        var aggregate = new TestAggregate();
        var rows = List.of(log(200), log(500));

        var metrics = aggregate.buildMetrics(rows, List.of("count", "sum:responseCode"));

        assertEquals(2, metrics.get("count"));
        assertEquals(700.0, metrics.get("sum:responseCode"));
    }

    @Test
    @DisplayName("未登记字段求和报 UNSUPPORTED_METRIC 并给出可用清单")
    void unregisteredFieldThrowsWithHint() {
        var aggregate = new TestAggregate();

        var ex = assertThrows(QueryValidationException.class,
                () -> aggregate.buildMetrics(List.of(log(200)), List.of("sum:sort")));

        assertEquals("UNSUPPORTED_METRIC", ex.code());
        assertTrue(ex.hint().contains("responseCode"), ex.hint());
    }

    private static OperationLog log(int responseCode) {
        return new OperationLog().setResponseCode(responseCode);
    }
}
