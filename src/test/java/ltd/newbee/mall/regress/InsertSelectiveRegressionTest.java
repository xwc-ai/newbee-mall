package ltd.newbee.mall.regress;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import ltd.newbee.mall.entity.NewBeeMallGoods;

/** 台账#16：insertSelective 值块 goodsCategoryId 的 test 条件误写为 goodsIntro。部分字段插入必须成功且落库默认值正确。 */
class InsertSelectiveRegressionTest extends RegressionSupport {

    private NewBeeMallGoods base(String name) {
        NewBeeMallGoods g = new NewBeeMallGoods();
        g.setGoodsName(name);
        g.setStockNum(0);
        g.setGoodsSellStatus((byte) 0);
        g.setGoodsDetailContent("<p>regress</p>");
        return g;
    }

    private long insertAndReadBack(NewBeeMallGoods g) throws Exception {
        assertEquals(1, goodsMapper.insertSelective(g));
        long id = queryLong("select goods_id from tb_newbee_mall_goods_info where goods_name='" + g.getGoodsName() + "' order by goods_id desc limit 1");
        return id;
    }

    @Test
    void 有简介无分类_插入成功且分类落库默认值() throws Exception {
        NewBeeMallGoods g = base("REG-16A-" + System.nanoTime());
        g.setGoodsIntro("regress intro");
        long id = insertAndReadBack(g);
        try {
            assertEquals(0L, queryLong("select goods_category_id from tb_newbee_mall_goods_info where goods_id=" + id));
        } finally {
            exec("delete from tb_newbee_mall_goods_info where goods_id=" + id);
        }
    }

    @Test
    void 有分类无简介_插入成功且简介落库默认值() throws Exception {
        NewBeeMallGoods g = base("REG-16B-" + System.nanoTime());
        g.setGoodsCategoryId(44L);
        long id = insertAndReadBack(g);
        try {
            assertEquals(44L, queryLong("select goods_category_id from tb_newbee_mall_goods_info where goods_id=" + id));
            assertEquals(0L, queryLong("select length(goods_intro) from tb_newbee_mall_goods_info where goods_id=" + id));
        } finally {
            exec("delete from tb_newbee_mall_goods_info where goods_id=" + id);
        }
    }

    @Test
    void 简介分类都有_正常插入() throws Exception {
        NewBeeMallGoods g = base("REG-16C-" + System.nanoTime());
        g.setGoodsIntro("regress intro");
        g.setGoodsCategoryId(44L);
        long id = insertAndReadBack(g);
        try {
            assertEquals(44L, queryLong("select goods_category_id from tb_newbee_mall_goods_info where goods_id=" + id));
        } finally {
            exec("delete from tb_newbee_mall_goods_info where goods_id=" + id);
        }
    }
}