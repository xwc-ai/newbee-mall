package ltd.newbee.mall.regress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import ltd.newbee.mall.common.ServiceResultEnum;
import ltd.newbee.mall.controller.vo.NewBeeMallShoppingCartItemVO;
import ltd.newbee.mall.controller.vo.NewBeeMallUserVO;
import ltd.newbee.mall.entity.NewBeeMallOrder;

/** 台账#15：下单扣库存 CASE 单语句 + 合并数量 + 按行数判定。五组对齐 2026-12-07 手工验证。 */
class StockDeductRegressionTest extends RegressionSupport {

    private NewBeeMallUserVO user() {
        NewBeeMallUserVO u = new NewBeeMallUserVO();
        u.setUserId(1L);
        u.setAddress("regress");
        return u;
    }

    /** 跑一组：设库存->建购物项->saveOrder->断言->清理订单/购物项->还原库存。返回订单号或 null(抛异常)。 */
    private String group(int stockG1, long[][] items, boolean expectSuccess, Integer expectD1, Integer expectD2) throws Exception {
        int s1 = stock(G1), s2 = stock(G2);
        long sell1 = queryLong("select goods_sell_status from tb_newbee_mall_goods_info where goods_id=" + G1);
        long sell2 = queryLong("select goods_sell_status from tb_newbee_mall_goods_info where goods_id=" + G2);
        exec("update tb_newbee_mall_goods_info set stock_num=" + stockG1 + ", goods_sell_status=0 where goods_id=" + G1);
        exec("update tb_newbee_mall_goods_info set goods_sell_status=0 where goods_id=" + G2);
        List<Long> cartIds = new ArrayList<>();
        List<NewBeeMallShoppingCartItemVO> vos = new ArrayList<>();
        for (long[] it : items) {
            long cid = cartItem(it[0], (int) it[1]);
            cartIds.add(cid);
            vos.add(vo(cid, it[0], (int) it[1]));
        }
        String orderNo = null;
        Exception thrown = null;
        try {
            if (expectSuccess) {
                orderNo = orderService.saveOrder(user(), vos);
                assertNotNull(orderNo);
            } else {
                thrown = assertThrows(Exception.class, () -> orderService.saveOrder(user(), vos));
                assertTrue(thrown.getMessage().contains(ServiceResultEnum.SHOPPING_ITEM_COUNT_ERROR.getResult()));
            }
            if (expectD1 != null) assertEquals(stockG1 + expectD1, stock(G1));
            if (expectD2 != null) assertEquals(s2 + expectD2, stock(G2));
            if (!expectSuccess) {
                assertEquals(stockG1, stock(G1));
                assertEquals(s2, stock(G2));
            }
        } finally {
            if (orderNo != null) {
                NewBeeMallOrder o = orderMapper.selectByOrderNo(orderNo);
                if (o != null) cleanupOrders(o.getOrderId());
            }
            for (Long cid : cartIds) {
                exec("delete from tb_newbee_mall_shopping_cart_item where cart_item_id=" + cid);
            }
            exec("update tb_newbee_mall_goods_info set stock_num=" + s1 + ", goods_sell_status=" + sell1 + " where goods_id=" + G1);
            exec("update tb_newbee_mall_goods_info set stock_num=" + s2 + ", goods_sell_status=" + sell2 + " where goods_id=" + G2);
        }
        return orderNo;
    }

    @Test
    void 单商品_扣对应数量() throws Exception {
        group(999, new long[][]{{G1, 2}}, true, -2, 0);
    }

    @Test
    void 两商品_各扣各的数() throws Exception {
        group(999, new long[][]{{G1, 2}, {G2, 1}}, true, -2, -1);
    }

    @Test
    void 库存不足_预检拦截不发UPDATE() throws Exception {
        group(1, new long[][]{{G1, 2}, {G2, 1}}, false, null, null);
    }

    @Test
    void 同商品两购物项合并后超库存_UPDATE层拦截整单回滚() throws Exception {
        group(3, new long[][]{{G1, 2}, {G2, 1}, {G1, 2}}, false, null, null);
    }

    @Test
    void 同商品两购物项库存够_扣两条之和() throws Exception {
        group(999, new long[][]{{G1, 1}, {G1, 2}}, true, -3, 0);
    }
}