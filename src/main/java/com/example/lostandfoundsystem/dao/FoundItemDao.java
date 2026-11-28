package com.example.lostandfoundsystem.dao;

import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.util.DBUtil;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 招领启事数据访问层
 * 负责 found_items 表的所有 CRUD 操作
 */
public class FoundItemDao
{
    // ========== 插入 ==========

    /**
     * 插入招领启事（发布招领）
     * @param item 招领启事对象（不含 foundId）
     * @return 受影响的行数（1=成功，0=失败）
     */
    public int insert(FoundItem item)
    {
        String sql = "INSERT INTO found_items (user_id, category_id, item_name, found_time, " +
                "found_location, storage_location, description, image_path, contact_info, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, item.getUserId());
            pstmt.setInt(2, item.getCategoryId());
            pstmt.setString(3, item.getItemName());
            pstmt.setTimestamp(4, Timestamp.valueOf(item.getFoundTime()));
            pstmt.setString(5, item.getFoundLocation());
            pstmt.setString(6, item.getStorageLocation());
            pstmt.setString(7, item.getDescription());
            pstmt.setString(8, item.getImagePath());  // 必须不为空
            pstmt.setString(9, item.getContactInfo());
            pstmt.setString(10, item.getStatus() != null ? item.getStatus() : FoundItem.STATUS_PENDING);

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
     * 根据ID查询招领启事（含关联字段）
     * @param foundId 招领ID
     * @return FoundItem 对象
     */
    public FoundItem findById(Integer foundId)
    {
        String sql = "SELECT fi.*, u.username, c.category_name " +
                "FROM found_items fi " +
                "LEFT JOIN users u ON fi.user_id = u.user_id " +
                "LEFT JOIN categories c ON fi.category_id = c.category_id " +
                "WHERE fi.found_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, foundId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractFoundItemWithAssoc(rs);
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
     * 查询所有招领启事（按发布时间降序）
     * @return 列表
     */
    public List<FoundItem> findAll()
    {
        String sql = "SELECT fi.*, u.username, c.category_name " +
                "FROM found_items fi " +
                "LEFT JOIN users u ON fi.user_id = u.user_id " +
                "LEFT JOIN categories c ON fi.category_id = c.category_id " +
                "ORDER BY fi.created_at DESC";
        return queryWithAssoc(sql);
    }

    /**
     * 查询某用户的所有招领启事（我的招领）
     * @param userId 用户ID
     * @return 列表
     */
    public List<FoundItem> findByUserId(Integer userId)
    {
        String sql = "SELECT fi.*, u.username, c.category_name " +
                "FROM found_items fi " +
                "LEFT JOIN users u ON fi.user_id = u.user_id " +
                "LEFT JOIN categories c ON fi.category_id = c.category_id " +
                "WHERE fi.user_id = ? " +
                "ORDER BY fi.created_at DESC";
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
     * 组合条件查询（招领大厅搜索）
     * @param categoryId 分类ID（可选）
     * @param startDate 开始时间（可选）
     * @param endDate 结束时间（可选）
     * @param location 地点关键字（可选）
     * @param keyword 物品名称关键字（可选）
     * @param status 状态（可选，默认只显示“已通过/待认领”的）
     * @return 列表
     */
    public List<FoundItem> findByFilters(Integer categoryId, LocalDateTime startDate,
                                         LocalDateTime endDate, String location,
                                         String keyword, String status)
    {
        StringBuilder sql = new StringBuilder(
                "SELECT fi.*, u.username, c.category_name FROM found_items fi " +
                        "LEFT JOIN users u ON fi.user_id = u.user_id " +
                        "LEFT JOIN categories c ON fi.category_id = c.category_id " +
                        "WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        // 默认只显示“已通过”和“待认领”的（即未被认领或过期的）
        if (status == null)
        {
            sql.append(" AND fi.status IN (?, ?)");
            params.add(FoundItem.STATUS_APPROVED);
            params.add(FoundItem.STATUS_CLAIMED);
        }
        else
        {
            sql.append(" AND fi.status = ?");
            params.add(status);
        }

        if (categoryId != null)
        {
            sql.append(" AND fi.category_id = ?");
            params.add(categoryId);
        }

        if (startDate != null)
        {
            sql.append(" AND fi.found_time >= ?");
            params.add(Timestamp.valueOf(startDate));
        }

        if (endDate != null)
        {
            sql.append(" AND fi.found_time <= ?");
            params.add(Timestamp.valueOf(endDate));
        }

        if (location != null && !location.trim().isEmpty())
        {
            sql.append(" AND fi.found_location LIKE ?");
            params.add("%" + location.trim() + "%");
        }

        if (keyword != null && !keyword.trim().isEmpty())
        {
            sql.append(" AND fi.item_name LIKE ?");
            params.add("%" + keyword.trim() + "%");
        }

        sql.append(" ORDER BY fi.created_at DESC");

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

    /**
     * 查询所有“已通过”且“未过期”的招领（用于定时任务检查30天过期）
     * @return 列表
     */
    public List<FoundItem> findActiveApproved()
    {
        String sql = "SELECT fi.*, u.username, c.category_name " +
                "FROM found_items fi " +
                "LEFT JOIN users u ON fi.user_id = u.user_id " +
                "LEFT JOIN categories c ON fi.category_id = c.category_id " +
                "WHERE fi.status IN (?, ?) " +
                "ORDER BY fi.created_at ASC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, FoundItem.STATUS_APPROVED);
            pstmt.setString(2, FoundItem.STATUS_CLAIMED);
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
     * 更新招领启事（修改内容）
     * @param item 招领启事对象（必须包含 foundId）
     * @return 受影响的行数
     */
    public int update(FoundItem item)
    {
        String sql = "UPDATE found_items SET category_id = ?, item_name = ?, " +
                "found_time = ?, found_location = ?, storage_location = ?, " +
                "description = ?, image_path = ?, contact_info = ? " +
                "WHERE found_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, item.getCategoryId());
            pstmt.setString(2, item.getItemName());
            pstmt.setTimestamp(3, Timestamp.valueOf(item.getFoundTime()));
            pstmt.setString(4, item.getFoundLocation());
            pstmt.setString(5, item.getStorageLocation());
            pstmt.setString(6, item.getDescription());
            pstmt.setString(7, item.getImagePath());
            pstmt.setString(8, item.getContactInfo());
            pstmt.setInt(9, item.getFoundId());
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 更新招领启事状态
     * @param foundId 招领ID
     * @param status 状态值
     * @return 受影响的行数
     */
    public int updateStatus(Integer foundId, String status)
    {
        String sql = "UPDATE found_items SET status = ? WHERE found_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, status);
            pstmt.setInt(2, foundId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 审核招领启事（通过或驳回）
     * @param foundId 招领ID
     * @param approved true=通过, false=驳回
     * @return 受影响的行数
     */
    public int audit(Integer foundId, boolean approved)
    {
        String status = approved ? FoundItem.STATUS_APPROVED : FoundItem.STATUS_REJECTED;
        return updateStatus(foundId, status);
    }

    /**
     * 标记为“已认领”（当认领申请审核通过时调用）
     * @param foundId 招领ID
     * @return 受影响的行数
     */
    public int markAsClaimed(Integer foundId)
    {
        return updateStatus(foundId, FoundItem.STATUS_CLAIMED);
    }

    /**
     * 标记为“已归还”（捡到者/发布者自行操作）
     * @param foundId 招领ID
     * @return 受影响的行数
     */
    public int markAsReturned(Integer foundId)
    {
        return updateStatus(foundId, FoundItem.STATUS_RETURNED);
    }

    /**
     * 标记为“已过期”（定时任务调用）
     * @param foundId 招领ID
     * @return 受影响的行数
     */
    public int markAsExpired(Integer foundId)
    {
        return updateStatus(foundId, FoundItem.STATUS_EXPIRED);
    }

    /**
     * 批量标记过期（用于定时任务）
     * @param ids 招领ID列表
     * @return 成功更新的数量
     */
    public int batchMarkExpired(List<Integer> ids)
    {
        if (ids == null || ids.isEmpty())
        {
            return 0;
        }

        StringBuilder sql = new StringBuilder("UPDATE found_items SET status = ? WHERE found_id IN (");
        for (int i = 0; i < ids.size(); i++)
        {
            sql.append("?");
            if (i < ids.size() - 1)
            {
                sql.append(",");
            }
        }
        sql.append(")");

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql.toString()))
        {
            pstmt.setString(1, FoundItem.STATUS_EXPIRED);
            for (int i = 0; i < ids.size(); i++)
            {
                pstmt.setInt(i + 2, ids.get(i));
            }
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    // ========== 删除 ==========

    /**
     * 删除招领启事（物理删除）
     * @param foundId 招领ID
     * @return 受影响的行数
     */
    public int delete(Integer foundId)
    {
        String sql = "DELETE FROM found_items WHERE found_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, foundId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 删除某用户的所有招领启事
     * @param userId 用户ID
     * @return 受影响的行数
     */
    public int deleteByUserId(Integer userId)
    {
        String sql = "DELETE FROM found_items WHERE user_id = ?";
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

    public int count()
    {
        String sql = "SELECT COUNT(*) FROM found_items";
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

    public int countByUserId(Integer userId)
    {
        String sql = "SELECT COUNT(*) FROM found_items WHERE user_id = ?";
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
     * 统计各类状态的数量
     * @param status 状态值
     * @return 数量
     */
    public int countByStatus(String status)
    {
        String sql = "SELECT COUNT(*) FROM found_items WHERE status = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, status);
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
     * 统计某分类下的招领启事数量（用于分类删除前引用检查）
     * @param categoryId 分类ID
     * @return 该分类下的招领启事数量
     */
    public int countByCategoryId(Integer categoryId)
    {
        if (categoryId == null)
        {
            return 0;
        }
        String sql = "SELECT COUNT(*) FROM found_items WHERE category_id = ?";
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
     * 按时间范围统计招领启事数量
     * @param start 开始时间（包含）
     * @param end 结束时间（不包含）
     * @return 数量
     */
    public int countByDateRange(LocalDateTime start, LocalDateTime end)
    {
        String sql = "SELECT COUNT(*) FROM found_items WHERE created_at >= ? AND created_at < ?";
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
     * 按分类分组统计招领启事数量
     * @return List<Object[]>，每个元素为 [categoryName, count]
     */
    public List<Object[]> countGroupByCategory()
    {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT c.category_name, COUNT(fi.found_id) as cnt " +
                "FROM found_items fi " +
                "JOIN categories c ON fi.category_id = c.category_id " +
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
     * 按月统计招领启事数量（最近N个月）
     * @param months 月数
     * @return List<Object[]>，每个元素为 [month, count]
     */
    public List<Object[]> countGroupByMonth(int months)
    {
        List<Object[]> result = new ArrayList<>();
        String sql = "SELECT DATE_FORMAT(created_at, '%Y-%m') as month, COUNT(*) as cnt " +
                "FROM found_items " +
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

    private FoundItem extractFoundItemWithAssoc(ResultSet rs) throws SQLException
    {
        FoundItem item = new FoundItem();
        item.setFoundId(rs.getInt("found_id"));
        item.setUserId(rs.getInt("user_id"));
        item.setCategoryId(rs.getInt("category_id"));
        item.setItemName(rs.getString("item_name"));

        Timestamp foundTime = rs.getTimestamp("found_time");
        if (foundTime != null)
        {
            item.setFoundTime(foundTime.toLocalDateTime());
        }

        item.setFoundLocation(rs.getString("found_location"));
        item.setStorageLocation(rs.getString("storage_location"));
        item.setDescription(rs.getString("description"));
        item.setImagePath(rs.getString("image_path"));
        item.setContactInfo(rs.getString("contact_info"));
        item.setStatus(rs.getString("status"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null)
        {
            item.setCreatedAt(createdAt.toLocalDateTime());
        }

        item.setUsername(rs.getString("username"));
        item.setCategoryName(rs.getString("category_name"));

        return item;
    }

    private List<FoundItem> queryWithAssoc(String sql)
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

    private List<FoundItem> extractListWithAssoc(ResultSet rs) throws SQLException
    {
        List<FoundItem> list = new ArrayList<>();
        while (rs.next())
        {
            list.add(extractFoundItemWithAssoc(rs));
        }
        return list;
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        FoundItemDao dao = new FoundItemDao();
        UserDao userDao = new UserDao();
        CategoryDao categoryDao = new CategoryDao();

        // 获取测试用户
        User testUser = userDao.findByStudentId("20240001");
        if (testUser == null)
        {
            System.out.println("❌ 请先运行 UserDao 创建测试用户");
            return;
        }

        List<Category> categories = categoryDao.findAll();
        if (categories.isEmpty())
        {
            System.out.println("❌ 请先运行 CategoryDao 初始化分类");
            return;
        }
        Integer categoryId = categories.get(0).getCategoryId();

        // 1. 测试插入
        System.out.println("=== 测试插入招领启事 ===");
        FoundItem newItem = new FoundItem(
                testUser.getUserId(),
                categoryId,
                "蓝色校园卡",
                LocalDateTime.now().minusDays(1),
                "二食堂一楼",
                "二食堂失物招领处",
                "蓝色卡套，内有校园卡一张",
                "G:/images/test_card.jpg",   // 必须上传图片路径
                testUser.getPhone()            // 联系方式（数据库存储，但界面隐藏）
        );
        int result = dao.insert(newItem);
        System.out.println("插入结果: " + (result > 0 ? "✅ 成功" : "❌ 失败"));

        // 2. 查询所有
        System.out.println("\n=== 查询所有招领启事 ===");
        List<FoundItem> all = dao.findAll();
        System.out.println("总记录数: " + all.size());
        for (FoundItem item : all)
        {
            System.out.println("  - " + item.getItemName() +
                    " | " + item.getUsername() +
                    " | " + item.getStatusText() +
                    " | 联系电话(隐藏): " + item.getContactInfo());
        }

        // 3. 按用户查询
        System.out.println("\n=== 按用户查询 ===");
        List<FoundItem> userItems = dao.findByUserId(testUser.getUserId());
        System.out.println("用户发布招领数: " + userItems.size());

        // 4. 测试审核通过
        if (!all.isEmpty())
        {
            Integer firstId = all.get(0).getFoundId();
            System.out.println("\n=== 测试审核通过 ===");
            int auditResult = dao.audit(firstId, true);
            System.out.println("审核结果: " + (auditResult > 0 ? "✅ 通过" : "❌ 失败"));

            // 5. 测试标记为已认领
            System.out.println("\n=== 测试标记为已认领 ===");
            int claimedResult = dao.markAsClaimed(firstId);
            System.out.println("标记结果: " + (claimedResult > 0 ? "✅ 已认领" : "❌ 失败"));

            // 6. 测试标记为已归还
            System.out.println("\n=== 测试标记为已归还 ===");
            int returnedResult = dao.markAsReturned(firstId);
            System.out.println("标记结果: " + (returnedResult > 0 ? "✅ 已归还" : "❌ 失败"));

            // 验证最终状态
            FoundItem updated = dao.findById(firstId);
            System.out.println("最终状态: " + (updated != null ? updated.getStatusText() : "未找到"));
        }

        System.out.println("\n测试完成！");
    }
}