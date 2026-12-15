package ltd.newbee.mall.regress;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Date;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import ltd.newbee.mall.NewBeeMallApplication;
import ltd.newbee.mall.controller.vo.NewBeeMallShoppingCartItemVO;
import ltd.newbee.mall.dao.GoodsCategoryMapper;
import ltd.newbee.mall.dao.NewBeeMallGoodsMapper;
import ltd.newbee.mall.dao.NewBeeMallOrderItemMapper;
import ltd.newbee.mall.dao.NewBeeMallOrderMapper;
import ltd.newbee.mall.entity.NewBeeMallGoods;
import ltd.newbee.mall.entity.NewBeeMallOrder;
import ltd.newbee.mall.entity.NewBeeMallOrderItem;
import ltd.newbee.mall.service.NewBeeMallCategoryService;
import ltd.newbee.mall.service.NewBeeMallOrderService;

/**
 * 缺陷回归基类：真实 Spring 上下文 + 真实 MySQL（不用 H2：CASE 单语句、matched-rows 语义是 MySQL/Connector/J 行为）。
 * 测试数据一律物理清理并还原库存/上下架状态，保证可重复跑。
 */
@SpringBootTest(classes = NewBeeMallApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.main.banner-mode=off", "logging.level.root=WARN"})
public abstract class RegressionSupport {

    protected static final long G1 = 10004L, G2 = 10005L;

    @Autowired protected NewBeeMallGoodsMapper goodsMapper;
    @Autowired protected NewBeeMallOrderMapper orderMapper;
    @Autowired protected NewBeeMallOrderItemMapper itemMapper;
    @Autowired protected GoodsCategoryMapper categoryMapper;
    @Autowired protected NewBeeMallOrderService orderService;
    @Autowired protected NewBeeMallCategoryService categoryService;
    @Autowired protected DataSource dataSource;

    protected int stock(long id) {
        NewBeeMallGoods g = goodsMapper.selectByPrimaryKey(id);
        return g == null ? -1 : g.getStockNum();
    }

    protected void exec(String sql) throws Exception {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    protected long queryLong(String sql) throws Exception {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    protected Long mkOrder(String tag, long[][] goodsAndCount) throws Exception {
        NewBeeMallOrder o = new NewBeeMallOrder();
        o.setOrderNo("REG-" + tag + "-" + (System.nanoTime() % 100000));
        o.setUserId(1L); o.setTotalPrice(1); o.setPayStatus((byte) 0); o.setPayType((byte) 0);
        o.setOrderStatus((byte) 0); o.setIsDeleted((byte) 0); o.setExtraInfo("regress"); o.setUserAddress("regress");
        o.setCreateTime(new Date()); o.setUpdateTime(new Date());
        orderMapper.insertSelective(o);
        for (long[] gc : goodsAndCount) {
            NewBeeMallOrderItem it = new NewBeeMallOrderItem();
            it.setOrderId(o.getOrderId()); it.setGoodsId(gc[0]); it.setGoodsName("regress"); it.setGoodsCoverImg("/regress.png");
            it.setSellingPrice(1); it.setGoodsCount((int) gc[1]); it.setCreateTime(new Date());
            itemMapper.insertSelective(it);
        }
        return o.getOrderId();
    }

    protected void cleanupOrders(Long... orderIds) {
        for (Long oid : orderIds) {
            List<NewBeeMallOrderItem> items = itemMapper.selectByOrderId(oid);
            for (NewBeeMallOrderItem it : items) itemMapper.deleteByPrimaryKey(it.getOrderItemId());
            orderMapper.deleteByPrimaryKey(oid);
        }
    }

    protected int orderStatus(Long oid) {
        return orderMapper.selectByPrimaryKey(oid).getOrderStatus();
    }

    protected long cartItem(long goodsId, int count) throws Exception {
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "insert into tb_newbee_mall_shopping_cart_item (user_id, goods_id, goods_count, is_deleted, create_time, update_time) values (1, ?, ?, 0, now(), now())",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, goodsId);
            ps.setInt(2, count);
            ps.executeUpdate();
            ResultSet r = ps.getGeneratedKeys();
            r.next();
            return r.getLong(1);
        }
    }

    protected NewBeeMallShoppingCartItemVO vo(long cartItemId, long goodsId, int count) {
        NewBeeMallGoods g = goodsMapper.selectByPrimaryKey(goodsId);
        NewBeeMallShoppingCartItemVO v = new NewBeeMallShoppingCartItemVO();
        v.setCartItemId(cartItemId);
        v.setGoodsId(goodsId);
        v.setGoodsCount(count);
        v.setGoodsName(g.getGoodsName());
        v.setGoodsCoverImg(g.getGoodsCoverImg());
        v.setSellingPrice(g.getSellingPrice());
        return v;
    }
}