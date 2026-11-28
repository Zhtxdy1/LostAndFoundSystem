package com.example.lostandfoundsystem.dao;

import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.ClaimApplication;
import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.util.DBUtil;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 认领申请数据访问层
 * 负责 claim_applications 表的所有 CRUD 操作
 */
public class ClaimApplicationDao
{
    // ========== 插入 ==========

    /**
     * 插入认领申请（失主申请认领）
     * @param application 认领申请对象（不含 claimId）
     * @return 受影响的行数（1=成功，0=失败）
     */
    public int insert(ClaimApplication application)
    {
        String sql = "INSERT INTO claim_applications (user_id, found_id, claim_description, status) " +
                "VALUES (?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, application.getUserId());
            pstmt.setInt(2, application.getFoundId());
            pstmt.setString(3, application.getClaimDescription());
            pstmt.setString(4, application.getStatus() != null ? application.getStatus() : ClaimApplication.STATUS_PENDING);

            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            // 可能违反唯一约束（同一用户对同一招领只能申请一次）
            if (e.getMessage().contains("Duplicate entry"))
            {
                System.err.println("您已对该物品提交过认领申请，请等待审核");
            }
            else
            {
                e.printStackTrace();
            }
            return 0;
        }
    }

    // ========== 查询 ==========

    /**
     * 根据ID查询认领申请（含关联字段）
     * @param claimId 申请ID
     * @return ClaimApplication 对象
     */
    public ClaimApplication findById(Integer claimId)
    {
        String sql = "SELECT ca.*, " +
                "u.username, u.student_id, u.phone, " +
                "fi.item_name, fi.found_location, fi.storage_location, " +
                "fi.image_path AS found_image_path, fi.contact_info AS found_contact_info, fi.status AS found_status," +
                "c.category_name " +
                "FROM claim_applications ca " +
                "LEFT JOIN users u ON ca.user_id = u.user_id " +
                "LEFT JOIN found_items fi ON ca.found_id = fi.found_id "+
                "LEFT JOIN categories c ON fi.category_id = c.category_id " +
                "WHERE ca.claim_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, claimId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractClaimWithAssoc(rs);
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
     * 查询所有认领申请（管理员审核列表），按申请时间降序
     * @return 列表
     */
    public List<ClaimApplication> findAll()
    {
        String sql = "SELECT ca.*, " +
                "u.username, u.student_id, u.phone, " +
                "fi.item_name, fi.found_location, fi.storage_location, " +
                "fi.image_path AS found_image_path, fi.contact_info AS found_contact_info, fi.status AS found_status " +
                "FROM claim_applications ca " +
                "LEFT JOIN users u ON ca.user_id = u.user_id " +
                "LEFT JOIN found_items fi ON ca.found_id = fi.found_id " +
                "ORDER BY ca.created_at DESC";
        return queryWithAssoc(sql);
    }

    /**
     * 查询某用户的所有认领申请（我的认领记录）
     * @param userId 用户ID
     * @return 列表
     */
    public List<ClaimApplication> findByUserId(Integer userId)
    {
        String sql = "SELECT ca.*, " +
                "u.username, u.student_id, u.phone, " +
                "fi.item_name, fi.found_location, fi.storage_location, " +
                "fi.image_path AS found_image_path, fi.contact_info AS found_contact_info, fi.status AS found_status, " +
                "c.category_name " +
                "FROM claim_applications ca " +
                "LEFT JOIN users u ON ca.user_id = u.user_id " +
                "LEFT JOIN found_items fi ON ca.found_id = fi.found_id " +
                "LEFT JOIN categories c ON fi.category_id = c.category_id " +
                "WHERE ca.user_id = ? " +
                "ORDER BY ca.created_at DESC";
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
     * 查询某条招领的所有认领申请（用于管理员审核某一招领下的所有申请）
     * @param foundId 招领ID
     * @return 列表
     */
    public List<ClaimApplication> findByFoundId(Integer foundId)
    {
        String sql = "SELECT ca.*, " +
                "u.username, u.student_id, u.phone, " +
                "fi.item_name, fi.found_location, fi.storage_location, " +
                "fi.image_path AS found_image_path, fi.contact_info AS found_contact_info, fi.status AS found_status," +
                "c.category_name " +
                "FROM claim_applications ca " +
                "LEFT JOIN users u ON ca.user_id = u.user_id " +
                "LEFT JOIN found_items fi ON ca.found_id = fi.found_id "+
                "LEFT JOIN categories c ON fi.category_id = c.category_id  " +
                "WHERE ca.found_id = ? " +
                "ORDER BY ca.created_at ASC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, foundId);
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
     * 按状态查询认领申请
     * @param status 状态值（pending/approved/rejected）
     * @return 列表
     */
    public List<ClaimApplication> findByStatus(String status)
    {
        String sql = "SELECT ca.*, " +
                "u.username, u.student_id, u.phone, " +
                "fi.item_name, fi.found_location, fi.storage_location, " +
                "fi.image_path AS found_image_path, fi.contact_info AS found_contact_info, fi.status AS found_status," +
                "c.category_name " +
                "FROM claim_applications ca " +
                "LEFT JOIN users u ON ca.user_id = u.user_id " +
                "LEFT JOIN found_items fi ON ca.found_id = fi.found_id "+
                "LEFT JOIN categories c ON fi.category_id = c.category_id  " +
                "WHERE ca.status = ? " +
                "ORDER BY ca.created_at DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, status);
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
     * 查询某个用户对某条招领的申请（用于防止重复申请）
     * @param userId 用户ID
     * @param foundId 招领ID
     * @return ClaimApplication 对象，不存在则返回 null
     */
    public ClaimApplication findByUserAndFound(Integer userId, Integer foundId)
    {
        String sql = "SELECT ca.*, " +
                "u.username, u.student_id, u.phone, " +
                "fi.item_name, fi.found_location, fi.storage_location, " +
                "fi.image_path AS found_image_path, fi.contact_info AS found_contact_info, fi.status AS found_status," +
                "c.category_name " +
                "FROM claim_applications ca " +
                "LEFT JOIN users u ON ca.user_id = u.user_id " +
                "LEFT JOIN found_items fi ON ca.found_id = fi.found_id " +
                "LEFT JOIN categories c ON fi.category_id = c.category_id " +
                "WHERE ca.user_id = ? AND ca.found_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, userId);
            pstmt.setInt(2, foundId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractClaimWithAssoc(rs);
                }
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return null;
    }

    // ========== 更新 ==========

    /**
     * 审核认领申请（通过或驳回）
     * @param claimId 申请ID
     * @param approved true=通过, false=驳回
     * @return 受影响的行数
     */
    public int audit(Integer claimId, boolean approved)
    {
        String status = approved ? ClaimApplication.STATUS_APPROVED : ClaimApplication.STATUS_REJECTED;
        String sql = "UPDATE claim_applications SET status = ? WHERE claim_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, status);
            pstmt.setInt(2, claimId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 批量审核同一招领下的所有待审核申请（其中一个通过，其他驳回）
     * @param approvedClaimId 通过的申请ID
     * @param foundId 招领ID
     * @return 成功更新的数量
     */
    public int batchRejectOthers(Integer approvedClaimId, Integer foundId)
    {
        // 注意：这里假设 approvedClaimId 对应的申请是待审核状态
        String sql = "UPDATE claim_applications SET status = ? " +
                "WHERE found_id = ? AND status = ? AND claim_id != ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, ClaimApplication.STATUS_REJECTED);
            pstmt.setInt(2, foundId);
            pstmt.setString(3, ClaimApplication.STATUS_PENDING);
            pstmt.setInt(4, approvedClaimId);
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
     * 删除认领申请（物理删除）
     * @param claimId 申请ID
     * @return 受影响的行数
     */
    public int delete(Integer claimId)
    {
        String sql = "DELETE FROM claim_applications WHERE claim_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, claimId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 删除某用户的所有认领申请
     * @param userId 用户ID
     * @return 受影响的行数
     */
    public int deleteByUserId(Integer userId)
    {
        String sql = "DELETE FROM claim_applications WHERE user_id = ?";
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

    /**
     * 删除某条招领下的所有认领申请
     * @param foundId 招领ID
     * @return 受影响的行数
     */
    public int deleteByFoundId(Integer foundId)
    {
        String sql = "DELETE FROM claim_applications WHERE found_id = ?";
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

    // ========== 统计 ==========

    public int count()
    {
        String sql = "SELECT COUNT(*) FROM claim_applications";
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

    public int countByStatus(String status)
    {
        String sql = "SELECT COUNT(*) FROM claim_applications WHERE status = ?";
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
     * 统计某条招领的认领申请总数
     */
    public int countByFoundId(Integer foundId)
    {
        String sql = "SELECT COUNT(*) FROM claim_applications WHERE found_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, foundId);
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
     * 按时间范围统计认领申请数量
     * @param start 开始时间（包含）
     * @param end 结束时间（不包含）
     * @return 数量
     */
    public int countByDateRange(LocalDateTime start, LocalDateTime end)
    {
        String sql = "SELECT COUNT(*) FROM claim_applications WHERE created_at >= ? AND created_at < ?";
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
     * 按时间范围和状态统计认领申请数量
     * @param start 开始时间（包含）
     * @param end 结束时间（不包含）
     * @param status 状态值
     * @return 数量
     */
    public int countByDateRangeAndStatus(LocalDateTime start, LocalDateTime end, String status)
    {
        String sql = "SELECT COUNT(*) FROM claim_applications WHERE created_at >= ? AND created_at < ? AND status = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setTimestamp(1, Timestamp.valueOf(start));
            pstmt.setTimestamp(2, Timestamp.valueOf(end));
            pstmt.setString(3, status);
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

    // ========== 内部辅助方法 ==========

    private ClaimApplication extractClaimWithAssoc(ResultSet rs) throws SQLException
    {
        ClaimApplication app = new ClaimApplication();
        app.setClaimId(rs.getInt("claim_id"));
        app.setUserId(rs.getInt("user_id"));
        app.setFoundId(rs.getInt("found_id"));
        app.setClaimDescription(rs.getString("claim_description"));
        app.setStatus(rs.getString("status"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null)
        {
            app.setCreatedAt(createdAt.toLocalDateTime());
        }

        // 关联字段
        app.setUsername(rs.getString("username"));
        app.setStudentId(rs.getString("student_id"));
        app.setPhone(rs.getString("phone"));
        app.setItemName(rs.getString("item_name"));
        app.setCategoryName(rs.getString("category_name"));
        app.setFoundLocation(rs.getString("found_location"));
        app.setStorageLocation(rs.getString("storage_location"));
        app.setFoundImagePath(rs.getString("found_image_path"));
        app.setFoundContactInfo(rs.getString("found_contact_info"));
        app.setFoundStatus(rs.getString("found_status"));

        return app;
    }

    private List<ClaimApplication> queryWithAssoc(String sql)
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

    private List<ClaimApplication> extractListWithAssoc(ResultSet rs) throws SQLException
    {
        List<ClaimApplication> list = new ArrayList<>();
        while (rs.next())
        {
            list.add(extractClaimWithAssoc(rs));
        }
        return list;
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        ClaimApplicationDao dao = new ClaimApplicationDao();
        UserDao userDao = new UserDao();
        FoundItemDao foundItemDao = new FoundItemDao();

        // 获取测试用户
        User testUser = userDao.findByStudentId("20240001");
        if (testUser == null)
        {
            System.out.println("❌ 请先运行 UserDao 创建测试用户");
            return;
        }

        // 获取测试招领（需要一个状态为"已通过/待认领"的招领）
        List<FoundItem> foundItems = foundItemDao.findByFilters(null, null, null, null, null, FoundItem.STATUS_APPROVED);
        if (foundItems.isEmpty())
        {
            // 如果没有已通过的招领，找一条待审核的并先通过
            List<FoundItem> allFound = foundItemDao.findAll();
            if (allFound.isEmpty())
            {
                System.out.println("❌ 请先运行 FoundItemDao 创建招领启事");
                return;
            }
            Integer firstId = allFound.get(0).getFoundId();
            foundItemDao.audit(firstId, true);
            foundItems = foundItemDao.findByFilters(null, null, null, null, null, FoundItem.STATUS_APPROVED);
        }
        Integer foundId = foundItems.get(0).getFoundId();

        // 1. 测试插入认领申请
        System.out.println("=== 测试插入认领申请 ===");
        ClaimApplication newApp = new ClaimApplication(
                testUser.getUserId(),
                foundId,
                "我的手机锁屏壁纸是黑色的，背面有贴纸"
        );
        int result = dao.insert(newApp);
        System.out.println("插入结果: " + (result > 0 ? "✅ 成功" : "❌ 失败"));

        // 如果插入失败（可能已存在），查询已存在的申请
        ClaimApplication existing = dao.findByUserAndFound(testUser.getUserId(), foundId);
        Integer claimId;
        if (existing != null)
        {
            claimId = existing.getClaimId();
            System.out.println("使用已存在的申请 ID: " + claimId);
        }
        else
        {
            // 重新查询刚插入的申请
            List<ClaimApplication> allClaims = dao.findByFoundId(foundId);
            if (allClaims.isEmpty())
            {
                System.out.println("❌ 未找到任何认领申请，测试终止");
                return;
            }
            claimId = allClaims.get(0).getClaimId();
        }

        // 2. 查询所有认领申请
        System.out.println("\n=== 查询所有认领申请 ===");
        List<ClaimApplication> all = dao.findAll();
        System.out.println("总记录数: " + all.size());
        for (ClaimApplication app : all)
        {
            System.out.println("  - ID:" + app.getClaimId() +
                    " | 申请人:" + app.getUsername() +
                    " | 物品:" + app.getItemName() +
                    " | 状态:" + app.getStatusText());
        }

        // 3. 查询某用户的所有申请
        System.out.println("\n=== 查询用户的所有申请 ===");
        List<ClaimApplication> userClaims = dao.findByUserId(testUser.getUserId());
        System.out.println("用户申请数: " + userClaims.size());

        // 4. 查询某招领的所有申请
        System.out.println("\n=== 查询招领的所有申请 ===");
        List<ClaimApplication> foundClaims = dao.findByFoundId(foundId);
        System.out.println("该招领申请数: " + foundClaims.size());

        // 5. 测试审核通过
        System.out.println("\n=== 测试审核通过 ===");
        int auditResult = dao.audit(claimId, true);
        System.out.println("审核结果: " + (auditResult > 0 ? "✅ 通过" : "❌ 失败"));

        // 6. 测试批量驳回其他申请（如果有其他待审核申请）
        System.out.println("\n=== 测试批量驳回其他申请 ===");
        int batchResult = dao.batchRejectOthers(claimId, foundId);
        System.out.println("批量驳回其他申请数: " + batchResult);

        // 7. 按状态查询
        System.out.println("\n=== 按状态查询（待审核）===");
        List<ClaimApplication> pendingList = dao.findByStatus(ClaimApplication.STATUS_PENDING);
        System.out.println("待审核申请数: " + pendingList.size());

        System.out.println("\n测试完成！");
    }
}