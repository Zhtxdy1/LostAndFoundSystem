package com.example.lostandfoundsystem.dao;

import com.example.lostandfoundsystem.model.Log;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.util.DBUtil;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志数据访问层
 * 负责 logs 表的所有 CRUD 操作
 *
 * 注意：日志通常不应被修改或物理删除（审计用途），
 * 但为了通用性，仍提供 delete 方法。
 */
public class LogDao
{
    // ========== 插入 ==========

    /**
     * 插入操作日志
     * @param log 日志对象（不含 logId）
     * @return 受影响的行数（1=成功，0=失败）
     */
    public int insert(Log log)
    {
        String sql = "INSERT INTO logs (user_id, action, content) VALUES (?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            // userId 可以为 null（系统自动操作）
            if (log.getUserId() != null)
            {
                pstmt.setInt(1, log.getUserId());
            }
            else
            {
                pstmt.setNull(1, Types.INTEGER);
            }
            pstmt.setString(2, log.getAction());
            pstmt.setString(3, log.getContent());
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 便捷方法：记录用户操作日志
     * @param userId 操作用户ID
     * @param action 操作类型
     * @param content 操作内容
     * @return 是否成功
     */
    public boolean log(Integer userId, String action, String content)
    {
        Log log = new Log(userId, action, content);
        return insert(log) > 0;
    }

    /**
     * 便捷方法：记录系统操作日志（无用户ID）
     * @param action 操作类型
     * @param content 操作内容
     * @return 是否成功
     */
    public boolean logSystem(String action, String content)
    {
        Log log = new Log(null, action, content);
        return insert(log) > 0;
    }

    // ========== 查询 ==========

    /**
     * 根据ID查询日志
     * @param logId 日志ID
     * @return Log 对象
     */
    public Log findById(Integer logId)
    {
        String sql = "SELECT l.*, u.username, u.student_id " +
                "FROM logs l " +
                "LEFT JOIN users u ON l.user_id = u.user_id " +
                "WHERE l.log_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, logId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractLogWithAssoc(rs);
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
     * 查询所有日志（管理员审计列表），按时间降序
     * @return 日志列表
     */
    public List<Log> findAll()
    {
        String sql = "SELECT l.*, u.username, u.student_id " +
                "FROM logs l " +
                "LEFT JOIN users u ON l.user_id = u.user_id " +
                "ORDER BY l.created_at DESC";
        return queryWithAssoc(sql);
    }

    /**
     * 查询某用户的所有操作日志
     * @param userId 用户ID
     * @return 日志列表
     */
    public List<Log> findByUserId(Integer userId)
    {
        String sql = "SELECT l.*, u.username, u.student_id " +
                "FROM logs l " +
                "LEFT JOIN users u ON l.user_id = u.user_id " +
                "WHERE l.user_id = ? " +
                "ORDER BY l.created_at DESC";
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
     * 按操作类型查询日志
     * @param action 操作类型（如：LOGIN, PUBLISH_LOST）
     * @return 日志列表
     */
    public List<Log> findByAction(String action)
    {
        String sql = "SELECT l.*, u.username, u.student_id " +
                "FROM logs l " +
                "LEFT JOIN users u ON l.user_id = u.user_id " +
                "WHERE l.action = ? " +
                "ORDER BY l.created_at DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, action);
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
     * 按时间段查询日志
     * @param start 开始时间
     * @param end 结束时间
     * @return 日志列表
     */
    public List<Log> findByTimeRange(LocalDateTime start, LocalDateTime end)
    {
        String sql = "SELECT l.*, u.username, u.student_id " +
                "FROM logs l " +
                "LEFT JOIN users u ON l.user_id = u.user_id " +
                "WHERE l.created_at >= ? AND l.created_at <= ? " +
                "ORDER BY l.created_at DESC";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setTimestamp(1, Timestamp.valueOf(start));
            pstmt.setTimestamp(2, Timestamp.valueOf(end));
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
     * 组合条件查询（核心搜索方法）
     * @param userId 用户ID（可选，null表示不限）
     * @param action 操作类型（可选，null或空表示不限）
     * @param start 开始时间（可选，null表示不限）
     * @param end 结束时间（可选，null表示不限）
     * @return 日志列表
     */
    public List<Log> findByFilters(Integer userId, String action,
                                   LocalDateTime start, LocalDateTime end)
    {
        StringBuilder sql = new StringBuilder(
                "SELECT l.*, u.username, u.student_id FROM logs l " +
                        "LEFT JOIN users u ON l.user_id = u.user_id " +
                        "WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();

        if (userId != null)
        {
            sql.append(" AND l.user_id = ?");
            params.add(userId);
        }

        if (action != null && !action.trim().isEmpty())
        {
            sql.append(" AND l.action = ?");
            params.add(action.trim());
        }

        if (start != null)
        {
            sql.append(" AND l.created_at >= ?");
            params.add(Timestamp.valueOf(start));
        }

        if (end != null)
        {
            sql.append(" AND l.created_at <= ?");
            params.add(Timestamp.valueOf(end));
        }

        sql.append(" ORDER BY l.created_at DESC");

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
     * 查询最新的 N 条日志（用于管理员仪表盘）
     * @param limit 条数
     * @return 日志列表
     */
    public List<Log> findLatest(int limit)
    {
        String sql = "SELECT l.*, u.username, u.student_id " +
                "FROM logs l " +
                "LEFT JOIN users u ON l.user_id = u.user_id " +
                "ORDER BY l.created_at DESC " +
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

    // ========== 删除（谨慎使用） ==========

    /**
     * 删除日志（物理删除，审计用途通常不建议使用）
     * @param logId 日志ID
     * @return 受影响的行数
     */
    public int delete(Integer logId)
    {
        String sql = "DELETE FROM logs WHERE log_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, logId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 删除某用户的所有日志
     * @param userId 用户ID
     * @return 受影响的行数
     */
    public int deleteByUserId(Integer userId)
    {
        String sql = "DELETE FROM logs WHERE user_id = ?";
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
     * 删除指定日期之前的日志（用于数据清理）
     * @param before 此时间之前的日志将被删除
     * @return 受影响的行数
     */
    public int deleteBefore(LocalDateTime before)
    {
        String sql = "DELETE FROM logs WHERE created_at < ?";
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
     * 统计日志总数
     */
    public int count()
    {
        String sql = "SELECT COUNT(*) FROM logs";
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
     * 统计某用户的操作日志数量
     */
    public int countByUserId(Integer userId)
    {
        String sql = "SELECT COUNT(*) FROM logs WHERE user_id = ?";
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
     * 统计某操作类型的数量
     */
    public int countByAction(String action)
    {
        String sql = "SELECT COUNT(*) FROM logs WHERE action = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, action);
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

    private Log extractLogWithAssoc(ResultSet rs) throws SQLException
    {
        Log log = new Log();
        log.setLogId(rs.getInt("log_id"));

        int userId = rs.getInt("user_id");
        if (rs.wasNull())
        {
            log.setUserId(null);
        }
        else
        {
            log.setUserId(userId);
        }

        log.setAction(rs.getString("action"));
        log.setContent(rs.getString("content"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null)
        {
            log.setCreatedAt(createdAt.toLocalDateTime());
        }

        log.setUsername(rs.getString("username"));
        log.setStudentId(rs.getString("student_id"));

        return log;
    }

    private List<Log> queryWithAssoc(String sql)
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

    private List<Log> extractListWithAssoc(ResultSet rs) throws SQLException
    {
        List<Log> list = new ArrayList<>();
        while (rs.next())
        {
            list.add(extractLogWithAssoc(rs));
        }
        return list;
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        LogDao dao = new LogDao();
        UserDao userDao = new UserDao();

        // 获取测试用户
        User testUser = userDao.findByStudentId("20240001");
        if (testUser == null)
        {
            System.out.println("❌ 请先运行 UserDao 创建测试用户");
            return;
        }

        Integer userId = testUser.getUserId();
        String username = testUser.getUsername();

        // 1. 测试插入多条日志
        System.out.println("=== 测试插入操作日志 ===");

        boolean success1 = dao.log(userId, Log.ACTION_LOGIN, "用户 " + username + " 登录了系统");
        System.out.println("记录登录日志: " + (success1 ? "✅ 成功" : "❌ 失败"));

        boolean success2 = dao.log(userId, Log.ACTION_PUBLISH_LOST, "用户 " + username + " 发布了寻物启事（黑色双肩包）");
        System.out.println("记录发布寻物日志: " + (success2 ? "✅ 成功" : "❌ 失败"));

        boolean success3 = dao.log(userId, Log.ACTION_AUDIT_FOUND, "管理员 " + username + " 审核通过了招领启事（蓝色校园卡）");
        System.out.println("记录审核招领日志: " + (success3 ? "✅ 成功" : "❌ 失败"));

        // 系统日志（无用户ID）
        boolean systemLog = dao.logSystem(Log.ACTION_BACKUP_DB, "系统定时备份数据库完成，共导出 9 张表");
        System.out.println("记录系统日志: " + (systemLog ? "✅ 成功" : "❌ 失败"));

        // 2. 查询所有日志
        System.out.println("\n=== 查询所有日志 ===");
        List<Log> all = dao.findAll();
        System.out.println("总日志数: " + all.size());
        for (Log log : all)
        {
            String userInfo = (log.getUsername() != null) ?
                    log.getUsername() + "(" + log.getStudentId() + ")" : "[系统]";
            System.out.println("  - [" + log.getCreatedAt() + "] " +
                    userInfo + " | " +
                    log.getActionText() + " | " +
                    log.getContent());
        }

        // 3. 按用户查询
        System.out.println("\n=== 按用户查询 (ID: " + userId + ") ===");
        List<Log> userLogs = dao.findByUserId(userId);
        System.out.println("用户 " + username + " 的操作日志数: " + userLogs.size());

        // 4. 按操作类型查询
        System.out.println("\n=== 按操作类型查询 (LOGIN) ===");
        List<Log> loginLogs = dao.findByAction(Log.ACTION_LOGIN);
        System.out.println("登录操作日志数: " + loginLogs.size());

        // 5. 组合条件查询
        System.out.println("\n=== 组合条件查询 (用户ID + 操作类型) ===");
        List<Log> filtered = dao.findByFilters(
                userId,
                Log.ACTION_PUBLISH_LOST,
                null,
                null
        );
        System.out.println("用户 " + username + " 的发布寻物操作数: " + filtered.size());
        for (Log log : filtered)
        {
            System.out.println("  - " + log.getContent());
        }

        // 6. 时间范围查询（今天）
        System.out.println("\n=== 时间范围查询 (今天) ===");
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        LocalDateTime todayEnd = LocalDateTime.now().withHour(23).withMinute(59).withSecond(59);
        List<Log> todayLogs = dao.findByTimeRange(todayStart, todayEnd);
        System.out.println("今日日志数: " + todayLogs.size());

        // 7. 查询最新5条
        System.out.println("\n=== 查询最新5条日志 ===");
        List<Log> latest = dao.findLatest(5);
        for (Log log : latest)
        {
            System.out.println("  - " + log.getActionText() + ": " + log.getContent());
        }

        // 8. 统计信息
        System.out.println("\n=== 统计信息 ===");
        System.out.println("总日志数: " + dao.count());
        System.out.println("用户 " + username + " 的操作数: " + dao.countByUserId(userId));
        System.out.println("登录操作数: " + dao.countByAction(Log.ACTION_LOGIN));
        System.out.println("发布寻物操作数: " + dao.countByAction(Log.ACTION_PUBLISH_LOST));

        // 9. 清理测试数据（删除刚才插入的测试日志，保持环境干净）
        System.out.println("\n=== 清理测试数据 ===");
        // 删除包含特定测试内容的日志（避免误删）
        String[] testContents = {
                "登录了系统",
                "发布了寻物启事",
                "审核通过了招领启事",
                "系统定时备份数据库完成"
        };
        int deletedCount = 0;
        List<Log> allLogs = dao.findAll();
        for (Log log : allLogs)
        {
            for (String testContent : testContents)
            {
                if (log.getContent() != null && log.getContent().contains(testContent))
                {
                    int result = dao.delete(log.getLogId());
                    if (result > 0)
                    {
                        deletedCount++;
                    }
                    break;
                }
            }
        }
        System.out.println("已删除 " + deletedCount + " 条测试日志");

        // 最终统计
        System.out.println("\n=== 最终日志总数 ===");
        System.out.println("当前日志数: " + dao.count());

        System.out.println("\n测试完成！");
    }
}