package com.example.lostandfoundsystem.dao;

import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.LostItem;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.util.DBUtil;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 寻物启事数据访问层
 * 负责 lost_items 表的所有 CRUD 操作
 */
public class LostItemDao
{
    // ========== 日期格式化（用于 SQL 查询拼接） ==========
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ========== 插入 ==========

    /**
     * 插入寻物启事（发布寻物）
     * @param item 寻物启事对象（不含 lostId）
     * @return 受影响的行数（1=成功，0=失败）
     */
    public int insert(LostItem item)
    {
        String sql = "INSERT INTO lost_items (user_id, category_id, item_name, lost_time, " +
                "lost_location, description, image_path, contact_visible, contact_info, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, item.getUserId());
            pstmt.setInt(2, item.getCategoryId());
            pstmt.setString(3, item.getItemName());
            pstmt.setTimestamp(4, Timestamp.valueOf(item.getLostTime()));
            pstmt.setString(5, item.getLostLocation());
            pstmt.setString(6, item.getDescription());
            pstmt.setString(7, item.getImagePath());
            pstmt.setInt(8, item.getContactVisible() ? 1 : 0);
            pstmt.setString(9, item.getContactInfo());
            pstmt.setString(10, item.getStatus() != null ? item.getStatus() : LostItem.STATUS_PENDING);

            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    // ========== 查询 ==========

    /**
     * 根据ID查询寻物启事
     * @param lostId 寻物ID
     * @return LostItem 对象，不存在则返回 null
     */
    public LostItem findById(Integer lostId)
    {
        String sql = "SELECT li.*, u.username, c.category_name " +
                "FROM lost_items li " +
                "LEFT JOIN users u ON li.user_id = u.user_id " +
                "LEFT JOIN categories c ON li.category_id = c.category_id " +
                "WHERE li.lost_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, lostId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractLostItemWithAssoc(rs);
                }
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 查询所有寻物启事（管理员/大厅浏览），按发布时间降序
     * @return 寻物启事列表
     */
    public List<LostItem> findAll()
    {
        String sql = "SELECT li.*, u.username, c.category_name " +
                "FROM lost_items li " +
                "LEFT JOIN users u ON li.user_id = u.user_id " +
                "LEFT JOIN categories c ON li.category_id = c.category_id " +
                "ORDER BY li.created_at DESC";
        return queryWithAssoc(sql);
    }

    /**
     * 查询某用户的所有寻物启事（我的寻物），按发布时间降序
     * @param userId 用户ID
     * @return 寻物启事列表
     */
    public List<LostItem> findByUserId(Integer userId)
    {
        String sql = "SELECT li.*, u.username, c.category_name " +
                "FROM lost_items li " +
                "LEFT JOIN users u ON li.user_id = u.user_id " +
                "LEFT JOIN categories c ON li.category_id = c.category_id " +
                "WHERE li.user_id = ? " +
                "ORDER BY li.created_at DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                return extractListWithAssoc(rs);
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
     * 组合条件查询（寻物大厅搜索）
     * @param categoryId 分类ID（可选，null表示不限）
     * @param startDate 开始时间（可选，null表示不限）
     * @param endDate 结束时间（可选，null表示不限）
     * @param location 地点关键字（可选，null表示不限）
     * @param keyword 物品名称关键字（可选，null表示不限）
     * @param status 状态（可选，默认只显示已通过的）
     * @return 寻物启事列表
     */
    public List<LostItem> findByFilters(Integer categoryId, LocalDateTime startDate,
                                        LocalDateTime endDate, String location,
                                        String keyword, String status)
    {
        StringBuilder sql = new StringBuilder(
                "SELECT li.*, u.username, c.category_name FROM lost_items li " +
                        "LEFT JOIN users u ON li.user_id = u.user_id " +
                        "LEFT JOIN categories c ON li.category_id = c.category_id " +
                        "WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        // 状态过滤（默认只显示已通过的，除非明确指定其他状态）
        if (status == null)
        {
            sql.append(" AND li.status = ?");
            params.add(LostItem.STATUS_APPROVED);
        }
        else
        {
            sql.append(" AND li.status = ?");
            params.add(status);
        }

        if (categoryId != null)
        {
            sql.append(" AND li.category_id = ?");
            params.add(categoryId);
        }

        if (startDate != null)
        {
            sql.append(" AND li.lost_time >= ?");
            params.add(Timestamp.valueOf(startDate));
        }

        if (endDate != null)
        {
            sql.append(" AND li.lost_time <= ?");
            params.add(Timestamp.valueOf(endDate));
        }

        if (location != null && !location.trim().isEmpty())
        {
            sql.append(" AND li.lost_location LIKE ?");
            params.add("%" + location.trim() + "%");
        }

        if (keyword != null && !keyword.trim().isEmpty())
        {
            sql.append(" AND li.item_name LIKE ?");
            params.add("%" + keyword.trim() + "%");
        }

        sql.append(" ORDER BY li.created_at DESC");

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString()))
        {
            for (int i = 0; i < params.size(); i++)
            {
                pstmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = pstmt.executeQuery())
            {
                return extractListWithAssoc(rs);
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // ========== 更新 ==========

    /**
     * 更新寻物启事（修改内容）
     * @param item 寻物启事对象（必须包含 lostId）
     * @return 受影响的行数
     */
    public int update(LostItem item)
    {
        String sql = "UPDATE lost_items SET category_id = ?, item_name = ?, " +
                "lost_time = ?, lost_location = ?, description = ?, " +
                "image_path = ?, contact_visible = ?, contact_info = ? " +
                "WHERE lost_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, item.getCategoryId());
            pstmt.setString(2, item.getItemName());
            pstmt.setTimestamp(3, Timestamp.valueOf(item.getLostTime()));
            pstmt.setString(4, item.getLostLocation());
            pstmt.setString(5, item.getDescription());
            pstmt.setString(6, item.getImagePath());
            pstmt.setInt(7, item.getContactVisible() ? 1 : 0);
            pstmt.setString(8, item.getContactInfo());
            pstmt.setInt(9, item.getLostId());
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 更新寻物启事状态
     * @param lostId 寻物ID
     * @param status 状态值
     * @return 受影响的行数
     */
    public int updateStatus(Integer lostId, String status)
    {
        String sql = "UPDATE lost_items SET status = ? WHERE lost_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, status);
            pstmt.setInt(2, lostId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 标记为"已找到"
     * @param lostId 寻物ID
     * @return 受影响的行数
     */
    public int markAsFound(Integer lostId)
    {
        return updateStatus(lostId, LostItem.STATUS_FOUND);
    }

    /**
     * 审核寻物启事（通过或驳回）
     * @param lostId 寻物ID
     * @param approved true=通过, false=驳回
     * @return 受影响的行数
     */
    public int audit(Integer lostId, boolean approved)
    {
        String status = approved ? LostItem.STATUS_APPROVED : LostItem.STATUS_REJECTED;
        return updateStatus(lostId, status);
    }

    // ========== 删除 ==========

    /**
     * 删除寻物启事（物理删除）
     * @param lostId 寻物ID
     * @return 受影响的行数
     */
    public int delete(Integer lostId)
    {
        String sql = "DELETE FROM lost_items WHERE lost_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, lostId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 删除某用户的所有寻物启事
     * @param userId 用户ID
     * @return 受影响的行数
     */
    public int deleteByUserId(Integer userId)
    {
        String sql = "DELETE FROM lost_items WHERE user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, userId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    // ========== 统计 ==========

    /**
     * 统计所有寻物启事数量
     */
    public int count()
    {
        String sql = "SELECT COUNT(*) FROM lost_items";
        try (Connection conn = DBUtil.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql))
        {
            if (rs.next())
            {
                return rs.getInt(1);
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return 0;
    }

    /**
     * 统计某用户发布的寻物启事数量
     */
    public int countByUserId(Integer userId)
    {
        String sql = "SELECT COUNT(*) FROM lost_items WHERE user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return rs.getInt(1);
                }
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return 0;
    }

    /**
     * 统计某分类下的寻物启事数量（用于分类删除前引用检查）
     * @param categoryId 分类ID
     * @return 该分类下的寻物启事数量
     */
    public int countByCategoryId(Integer categoryId)
    {
        if (categoryId == null)
        {
            return 0;
        }
        String sql = "SELECT COUNT(*) FROM lost_items WHERE category_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, categoryId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return rs.getInt(1);
                }
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return 0;
    }

    /**
     * 按时间范围统计寻物启事数量
     * @param start 开始时间（包含）
     * @param end 结束时间（不包含）
     * @return 数量
     */
    public int countByDateRange(LocalDateTime start, LocalDateTime end)
    {
        String sql = "SELECT COUNT(*) FROM lost_items WHERE created_at >= ? AND created_at < ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setTimestamp(1, Timestamp.valueOf(start));
            pstmt.setTimestamp(2, Timestamp.valueOf(end));
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return rs.getInt(1);
                }
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return 0;
    }

    /**
     * 按分类分组统计寻物启事数量
     * @return List<Object[]>，每个元素为 [categoryName, count]
     */
    public List<Object[]> countGroupByCategory()
    {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT c.category_name, COUNT(li.lost_id) as cnt " +
                "FROM lost_items li " +
                "JOIN categories c ON li.category_id = c.category_id " +
                "GROUP BY c.category_id, c.category_name " +
                "ORDER BY cnt DESC";
        try (Connection conn = DBUtil.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql))
        {
            while (rs.next())
            {
                result.add(new Object[] { rs.getString("category_name"), rs.getLong("cnt") });
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * 按物品名称分组统计寻物启事数量（高频丢失物品）
     * @param limit 返回条数
     * @return List<Object[]>，每个元素为 [itemName, count]
     */
    public List<Object[]> countGroupByItemName(int limit)
    {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT item_name, COUNT(*) as cnt FROM lost_items " +
                "GROUP BY item_name ORDER BY cnt DESC LIMIT ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, limit);
            try (ResultSet rs = pstmt.executeQuery())
            {
                while (rs.next())
                {
                    result.add(new Object[] { rs.getString("item_name"), rs.getLong("cnt") });
                }
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return result;
    }

    /**
     * 按月统计寻物启事数量（最近N个月）
     * @param months 月数
     * @return List<Object[]>，每个元素为 [month, count]
     */
    public List<Object[]> countGroupByMonth(int months)
    {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT DATE_FORMAT(created_at, '%Y-%m') as month, COUNT(*) as cnt " +
                "FROM lost_items " +
                "WHERE created_at >= DATE_SUB(NOW(), INTERVAL ? MONTH) " +
                "GROUP BY DATE_FORMAT(created_at, '%Y-%m') " +
                "ORDER BY month ASC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, months);
            try (ResultSet rs = pstmt.executeQuery())
            {
                while (rs.next())
                {
                    result.add(new Object[] { rs.getString("month"), rs.getLong("cnt") });
                }
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return result;
    }

    // ========== 内部辅助方法 ==========

    /**
     * 从 ResultSet 提取 LostItem（含关联字段 username, categoryName）
     */
    private LostItem extractLostItemWithAssoc(ResultSet rs) throws SQLException
    {
        LostItem item = new LostItem();
        item.setLostId(rs.getInt("lost_id"));
        item.setUserId(rs.getInt("user_id"));
        item.setCategoryId(rs.getInt("category_id"));
        item.setItemName(rs.getString("item_name"));

        Timestamp lostTime = rs.getTimestamp("lost_time");
        if (lostTime != null)
        {
            item.setLostTime(lostTime.toLocalDateTime());
        }

        item.setLostLocation(rs.getString("lost_location"));
        item.setDescription(rs.getString("description"));
        item.setImagePath(rs.getString("image_path"));
        item.setContactVisible(rs.getInt("contact_visible") == 1);
        item.setContactInfo(rs.getString("contact_info"));
        item.setStatus(rs.getString("status"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null)
        {
            item.setCreatedAt(createdAt.toLocalDateTime());
        }

        // 关联字段
        item.setUsername(rs.getString("username"));
        item.setCategoryName(rs.getString("category_name"));

        return item;
    }

    /**
     * 执行查询并返回列表（含关联字段）
     */
    private List<LostItem> queryWithAssoc(String sql)
    {
        try (Connection conn = DBUtil.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql))
        {
            return extractListWithAssoc(rs);
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
     * 从 ResultSet 提取列表（含关联字段）
     */
    private List<LostItem> extractListWithAssoc(ResultSet rs) throws SQLException
    {
        List<LostItem> list = new ArrayList<>();
        while (rs.next())
        {
            list.add(extractLostItemWithAssoc(rs));
        }
        return list;
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        LostItemDao dao = new LostItemDao();

        // 先查询用户和分类，获取有效的 ID
        UserDao userDao = new UserDao();
        CategoryDao categoryDao = new CategoryDao();

        // 确保有测试用户
        User testUser = userDao.findByStudentId("20240001");
        if (testUser == null)
        {
            System.out.println("❌ 请先运行 UserDao 创建测试用户");
            return;
        }

        // 获取分类
        List<Category> categories = categoryDao.findAll();
        if (categories.isEmpty())
        {
            System.out.println("❌ 请先运行 CategoryDao 初始化分类");
            return;
        }
        Integer categoryId = categories.get(0).getCategoryId();

        // 1. 测试插入
        System.out.println("=== 测试插入寻物启事 ===");
        LostItem newItem = new LostItem(
                testUser.getUserId(),
                categoryId,
                "蓝色校园卡",
                LocalDateTime.now().minusDays(2),
                "二食堂一楼",
                "蓝色卡套，内有校园卡一张",
                null,
                true,
                testUser.getPhone()
        );
        int result = dao.insert(newItem);
        System.out.println("插入结果: " + (result > 0 ? "✅ 成功" : "❌ 失败"));



        // 2. 测试查询所有
        System.out.println("\n=== 测试查询所有寻物启事 ===");
        List<LostItem> all = dao.findAll();
        System.out.println("总记录数: " + all.size());
        for (LostItem item : all)
        {
            System.out.println("  - " + item.getItemName() + " | " +
                    item.getUsername() + " | " +
                    item.getStatusText());
        }

        // 3. 测试按用户查询
        System.out.println("\n=== 测试按用户查询 ===");
        List<LostItem> userItems = dao.findByUserId(testUser.getUserId());
        System.out.println("用户 " + testUser.getUsername() + " 发布的寻物数: " + userItems.size());

        // 4. 测试组合搜索
        System.out.println("\n=== 测试组合搜索（关键词：包）===");
        List<LostItem> searchResult = dao.findByFilters
                (
                null, null, null, null, "包", LostItem.STATUS_APPROVED
        );
        System.out.println("搜索结果数: " + searchResult.size());

        // 5. 测试更新状态
        if (!all.isEmpty())
        {
            Integer firstId = all.get(0).getLostId();
            System.out.println("\n=== 测试审核通过 ===");
            int updateResult = dao.audit(firstId, true);
            System.out.println("审核结果: " + (updateResult > 0 ? "✅ 通过" : "❌ 失败"));

            // 验证
            LostItem updated = dao.findById(firstId);
            System.out.println("审核后状态: " + (updated != null ? updated.getStatusText() : "未找到"));
        }

        System.out.println("\n测试完成！");
    }
}