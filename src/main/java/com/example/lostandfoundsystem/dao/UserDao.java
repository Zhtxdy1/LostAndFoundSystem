package com.example.lostandfoundsystem.dao;

import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.util.DBUtil;
import com.example.lostandfoundsystem.util.EncryptionUtil;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 用户数据访问层
 * 负责 users 表的所有 CRUD 操作
 */
public class UserDao
{
    /**
     * 插入新用户（注册）
     * @param user 用户对象（不含 userId）
     * @return 受影响的行数（1 表示成功，0 表示失败）
     */
    public int insert(User user)
    {
        String sql = "INSERT INTO users (username, student_id, department, phone, email, password, role, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getStudentId());
            pstmt.setString(3, user.getDepartment());
            pstmt.setString(4, user.getPhone());
            pstmt.setString(5, user.getEmail());
            // 密码加密后存储
            pstmt.setString(6, EncryptionUtil.encrypt(user.getPassword()));
            pstmt.setString(7, user.getRole() != null ? user.getRole() : "user");
            pstmt.setString(8, user.getStatus() != null ? user.getStatus() : "active");

            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 根据学号/工号查询用户
     * @param studentId 学号/工号
     * @return User 对象，如果不存在则返回 null
     */
    public User findByStudentId(String studentId)
    {
        String sql = "SELECT user_id, username, student_id, department, phone, email, password, role, status, created_at " +
                "FROM users WHERE student_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, studentId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractUserFromResultSet(rs);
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
     * 根据用户ID查询用户
     * @param userId 用户ID
     * @return User 对象，如果不存在则返回 null
     */
    public User findById(Integer userId)
    {
        String sql = "SELECT user_id, username, student_id, department, phone, email, password, role, status, created_at " +
                "FROM users WHERE user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractUserFromResultSet(rs);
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
     * 查询所有用户（管理员专用）
     * @return 用户列表
     */
    public List<User> findAll()
    {
        List<User> userList = new ArrayList<>();
        String sql = "SELECT user_id, username, student_id, department, phone, email, password, role, status, created_at " +
                "FROM users ORDER BY created_at DESC";
        try (Connection conn = DBUtil.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql))
        {
            while (rs.next())
            {
                userList.add(extractUserFromResultSet(rs));
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return userList;
    }

    /**
     * 登录验证
     * @param studentId 学号/工号
     * @param rawPassword 明文密码
     * @return 验证通过返回 User 对象，否则返回 null
     */
    public User login(String studentId, String rawPassword)
    {
        // 先根据学号查询用户
        User user = findByStudentId(studentId);
        if (user == null)
        {
            return null; // 用户不存在
        }

        // 验证密码
        String encryptedPassword = user.getPassword();
        if (EncryptionUtil.verify(rawPassword, encryptedPassword))
        {
            return user;
        }
        return null;
    }

    /**
     * 更新用户信息
     * @param user 用户对象（必须包含 userId）
     * @return 受影响的行数
     */
    public int update(User user)
    {
        String sql = "UPDATE users SET username = ?, department = ?, phone = ?, email = ? WHERE user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getDepartment());
            pstmt.setString(3, user.getPhone());
            pstmt.setString(4, user.getEmail());
            pstmt.setInt(5, user.getUserId());
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 更新用户密码
     * @param userId 用户ID
     * @param newPassword 新密码（明文，内部自动加密）
     * @return 受影响的行数
     */
    public int updatePassword(Integer userId, String newPassword)
    {
        String sql = "UPDATE users SET password = ? WHERE user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, EncryptionUtil.encrypt(newPassword));
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 更新用户状态（启用/禁用）
     * @param userId 用户ID
     * @param status 状态值：active / disabled
     * @return 受影响的行数
     */
    public int updateStatus(Integer userId, String status)
    {
        String sql = "UPDATE users SET status = ? WHERE user_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, status);
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            e.printStackTrace();
            return 0;
        }
    }

    /**
     * 删除用户（物理删除，慎用）
     * @param userId 用户ID
     * @return 受影响的行数
     */
    public int delete(Integer userId)
    {
        String sql = "DELETE FROM users WHERE user_id = ?";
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
     * 统计用户总数
     * @return 用户数量
     */
    public int count()
    {
        String sql = "SELECT COUNT(*) FROM users";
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
     * 从 ResultSet 中提取 User 对象（内部辅助方法）
     */
    private User extractUserFromResultSet(ResultSet rs) throws SQLException
    {
        Integer userId = rs.getInt("user_id");
        String username = rs.getString("username");
        String studentId = rs.getString("student_id");
        String department = rs.getString("department");
        String phone = rs.getString("phone");
        String email = rs.getString("email");
        String password = rs.getString("password");
        String role = rs.getString("role");
        String status = rs.getString("status");
        Timestamp createdAt = rs.getTimestamp("created_at");
        LocalDateTime createdDateTime = createdAt != null ? createdAt.toLocalDateTime() : null;

        return new User(userId, username, studentId, department, phone, email,
                password, role, status, createdDateTime);
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        UserDao userDao = new UserDao();

        // 1. 测试插入用户（注册）
        System.out.println("=== 测试插入用户 ===");
        User newUser = new User(
                "测试用户",
                "20240001",
                "计算机学院",
                "13800138000",
                "test@example.com",
                "123456",          // 明文密码，Dao层会自动加密
                "user",
                "active"
        );
        int result = userDao.insert(newUser);
        System.out.println("插入结果: " + (result > 0 ? "✅ 成功" : "❌ 失败"));

        // 2. 测试根据学号查询
        System.out.println("\n=== 测试根据学号查询 ===");
        User found = userDao.findByStudentId("20240001");
        if (found != null)
        {
            System.out.println("查询结果: " + found);
        }
        else
        {
            System.out.println("❌ 未找到该用户");
        }

        // 3. 测试登录验证
        System.out.println("\n=== 测试登录验证 ===");
        User loginUser = userDao.login("20240001", "123456");
        if (loginUser != null)
        {
            System.out.println("✅ 登录成功！用户: " + loginUser.getUsername());
        }
        else
        {
            System.out.println("❌ 登录失败（账号或密码错误）");
        }

        // 4. 测试登录失败（错误密码）
        System.out.println("\n=== 测试登录失败（错误密码） ===");
        User loginFail = userDao.login("20240001", "wrongpassword");
        if (loginFail != null)
        {
            System.out.println("✅ 登录成功（不应该发生）");
        }
        else
        {
            System.out.println("❌ 登录失败（密码错误，符合预期）");
        }

        // 5. 测试查询所有用户
        System.out.println("\n=== 测试查询所有用户 ===");
        List<User> allUsers = userDao.findAll();
        System.out.println("总用户数: " + allUsers.size());
        for (User u : allUsers)
        {
            System.out.println("  - " + u.getUsername() + " (" + u.getStudentId() + ")");
        }
    }
}