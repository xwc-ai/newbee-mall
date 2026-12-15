package ltd.newbee.mall.regress;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import ltd.newbee.mall.common.ServiceResultEnum;
import ltd.newbee.mall.entity.GoodsCategory;
import ltd.newbee.mall.entity.NewBeeMallGoods;

/** 台账#1 三分支实跑（补"接口链路未实跑"缺口）+ 台账#17 Redis 故障降级（本机 Redis 不通时成功分支仍返回 success）。 */
class CategoryDeleteRegressionTest extends RegressionSupport {

    private long mkCategory(int level, long parentId, String name) throws Exception {
        GoodsCategory c = new GoodsCategory();
        c.setCategoryLevel((byte) level);
        c.setParentId(parentId);
        c.setCategoryName(name);
        c.setCategoryRank(1);
        categoryMapper.insertSelective(c);
        return queryLong("select category_id from tb_newbee_mall_goods_category where category_name='" + name + "' order by category_id desc limit 1");
    }

    @Test
    void 有子分类_拒绝删除_父子同删则放行() throws Exception {
        long p = mkCategory(1, 0L, "REG-P-" + System.nanoTime());
        long ch = mkCategory(2, p, "REG-C-" + System.nanoTime());
        try {
            assertEquals(ServiceResultEnum.CATEGORY_HAS_CHILDREN.getResult(),
                    categoryService.deleteBatch(new Integer[]{(int) p}));
            assertEquals(0L, queryLong("select is_deleted from tb_newbee_mall_goods_category where category_id=" + p));
            assertEquals(ServiceResultEnum.SUCCESS.getResult(),
                    categoryService.deleteBatch(new Integer[]{(int) p, (int) ch}));
            assertEquals(1L, queryLong("select is_deleted from tb_newbee_mall_goods_category where category_id=" + p));
            assertEquals(1L, queryLong("select is_deleted from tb_newbee_mall_goods_category where category_id=" + ch));
        } finally {
            exec("delete from tb_newbee_mall_goods_category where category_id in (" + p + "," + ch + ")");
        }
    }

    @Test
    void 有商品_拒绝删除() throws Exception {
        long leaf = mkCategory(3, 0L, "REG-L-" + System.nanoTime());
        NewBeeMallGoods g = new NewBeeMallGoods();
        g.setGoodsName("REG-G-" + System.nanoTime());
        g.setStockNum(0);
        g.setGoodsSellStatus((byte) 0);
        g.setGoodsDetailContent("<p>regress</p>");
        g.setGoodsCategoryId(leaf);
        goodsMapper.insertSelective(g);
        long gid = queryLong("select goods_id from tb_newbee_mall_goods_info where goods_name='" + g.getGoodsName() + "' order by goods_id desc limit 1");
        try {
            assertEquals(ServiceResultEnum.CATEGORY_HAS_GOODS.getResult(),
                    categoryService.deleteBatch(new Integer[]{(int) leaf}));
            assertEquals(0L, queryLong("select is_deleted from tb_newbee_mall_goods_category where category_id=" + leaf));
        } finally {
            exec("delete from tb_newbee_mall_goods_info where goods_id=" + gid);
            exec("delete from tb_newbee_mall_goods_category where category_id=" + leaf);
        }
    }

    @Test
    void 空叶子分类_删除成功_Redis不通也降级成功() throws Exception {
        long leaf = mkCategory(3, 0L, "REG-L2-" + System.nanoTime());
        try {
            assertEquals(ServiceResultEnum.SUCCESS.getResult(),
                    categoryService.deleteBatch(new Integer[]{(int) leaf}));
            assertEquals(1L, queryLong("select is_deleted from tb_newbee_mall_goods_category where category_id=" + leaf));
        } finally {
            exec("delete from tb_newbee_mall_goods_category where category_id=" + leaf);
        }
    }
}