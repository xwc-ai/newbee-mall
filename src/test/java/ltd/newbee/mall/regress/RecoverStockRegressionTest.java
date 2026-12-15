package ltd.newbee.mall.regress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import ltd.newbee.mall.common.ServiceResultEnum;

/** 台账#13：回补库存 CASE 单语句 + 合并增量 + 按行数判定。四组：下架单商品/多商品含下架/批量合并/不存在商品整单回滚。 */
class RecoverStockRegressionTest extends RegressionSupport {

    @Test
    void 单商品已下架_取消订单仍回补成功() throws Exception {
        int before = stock(G1);
        Long oid = null;
        try {
            exec("update tb_newbee_mall_goods_info set goods_sell_status=1 where goods_id=" + G1);
            oid = mkOrder("R1", new long[][]{{G1, 3}});
            assertEquals(ServiceResultEnum.SUCCESS.getResult(), orderService.closeOrder(new Long[]{oid}));
            assertEquals(before + 3, stock(G1));
            assertEquals(-3, orderStatus(oid));
        } finally {
            if (oid != null) cleanupOrders(oid);
            exec("update tb_newbee_mall_goods_info set goods_sell_status=0 where goods_id=" + G1);
            exec("update tb_newbee_mall_goods_info set stock_num=" + before + " where goods_id=" + G1);
        }
    }

    @Test
    void 多商品含一件下架_各加各的数() throws Exception {
        int b1 = stock(G1), b2 = stock(G2);
        Long oid = null;
        try {
            exec("update tb_newbee_mall_goods_info set goods_sell_status=1 where goods_id=" + G1);
            oid = mkOrder("R2", new long[][]{{G1, 2}, {G2, 4}});
            assertEquals(ServiceResultEnum.SUCCESS.getResult(), orderService.closeOrder(new Long[]{oid}));
            assertEquals(b1 + 2, stock(G1));
            assertEquals(b2 + 4, stock(G2));
        } finally {
            if (oid != null) cleanupOrders(oid);
            exec("update tb_newbee_mall_goods_info set goods_sell_status=0 where goods_id=" + G1);
            exec("update tb_newbee_mall_goods_info set stock_num=" + b1 + " where goods_id=" + G1);
            exec("update tb_newbee_mall_goods_info set stock_num=" + b2 + " where goods_id=" + G2);
        }
    }

    @Test
    void 批量关两单含同一商品_增量合并只加一次总和() throws Exception {
        int b1 = stock(G1), b2 = stock(G2);
        Long o1 = mkOrder("R3a", new long[][]{{G1, 3}});
        Long o2 = mkOrder("R3b", new long[][]{{G1, 5}, {G2, 1}});
        try {
            assertEquals(ServiceResultEnum.SUCCESS.getResult(), orderService.closeOrder(new Long[]{o1, o2}));
            assertEquals(b1 + 8, stock(G1));
            assertEquals(b2 + 1, stock(G2));
        } finally {
            cleanupOrders(o1, o2);
            exec("update tb_newbee_mall_goods_info set stock_num=" + b1 + " where goods_id=" + G1);
            exec("update tb_newbee_mall_goods_info set stock_num=" + b2 + " where goods_id=" + G2);
        }
    }

    @Test
    void 订单项含不存在商品_抛异常且库存与订单状态整体回滚() throws Exception {
        int b1 = stock(G1);
        Long oid = mkOrder("R4", new long[][]{{G1, 2}, {99999999L, 1}});
        try {
            Exception ex = assertThrows(Exception.class, () -> orderService.closeOrder(new Long[]{oid}));
            assertTrue(ex.getMessage().contains(ServiceResultEnum.CLOSE_ORDER_ERROR.getResult()));
            assertEquals(b1, stock(G1));
            assertEquals(0, orderStatus(oid));
        } finally {
            cleanupOrders(oid);
            exec("update tb_newbee_mall_goods_info set stock_num=" + b1 + " where goods_id=" + G1);
        }
    }
}