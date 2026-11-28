package com.example.lostandfoundsystem.dao;

import com.example.lostandfoundsystem.model.Message;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.util.DBUtil;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 站内消息数据访问层
 * 负责 messages 表的所有 CRUD 操作
 */
public class MessageDao
{
    // ========== 插入 ==========

    /**
     * 插入消息（发送消息）
     * @param message 消息对象（不含 messageId）
     * @return 受影响的行数（1=成功，0=失败）
     */
    public int insert(Message message)
    {
        String sql = "INSERT INTO messages (receiver_id, title, content) VALUES (?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, message.getReceiverId());
            pstmt.setString(2, message.getTitle());
            pstmt.setString(3, message.getContent());
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 便捷方法：给单个用户发送消息
     * @param receiverId 接收者ID
     * @param title 消息标题
     * @param content 消息内容
     * @return 是否成功
     */
    public boolean send(Integer receiverId, String title, String content)
    {
        Message msg = new Message(receiverId, title, content);
        return insert(msg) > 0;
    }

    /**
     * 批量发送消息（给多个用户）
     * @param receiverIds 接收者ID列表
     * @param title 消息标题
     * @param content 消息内容
     * @return 成功发送的数量
     */
    public int sendBatch(List<Integer> receiverIds, String title, String content)
    {
        if (receiverIds == null || receiverIds.isEmpty())
        {
            return 0;
        }

        int successCount = 0;
        for (Integer receiverId : receiverIds)
        {
            if (send(receiverId, title, content))
            {
                successCount++;
            }
        }
        return successCount;
    }

    // ========== 查询 ==========

    /**
     * 根据ID查询消息（含关联字段）
     * @param messageId 消息ID
     * @return Message 对象
     */
    public Message findById(Integer messageId)
    {
        String sql = "SELECT m.*, u.username AS receiver_username, u.student_id AS receiver_student_id " +
                "FROM messages m " +
                "LEFT JOIN users u ON m.receiver_id = u.user_id " +
                "WHERE m.message_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, messageId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractMessageWithAssoc(rs);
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
     * 查询某用户的所有消息（收件箱），按发送时间降序
     * @param receiverId 接收者ID
     * @return 消息列表
     */
    public List<Message> findByReceiverId(Integer receiverId)
    {
        String sql = "SELECT m.*, u.username AS receiver_username, u.student_id AS receiver_student_id " +
                "FROM messages m " +
                "LEFT JOIN users u ON m.receiver_id = u.user_id " +
                "WHERE m.receiver_id = ? " +
                "ORDER BY m.created_at DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, receiverId);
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
     * 查询某用户的未读消息（用于红点提醒），按发送时间降序
     * @param receiverId 接收者ID
     * @return 消息列表
     */
    public List<Message> findUnreadByReceiverId(Integer receiverId)
    {
        String sql = "SELECT m.*, u.username AS receiver_username, u.student_id AS receiver_student_id " +
                "FROM messages m " +
                "LEFT JOIN users u ON m.receiver_id = u.user_id " +
                "WHERE m.receiver_id = ? AND m.is_read = 0 " +
                "ORDER BY m.created_at DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, receiverId);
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
     * 查询某用户已读的消息
     * @param receiverId 接收者ID
     * @return 消息列表
     */
    public List<Message> findReadByReceiverId(Integer receiverId)
    {
        String sql = "SELECT m.*, u.username AS receiver_username, u.student_id AS receiver_student_id " +
                "FROM messages m " +
                "LEFT JOIN users u ON m.receiver_id = u.user_id " +
                "WHERE m.receiver_id = ? AND m.is_read = 1 " +
                "ORDER BY m.created_at DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, receiverId);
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
     * 查询最新的 N 条消息（用于消息通知弹窗）
     * @param receiverId 接收者ID
     * @param limit 条数
     * @return 消息列表
     */
    public List<Message> findLatestByReceiverId(Integer receiverId, int limit)
    {
        String sql = "SELECT m.*, u.username AS receiver_username, u.student_id AS receiver_student_id " +
                "FROM messages m " +
                "LEFT JOIN users u ON m.receiver_id = u.user_id " +
                "WHERE m.receiver_id = ? " +
                "ORDER BY m.created_at DESC " +
                "LIMIT ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, receiverId);
            pstmt.setInt(2, limit);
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
     * 标记单条消息为已读
     * @param messageId 消息ID
     * @return 受影响的行数
     */
    public int markAsRead(Integer messageId)
    {
        String sql = "UPDATE messages SET is_read = 1 WHERE message_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, messageId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 标记某用户的所有消息为已读（一键已读）
     * @param receiverId 接收者ID
     * @return 受影响的行数
     */
    public int markAllAsRead(Integer receiverId)
    {
        String sql = "UPDATE messages SET is_read = 1 WHERE receiver_id = ? AND is_read = 0";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, receiverId);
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
     * 删除消息（物理删除）
     * @param messageId 消息ID
     * @return 受影响的行数
     */
    public int delete(Integer messageId)
    {
        String sql = "DELETE FROM messages WHERE message_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, messageId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 删除某用户的所有消息
     * @param receiverId 接收者ID
     * @return 受影响的行数
     */
    public int deleteByReceiverId(Integer receiverId)
    {
        String sql = "DELETE FROM messages WHERE receiver_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, receiverId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 删除指定日期之前的消息（数据清理）
     * @param before 此时间之前的消息将被删除
     * @return 受影响的行数
     */
    public int deleteBefore(LocalDateTime before)
    {
        String sql = "DELETE FROM messages WHERE created_at < ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setTimestamp(1, Timestamp.valueOf(before));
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
     * 统计某用户的未读消息数量（核心方法：用于红点提示）
     * @param receiverId 接收者ID
     * @return 未读消息数量
     */
    public int countUnread(Integer receiverId)
    {
        String sql = "SELECT COUNT(*) FROM messages WHERE receiver_id = ? AND is_read = 0";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, receiverId);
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
     * 统计某用户的总消息数量
     * @param receiverId 接收者ID
     * @return 总消息数量
     */
    public int countByReceiverId(Integer receiverId)
    {
        String sql = "SELECT COUNT(*) FROM messages WHERE receiver_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, receiverId);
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
     * 统计所有消息总数
     */
    public int count()
    {
        String sql = "SELECT COUNT(*) FROM messages";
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

    private Message extractMessageWithAssoc(ResultSet rs) throws SQLException
    {
        Message message = new Message();
        message.setMessageId(rs.getInt("message_id"));
        message.setReceiverId(rs.getInt("receiver_id"));
        message.setTitle(rs.getString("title"));
        message.setContent(rs.getString("content"));
        message.setIsRead(rs.getBoolean("is_read"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null)
        {
            message.setCreatedAt(createdAt.toLocalDateTime());
        }

        message.setReceiverUsername(rs.getString("receiver_username"));
        message.setReceiverStudentId(rs.getString("receiver_student_id"));

        return message;
    }

    private List<Message> extractListWithAssoc(ResultSet rs) throws SQLException
    {
        List<Message> list = new ArrayList<>();
        while (rs.next())
        {
            list.add(extractMessageWithAssoc(rs));
        }
        return list;
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        MessageDao dao = new MessageDao();
        UserDao userDao = new UserDao();

        // 获取测试用户
        User testUser = userDao.findByStudentId("20240001");
        if (testUser == null)
        {
            System.out.println("❌ 请先运行 UserDao 创建测试用户");
            return;
        }

        Integer receiverId = testUser.getUserId();

        // 1. 测试发送多条消息
        System.out.println("=== 测试发送消息 ===");

        boolean success1 = dao.send(
                receiverId,
                "系统通知：您的寻物启事已通过审核",
                "您发布的寻物启事（黑色双肩包）已通过管理员审核，现已在寻物大厅展示。"
        );
        System.out.println("发送消息1: " + (success1 ? "✅ 成功" : "❌ 失败"));

        boolean success2 = dao.send(
                receiverId,
                "系统通知：有新的认领申请",
                "用户 张三 对您发布的招领启事（蓝色校园卡）提交了认领申请，请等待管理员审核。"
        );
        System.out.println("发送消息2: " + (success2 ? "✅ 成功" : "❌ 失败"));

        boolean success3 = dao.send(
                receiverId,
                "系统通知：智能匹配提醒",
                "系统检测到您刚发布的寻物（黑色双肩包）与一条招领信息高度匹配，请查看详情。"
        );
        System.out.println("发送消息3: " + (success3 ? "✅ 成功" : "❌ 失败"));

        boolean success4 = dao.send(
                receiverId,
                "管理员回复：您的留言已处理",
                "感谢您对系统的建议（增加按颜色筛选功能），我们将在下一版本中评估此需求。"
        );
        System.out.println("发送消息4: " + (success4 ? "✅ 成功" : "❌ 失败"));

        // 2. 查询所有消息（收件箱）
        System.out.println("\n=== 查询所有消息（收件箱） ===");
        List<Message> all = dao.findByReceiverId(receiverId);
        System.out.println("总消息数: " + all.size());
        for (Message msg : all)
        {
            System.out.println("  - [" + msg.getCreatedAt() + "] " +
                    msg.getTitle() +
                    " [状态: " + msg.getStatusText() + "]");
            System.out.println("    " + msg.getContentSummary());
        }

        // 3. 统计未读消息数量
        System.out.println("\n=== 统计未读消息 ===");
        int unreadCount = dao.countUnread(receiverId);
        System.out.println("当前未读消息数: " + unreadCount);

        // 4. 查询未读消息列表
        System.out.println("\n=== 查询未读消息列表 ===");
        List<Message> unreadList = dao.findUnreadByReceiverId(receiverId);
        for (Message msg : unreadList)
        {
            System.out.println("  - " + msg.getTitle() + " (未读)");
        }

        // 5. 测试标记单条消息为已读
        if (!all.isEmpty())
        {
            Integer firstId = all.get(0).getMessageId();
            System.out.println("\n=== 测试标记单条消息为已读 (ID: " + firstId + ") ===");
            int markResult = dao.markAsRead(firstId);
            System.out.println("标记结果: " + (markResult > 0 ? "✅ 成功" : "❌ 失败"));

            // 再次统计未读
            int newUnreadCount = dao.countUnread(receiverId);
            System.out.println("标记后未读消息数: " + newUnreadCount);
        }

        // 6. 测试一键全部已读
        System.out.println("\n=== 测试一键全部已读 ===");
        int markAllResult = dao.markAllAsRead(receiverId);
        System.out.println("标记全部已读: " + markAllResult + " 条消息已读");

        // 再次统计未读
        int finalUnreadCount = dao.countUnread(receiverId);
        System.out.println("最终未读消息数: " + finalUnreadCount);

        // 7. 查询已读消息列表（验证）
        System.out.println("\n=== 查询已读消息列表 ===");
        List<Message> readList = dao.findReadByReceiverId(receiverId);
        System.out.println("已读消息数: " + readList.size());

        // 8. 查询最新3条消息
        System.out.println("\n=== 查询最新3条消息 ===");
        List<Message> latest = dao.findLatestByReceiverId(receiverId, 3);
        for (Message msg : latest)
        {
            System.out.println("  - " + msg.getTitle() + " (" + msg.getCreatedAt() + ")");
        }

        // 9. 统计信息
        System.out.println("\n=== 统计信息 ===");
        System.out.println("用户总消息数: " + dao.countByReceiverId(receiverId));
        System.out.println("全局总消息数: " + dao.count());

        // 10. 清理测试数据（删除测试消息）
        System.out.println("\n=== 清理测试数据 ===");
        String[] testTitles = {
                "系统通知：您的寻物启事已通过审核",
                "系统通知：有新的认领申请",
                "系统通知：智能匹配提醒",
                "管理员回复：您的留言已处理"
        };
        int deletedCount = 0;
        List<Message> allMessages = dao.findByReceiverId(receiverId);
        for (Message msg : allMessages)
        {
            for (String testTitle : testTitles)
            {
                if (testTitle.equals(msg.getTitle()))
                {
                    int result = dao.delete(msg.getMessageId());
                    if (result > 0)
                    {
                        deletedCount++;
                    }
                    break;
                }
            }
        }
        System.out.println("已删除 " + deletedCount + " 条测试消息");

        // 最终统计
        System.out.println("\n=== 最终消息总数 ===");
        System.out.println("当前用户消息数: " + dao.countByReceiverId(receiverId));

        System.out.println("\n测试完成！");
    }
}