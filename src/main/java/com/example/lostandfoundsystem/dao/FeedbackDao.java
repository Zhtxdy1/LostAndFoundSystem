package com.example.lostandfoundsystem.dao;

import com.example.lostandfoundsystem.model.Feedback;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 留言反馈数据访问层
 * 负责 feedbacks 表的所有 CRUD 操作
 */
public class FeedbackDao
{
    // ========== 插入 ==========

    /**
     * 插入反馈（用户提交留言）
     * @param feedback 反馈对象（不含 feedbackId）
     * @return 受影响的行数（1=成功，0=失败）
     */
    public int insert(Feedback feedback)
    {
        String sql = "INSERT INTO feedbacks (user_id, content, status) VALUES (?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, feedback.getUserId());
            pstmt.setString(2, feedback.getContent());
            pstmt.setString(3, feedback.getStatus() != null ? feedback.getStatus() : Feedback.STATUS_UNREAD);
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
     * 根据ID查询反馈（含关联字段）
     * @param feedbackId 反馈ID
     * @return Feedback 对象
     */
    public Feedback findById(Integer feedbackId)
    {
        String sql = "SELECT f.*, u.username, u.student_id, u.phone " +
                "FROM feedbacks f " +
                "LEFT JOIN users u ON f.user_id = u.user_id " +
                "WHERE f.feedback_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, feedbackId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractFeedbackWithAssoc(rs);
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
     * 查询所有反馈（管理员查看列表），按提交时间降序
     * @return 反馈列表
     */
    public List<Feedback> findAll()
    {
        String sql = "SELECT f.*, u.username, u.student_id, u.phone " +
                "FROM feedbacks f " +
                "LEFT JOIN users u ON f.user_id = u.user_id " +
                "ORDER BY f.created_at DESC";
        return queryWithAssoc(sql);
    }

    /**
     * 查询某用户的所有反馈（我的留言记录）
     * @param userId 用户ID
     * @return 反馈列表
     */
    public List<Feedback> findByUserId(Integer userId)
    {
        String sql = "SELECT f.*, u.username, u.student_id, u.phone " +
                "FROM feedbacks f " +
                "LEFT JOIN users u ON f.user_id = u.user_id " +
                "WHERE f.user_id = ? " +
                "ORDER BY f.created_at DESC";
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
     * 按状态查询反馈（管理员筛选：待回复/已回复）
     * @param status 状态值（unread/replied）
     * @return 反馈列表
     */
    public List<Feedback> findByStatus(String status)
    {
        String sql = "SELECT f.*, u.username, u.student_id, u.phone " +
                "FROM feedbacks f " +
                "LEFT JOIN users u ON f.user_id = u.user_id " +
                "WHERE f.status = ? " +
                "ORDER BY f.created_at DESC";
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
     * 查询所有未读（待回复）的反馈
     * @return 反馈列表
     */
    public List<Feedback> findUnread()
    {
        return findByStatus(Feedback.STATUS_UNREAD);
    }

    /**
     * 查询最新的 N 条反馈（用于管理员仪表盘）
     * @param limit 条数
     * @return 反馈列表
     */
    public List<Feedback> findLatest(int limit)
    {
        String sql = "SELECT f.*, u.username, u.student_id, u.phone " +
                "FROM feedbacks f " +
                "LEFT JOIN users u ON f.user_id = u.user_id " +
                "ORDER BY f.created_at DESC " +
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

    // ========== 更新 ==========

    /**
     * 更新反馈状态（管理员标记为已回复）
     * @param feedbackId 反馈ID
     * @param status 状态值（replied）
     * @return 受影响的行数
     */
    public int updateStatus(Integer feedbackId, String status)
    {
        String sql = "UPDATE feedbacks SET status = ? WHERE feedback_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, status);
            pstmt.setInt(2, feedbackId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 更新回复内容（管理员回复后调用）
     * @param feedbackId 反馈ID
     * @param replyContent 回复内容
     * @return 受影响的行数
     */
    public int updateReply(Integer feedbackId, String replyContent)
    {
        String sql = "UPDATE feedbacks SET reply_content = ? WHERE feedback_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, replyContent);
            pstmt.setInt(2, feedbackId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 标记反馈为已回复
     * @param feedbackId 反馈ID
     * @return 受影响的行数
     */
    public int markAsReplied(Integer feedbackId)
    {
        return updateStatus(feedbackId, Feedback.STATUS_REPLIED);
    }

    /**
     * 更新反馈内容（如需要修改，一般用于管理员修正）
     * @param feedback 反馈对象（必须包含 feedbackId）
     * @return 受影响的行数
     */
    public int update(Feedback feedback)
    {
        String sql = "UPDATE feedbacks SET content = ? WHERE feedback_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, feedback.getContent());
            pstmt.setInt(2, feedback.getFeedbackId());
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
     * 删除反馈（物理删除）
     * @param feedbackId 反馈ID
     * @return 受影响的行数
     */
    public int delete(Integer feedbackId)
    {
        String sql = "DELETE FROM feedbacks WHERE feedback_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, feedbackId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 删除某用户的所有反馈
     * @param userId 用户ID
     * @return 受影响的行数
     */
    public int deleteByUserId(Integer userId)
    {
        String sql = "DELETE FROM feedbacks WHERE user_id = ?";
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
     * 统计反馈总数
     */
    public int count()
    {
        String sql = "SELECT COUNT(*) FROM feedbacks";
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
     * 按状态统计反馈数量
     */
    public int countByStatus(String status)
    {
        String sql = "SELECT COUNT(*) FROM feedbacks WHERE status = ?";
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
     * 统计未读（待回复）反馈数量
     */
    public int countUnread()
    {
        return countByStatus(Feedback.STATUS_UNREAD);
    }

    /**
     * 统计某用户提交的反馈数量
     */
    public int countByUserId(Integer userId)
    {
        String sql = "SELECT COUNT(*) FROM feedbacks WHERE user_id = ?";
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

    // ========== 内部辅助方法 ==========

    private Feedback extractFeedbackWithAssoc(ResultSet rs) throws SQLException
    {
        Feedback feedback = new Feedback();
        feedback.setFeedbackId(rs.getInt("feedback_id"));
        feedback.setUserId(rs.getInt("user_id"));
        feedback.setContent(rs.getString("content"));
        feedback.setStatus(rs.getString("status"));
        feedback.setReplyContent(rs.getString("reply_content"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null)
        {
            feedback.setCreatedAt(createdAt.toLocalDateTime());
        }

        feedback.setUsername(rs.getString("username"));
        feedback.setStudentId(rs.getString("student_id"));
        feedback.setPhone(rs.getString("phone"));

        return feedback;
    }

    private List<Feedback> queryWithAssoc(String sql)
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

    private List<Feedback> extractListWithAssoc(ResultSet rs) throws SQLException
    {
        List<Feedback> list = new ArrayList<>();
        while (rs.next())
        {
            list.add(extractFeedbackWithAssoc(rs));
        }
        return list;
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        FeedbackDao dao = new FeedbackDao();
        UserDao userDao = new UserDao();

        // 获取测试用户
        User testUser = userDao.findByStudentId("20240001");
        if (testUser == null)
        {
            System.out.println("❌ 请先运行 UserDao 创建测试用户");
            return;
        }

        // 1. 测试插入反馈（第一条）
        System.out.println("=== 测试插入反馈 ===");
        Feedback newFeedback1 = new Feedback(
                testUser.getUserId(),
                "建议增加按物品颜色筛选的功能，方便快速查找。"
        );
        int result1 = dao.insert(newFeedback1);
        System.out.println("插入第一条反馈: " + (result1 > 0 ? "✅ 成功" : "❌ 失败"));

        // 插入第二条反馈
        Feedback newFeedback2 = new Feedback(
                testUser.getUserId(),
                "我在系统里找到了我的校园卡，非常感谢！但是认领流程说明不太清楚，建议加个提示。"
        );
        int result2 = dao.insert(newFeedback2);
        System.out.println("插入第二条反馈: " + (result2 > 0 ? "✅ 成功" : "❌ 失败"));

        // 2. 查询所有反馈
        System.out.println("\n=== 查询所有反馈 ===");
        List<Feedback> all = dao.findAll();
        System.out.println("总反馈数: " + all.size());
        for (Feedback f : all)
        {
            System.out.println("  - [" + f.getCreatedAt() + "] " +
                    f.getUsername() + ": " +
                    f.getContentSummary() +
                    " [状态: " + f.getStatusText() + "]");
        }

        // 3. 查询某用户的所有反馈
        System.out.println("\n=== 查询用户的所有反馈 ===");
        List<Feedback> userFeedbacks = dao.findByUserId(testUser.getUserId());
        System.out.println("用户 " + testUser.getUsername() + " 提交的反馈数: " + userFeedbacks.size());

        // 4. 查询未读反馈
        System.out.println("\n=== 查询未读（待回复）反馈 ===");
        List<Feedback> unreadList = dao.findUnread();
        System.out.println("待回复反馈数: " + unreadList.size());

        // 5. 测试标记为已回复
        if (!all.isEmpty())
        {
            Integer firstId = all.get(0).getFeedbackId();
            System.out.println("\n=== 测试标记为已回复 (ID: " + firstId + ") ===");
            int markResult = dao.markAsReplied(firstId);
            System.out.println("标记结果: " + (markResult > 0 ? "✅ 成功" : "❌ 失败"));

            // 验证状态变化
            Feedback updated = dao.findById(firstId);
            if (updated != null)
            {
                System.out.println("更新后状态: " + updated.getStatusText());
            }
        }

        // 6. 查询最新3条反馈（仪表盘用）
        System.out.println("\n=== 查询最新3条反馈 ===");
        List<Feedback> latest = dao.findLatest(3);
        for (Feedback f : latest)
        {
            System.out.println("  - " + f.getUsername() + ": " + f.getContentSummary());
        }

        // 7. 统计
        System.out.println("\n=== 统计信息 ===");
        System.out.println("总反馈数: " + dao.count());
        System.out.println("待回复数: " + dao.countUnread());
        System.out.println("已回复数: " + dao.countByStatus(Feedback.STATUS_REPLIED));

        // 8. 清理测试数据（删除刚插入的测试反馈）
        System.out.println("\n=== 清理测试数据 ===");
        // 只删除当前用户插入的最后几条（由于可能混有之前的测试数据，我们删除最近插入的2条）
        List<Feedback> allAfter = dao.findAll();
        int deletedCount = 0;
        for (Feedback f : allAfter)
        {
            // 只删除内容包含"建议增加"或"非常感谢"的测试数据
            if (f.getContent().contains("建议增加") || f.getContent().contains("非常感谢"))
            {
                int delResult = dao.delete(f.getFeedbackId());
                if (delResult > 0)
                {
                    deletedCount++;
                }
            }
        }
        System.out.println("已删除 " + deletedCount + " 条测试反馈");

        // 最终统计
        System.out.println("\n=== 最终反馈总数 ===");
        System.out.println("当前反馈数: " + dao.count());

        System.out.println("\n测试完成！");
    }
}