package ltd.newbee.mall.regress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;

import ltd.newbee.mall.common.ServiceResultEnum;

/** 台账#14：并发关同一单只能回补一次。两线程 CountDownLatch 对齐同时 closeOrder，跑 4 轮。 */
class CloseOrderRaceRegressionTest extends RegressionSupport {

    private String call(Long oid) {
        try {
            return orderService.closeOrder(new Long[]{oid});
        } catch (Exception e) {
            return "EX " + e.getMessage();
        }
    }

    @Test
    void 两线程并发关同一单_库存只加一次且一胜一败() throws Exception {
        int attempts = 4;
        List<Long> orders = new ArrayList<>();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            for (int i = 1; i <= attempts; i++) {
                Long oid = mkOrder("RACE" + i, new long[][]{{G1, 3}});
                orders.add(oid);
                int before = stock(G1);
                CountDownLatch go = new CountDownLatch(1);
                Future<String> f1 = pool.submit(() -> { go.await(); return call(oid); });
                Future<String> f2 = pool.submit(() -> { go.await(); return call(oid); });
                go.countDown();
                String r1 = f1.get(), r2 = f2.get();
                assertEquals(before + 3, stock(G1), "第" + i + "轮库存应只+3");
                boolean oneWin = (ServiceResultEnum.SUCCESS.getResult().equals(r1) && ServiceResultEnum.DB_ERROR.getResult().equals(r2))
                        || (ServiceResultEnum.SUCCESS.getResult().equals(r2) && ServiceResultEnum.DB_ERROR.getResult().equals(r1));
                assertTrue(oneWin, "第" + i + "轮应一胜一败: " + r1 + " / " + r2);
            }
        } finally {
            pool.shutdown();
            cleanupOrders(orders.toArray(new Long[0]));
        }
    }
}