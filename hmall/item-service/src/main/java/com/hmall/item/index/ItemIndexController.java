package com.hmall.item.index;

import com.hmall.api.dto.ItemIndexSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/internal/items/index")
@RequiredArgsConstructor
public class ItemIndexController {
    private final JdbcTemplate jdbc;
    private static final String SELECT = "SELECT ids.id, COALESCE(s.revision,1) revision, "
            + "EXISTS (SELECT 1 FROM undo_log u WHERE u.xid=s.global_xid) globally_pending, "
            + "i.name, i.price, i.stock, i.image, i.category, i.brand, i.spec, i.sold, i.comment_count, "
            + "i.is_ad, COALESCE(i.status,3) status FROM ";
    private static final String JOINS = " ids LEFT JOIN item i ON ids.id=i.id "
            + "LEFT JOIN item_index_outbox s ON ids.id=s.item_id ";

    private static final RowMapper<ItemIndexSnapshot> SNAPSHOT = (rs, rowNum) -> {
        if (rs.getBoolean("globally_pending")) {
            throw new IllegalStateException("商品正在进行全局事务，稍后重试");
        }
        ItemIndexSnapshot snapshot = new ItemIndexSnapshot();
        snapshot.setId(rs.getLong("id"));
        snapshot.setRevision(rs.getLong("revision"));
        snapshot.setStatus(rs.getInt("status"));
        if (snapshot.getStatus() == 1) {
            snapshot.setName(rs.getString("name"));
            snapshot.setPrice(rs.getInt("price"));
            snapshot.setStock(rs.getInt("stock"));
            snapshot.setImage(rs.getString("image"));
            snapshot.setCategory(rs.getString("category"));
            snapshot.setBrand(rs.getString("brand"));
            snapshot.setSpec(rs.getString("spec"));
            snapshot.setSold(rs.getInt("sold"));
            snapshot.setCommentCount(rs.getInt("comment_count"));
            snapshot.setIsAD(rs.getBoolean("is_ad"));
        }
        return snapshot;
    };

    @GetMapping("/{id}")
    public ItemIndexSnapshot one(@PathVariable long id) {
        return jdbc.queryForObject(SELECT + "(SELECT ? AS id)" + JOINS, SNAPSHOT, id);
    }

    @GetMapping
    public List<ItemIndexSnapshot> scan(@RequestParam(defaultValue = "0") long after,
                                        @RequestParam(defaultValue = "200") int limit) {
        int batch = Math.min(500, Math.max(1, limit));
        // 两个主键范围分别走索引；合并后仍可读取已物理删除的商品。
        String ids = "((SELECT id FROM item WHERE id > ? ORDER BY id LIMIT ?) UNION "
                + "(SELECT item_id AS id FROM item_index_outbox WHERE item_id > ? ORDER BY item_id LIMIT ?))";
        return jdbc.query(SELECT + ids + JOINS + "ORDER BY ids.id LIMIT ?", SNAPSHOT,
                after, batch, after, batch, batch);
    }
}
