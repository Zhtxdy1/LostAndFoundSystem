package com.example.lostandfoundsystem.dao;

import com.example.lostandfoundsystem.model.Announcement;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.util.DBUtil;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 公告数据访问层
 * 负责 announcements 表的所有 CRUD 操作
 */
public class AnnouncementDao
{
    // ========== 插入 ==========

    /**
     * 插入公告（管理员发布公告）
     * @param announcement 公告对象（不含 announcementId）
     * @return 受影响的行数（1=成功，0=失败）
     */
    public int insert(Announcement announcement)
    {
        String sql = "INSERT INTO announcements (user_id, title, content) VALUES (?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, announcement.getUserId());
            pstmt.setString(2, announcement.getTitle());
            pstmt.setString(3, announcement.getContent());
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
     * 根据ID查询公告（含发布者姓名）
     * @param announcementId 公告ID
     * @return Announcement 对象
     */
    public Announcement findById(Integer announcementId)
    {
        String sql = "SELECT a.*, u.username " +
                "FROM announcements a " +
                "LEFT JOIN users u ON a.user_id = u.user_id " +
                "WHERE a.announcement_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, announcementId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractAnnouncementWithAssoc(rs);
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
     * 查询所有公告（按发布时间降序）
     * @return 公告列表
     */
    public List<Announcement> findAll()
    {
        String sql = "SELECT a.*, u.username " +
                "FROM announcements a " +
                "LEFT JOIN users u ON a.user_id = u.user_id " +
                "ORDER BY a.created_at DESC";
        return queryWithAssoc(sql);
    }

    /**
     * 查询最新的 N 条公告（用于首页展示）
     * @param limit 条数
     * @return 公告列表
     */
    public List<Announcement> findLatest(int limit)
    {
        String sql = "SELECT a.*, u.username " +
                "FROM announcements a " +
                "LEFT JOIN users u ON a.user_id = u.user_id " +
                "ORDER BY a.created_at DESC " +
                "LIMIT ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, limit);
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
     * 查询某管理员发布的所有公告
     * @param userId 管理员ID
     * @return 公告列表
     */
    public List<Announcement> findByUserId(Integer userId)
    {
        String sql = "SELECT a.*, u.username " +
                "FROM announcements a " +
                "LEFT JOIN users u ON a.user_id = u.user_id " +
                "WHERE a.user_id = ? " +
                "ORDER BY a.created_at DESC";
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

    // ========== 更新 ==========

    /**
     * 更新公告（修改标题和内容）
     * @param announcement 公告对象（必须包含 announcementId）
     * @return 受影响的行数
     */
    public int update(Announcement announcement)
    {
        String sql = "UPDATE announcements SET title = ?, content = ? WHERE announcement_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, announcement.getTitle());
            pstmt.setString(2, announcement.getContent());
            pstmt.setInt(3, announcement.getAnnouncementId());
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
     * 删除公告（物理删除）
     * @param announcementId 公告ID
     * @return 受影响的行数
     */
    public int delete(Integer announcementId)
    {
        String sql = "DELETE FROM announcements WHERE announcement_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, announcementId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 删除某管理员的所有公告
     * @param userId 管理员ID
     * @return 受影响的行数
     */
    public int deleteByUserId(Integer userId)
    {
        String sql = "DELETE FROM announcements WHERE user_id = ?";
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
     * 统计公告总数
     */
    public int count()
    {
        String sql = "SELECT COUNT(*) FROM announcements";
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

    // ========== 内部辅助方法 ==========

    private Announcement extractAnnouncementWithAssoc(ResultSet rs) throws SQLException
    {
        Announcement announcement = new Announcement();
        announcement.setAnnouncementId(rs.getInt("announcement_id"));
        announcement.setUserId(rs.getInt("user_id"));
        announcement.setTitle(rs.getString("title"));
        announcement.setContent(rs.getString("content"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null)
        {
            announcement.setCreatedAt(createdAt.toLocalDateTime());
        }

        announcement.setUsername(rs.getString("username"));

        return announcement;
    }

    private List<Announcement> queryWithAssoc(String sql)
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

    private List<Announcement> extractListWithAssoc(ResultSet rs) throws SQLException
    {
        List<Announcement> list = new ArrayList<>();
        while (rs.next())
        {
            list.add(extractAnnouncementWithAssoc(rs));
        }
        return list;
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        AnnouncementDao dao = new AnnouncementDao();
        UserDao userDao = new UserDao();

        // 获取测试用户（优先找管理员，没有则用普通用户）
        User adminUser = userDao.findByStudentId("20240001");
        if (adminUser == null)
        {
            System.out.println("❌ 请先运行 UserDao 创建测试用户（学号: 20240001）");
            return;
        }

        // 1. 测试插入公告
        System.out.println("=== 测试插入公告 ===");
        Announcement newAnn = new Announcement(
                adminUser.getUserId(),
                "失物招领中心暑假值班安排",
                "各位同学：暑假期间，失物招领中心将于每周一、三、五上午9:00-11:30开放，请知悉。"
        );
        int result = dao.insert(newAnn);
        System.out.println("插入结果: " + (result > 0 ? "✅ 成功" : "❌ 失败"));

        // 插入第二条测试公告
        Announcement newAnn2 = new Announcement(
                adminUser.getUserId(),
                "温馨提示：请妥善保管个人物品",
                "近期图书馆和食堂捡到较多校园卡，请同学们注意保管个人物品，丢失后及时登录系统查询。"
        );
        int result2 = dao.insert(newAnn2);
        System.out.println("插入第二条公告: " + (result2 > 0 ? "✅ 成功" : "❌ 失败"));

        // 2. 查询所有公告
        System.out.println("\n=== 查询所有公告 ===");
        List<Announcement> all = dao.findAll();
        System.out.println("总公告数: " + all.size());
        for (Announcement ann : all)
        {
            System.out.println("  - [" + ann.getCreatedAt() + "] " +
                    ann.getTitle() + " (发布者: " + ann.getUsername() + ")");
            System.out.println("    " + ann.getContentSummary());
        }

        // 3. 查询最新3条
        System.out.println("\n=== 查询最新3条公告 ===");
        List<Announcement> latest = dao.findLatest(3);
        for (Announcement ann : latest)
        {
            System.out.println("  - " + ann.getTitle() + " (" + ann.getCreatedAt() + ")");
        }

        // 4. 测试更新公告
        if (!all.isEmpty())
        {
            Integer firstId = all.get(0).getAnnouncementId();
            System.out.println("\n=== 测试更新公告 (ID: " + firstId + ") ===");
            Announcement updateTarget = new Announcement();
            updateTarget.setAnnouncementId(firstId);
            updateTarget.setTitle("【更新】失物招领中心暑假值班安排");
            updateTarget.setContent("各位同学：暑假期间，失物招领中心将于每周一、三、五上午9:00-11:30开放。如有紧急情况，请联系值班电话 138-xxxx-xxxx。");
            int updateResult = dao.update(updateTarget);
            System.out.println("更新结果: " + (updateResult > 0 ? "✅ 成功" : "❌ 失败"));

            // 验证更新
            Announcement updated = dao.findById(firstId);
            if (updated != null)
            {
                System.out.println("更新后标题: " + updated.getTitle());
                System.out.println("更新后内容: " + updated.getContentSummary());
            }
        }

        // 5. 测试按用户查询
        System.out.println("\n=== 测试按用户查询 ===");
        List<Announcement> userAnns = dao.findByUserId(adminUser.getUserId());
        System.out.println("用户 " + adminUser.getUsername() + " 发布的公告数: " + userAnns.size());

        // 6. 测试删除（删掉测试数据，保持环境干净）
        System.out.println("\n=== 测试删除公告 ===");
        if (!all.isEmpty())
        {
            // 删除最新的一条（第二条）
            Integer toDelete = all.size() >= 2 ? all.get(1).getAnnouncementId() : all.get(0).getAnnouncementId();
            int deleteResult = dao.delete(toDelete);
            System.out.println("删除公告 ID=" + toDelete + " 结果: " + (deleteResult > 0 ? "✅ 成功" : "❌ 失败"));
        }

        // 最终统计
        System.out.println("\n=== 最终公告总数 ===");
        System.out.println("当前公告数: " + dao.count());

        System.out.println("\n测试完成！");
    }
}