package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.dao.UserDao;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.util.EncryptionUtil;

import java.util.List;

/**
 * 用户管理服务
 * 提供注册、登录、个人信息管理、密码修改、管理员用户管理等功能
 */
public class UserService
{
    private final UserDao userDao = new UserDao();
    private final LogService logService = new LogService();

    // ========== 注册 ==========

    /**
     * 用户注册
     * @param user 用户对象（含用户名、学号、院系、电话、邮箱、密码）
     * @return 注册成功返回 true，失败（学号已存在）返回 false
     */
    public boolean register(User user)
    {
        // 检查学号是否已被注册
        if (userDao.findByStudentId(user.getStudentId()) != null)
        {
            return false;
        }


        // 设置默认值
        if (user.getRole() == null || user.getRole().isEmpty())
        {
            user.setRole("user");
        }
        if (user.getStatus() == null || user.getStatus().isEmpty())
        {
            user.setStatus("active");
        }

        int result = userDao.insert(user);
        if (result > 0)
        {
            // 获取刚注册的完整用户信息（含自增ID）
            User registeredUser = userDao.findByStudentId(user.getStudentId());
            logService.logRegister(registeredUser);
            return true;
        }
        return false;
    }

    // ========== 登录 ==========

    /**
     * 用户登录验证
     * @param studentId 学号/工号
     * @param rawPassword 明文密码
     * @return 登录成功返回 User 对象，失败返回 null
     *         失败原因可通过返回 null 区分，或直接返回 User 对象并检查其状态
     */
    public User login(String studentId, String rawPassword)
    {
        User user = userDao.findByStudentId(studentId);
        if (user == null)
        {
            return null; // 用户不存在
        }

        // 检查账号是否被禁用
        if ("disabled".equals(user.getStatus()))
        {
            return null; // 账号已被禁用
        }

        // 验证密码
        if (EncryptionUtil.verify(rawPassword, user.getPassword()))
        {
            // 登录成功，记录日志
            logService.logLogin(user);
            return user;
        }
        return null; // 密码错误
    }

    // ========== 查询个人信息 ==========

    /**
     * 根据用户ID查询用户
     */
    public User findById(Integer userId)
    {
        return userDao.findById(userId);
    }

    /**
     * 根据学号/工号查询用户
     */
    public User findByStudentId(String studentId)
    {
        return userDao.findByStudentId(studentId);
    }

    /**
     * 查询所有用户（管理员专用）
     */
    public List<User> findAll()
    {
        return userDao.findAll();
    }

    // ========== 修改个人信息 ==========

    /**
     * 用户修改个人信息（姓名、院系、电话、邮箱）
     * @param user 用户对象（必须包含 userId）
     * @return 是否成功
     */
    public boolean updateProfile(User user)
    {
        User existing = userDao.findById(user.getUserId());
        if (existing == null)
        {
            return false;
        }

        int result = userDao.update(user);
        if (result > 0)
        {
            logService.logCustom(user, "UPDATE_PROFILE",
                    "用户 " + user.getUsername() + " 修改了个人信息");
            return true;
        }
        return false;
    }

    /**
     * 用户修改密码
     * @param userId 用户ID
     * @param oldPassword 旧密码（明文）
     * @param newPassword 新密码（明文）
     * @return 修改成功返回 true
     *         密码错误返回 false
     */
    public boolean changePassword(Integer userId, String oldPassword, String newPassword)
    {
        User user = userDao.findById(userId);
        if (user == null)
        {
            return false;
        }

        // 验证旧密码
        if (!EncryptionUtil.verify(oldPassword, user.getPassword()))
        {
            return false;
        }

        // 加密新密码并更新
        int result = userDao.updatePassword(userId, newPassword);
        if (result > 0)
        {
            logService.logCustom(user, "CHANGE_PASSWORD",
                    "用户 " + user.getUsername() + " 修改了登录密码");
            return true;
        }
        return false;
    }

    // ========== 管理员 - 用户管理 ==========

    /**
     * 管理员禁用用户
     * @param admin 管理员对象（用于日志记录）
     * @param targetUserId 被禁用的用户ID
     * @return 是否成功
     */
    public boolean disableUser(User admin, Integer targetUserId)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        User target = userDao.findById(targetUserId);
        if (target == null)
        {
            return false;
        }

        // 不能禁用管理员自己
        if (targetUserId.equals(admin.getUserId()))
        {
            return false;
        }

        int result = userDao.updateStatus(targetUserId, "disabled");
        if (result > 0)
        {
            logService.logDisableUser(admin, target);
            return true;
        }
        return false;
    }

    /**
     * 管理员启用用户
     * @param admin 管理员对象（用于日志记录）
     * @param targetUserId 被启用的用户ID
     * @return 是否成功
     */
    public boolean enableUser(User admin, Integer targetUserId)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        User target = userDao.findById(targetUserId);
        if (target == null)
        {
            return false;
        }

        int result = userDao.updateStatus(targetUserId, "active");
        if (result > 0)
        {
            logService.logEnableUser(admin, target);
            return true;
        }
        return false;
    }

    /**
     * 管理员重置用户密码
     * @param admin 管理员对象（用于日志记录）
     * @param targetUserId 被重置密码的用户ID
     * @param newPassword 新密码（明文）
     * @return 是否成功
     */
    public boolean resetPassword(User admin, Integer targetUserId, String newPassword)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        User target = userDao.findById(targetUserId);
        if (target == null)
        {
            return false;
        }

        int result = userDao.updatePassword(targetUserId, newPassword);
        if (result > 0)
        {
            logService.logCustom(admin, "RESET_PASSWORD",
                    "管理员 " + admin.getUsername() + " 重置了用户 " +
                            target.getUsername() + "(" + target.getStudentId() + ") 的密码");
            return true;
        }
        return false;
    }

    /**
     * 管理员删除用户（物理删除，慎用）
     * @param admin 管理员对象（用于日志记录）
     * @param targetUserId 被删除的用户ID
     * @return 是否成功
     */
    public boolean deleteUser(User admin, Integer targetUserId)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        User target = userDao.findById(targetUserId);
        if (target == null)
        {
            return false;
        }

        // 不能删除管理员自己
        if (targetUserId.equals(admin.getUserId()))
        {
            return false;
        }

        int result = userDao.delete(targetUserId);
        if (result > 0)
        {
            logService.logDeleteUser(admin, target);
            return true;
        }
        return false;
    }

    // ========== 辅助方法 ==========

    /**
     * 判断用户是否为管理员
     */
    public boolean isAdmin(User user)
    {
        return user != null && "admin".equals(user.getRole());
    }

    /**
     * 判断用户是否处于激活状态
     */
    public boolean isActive(User user)
    {
        return user != null && "active".equals(user.getStatus());
    }

    /**
     * 获取用户总数
     */
    public int count()
    {
        return userDao.count();
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        UserService service = new UserService();

        // 测试数据：用一个新的学号测试注册
        String testStudentId = "20240999";
        String testPassword = "123456";

        System.out.println("=== 测试用户注册 ===");

        // 1. 构造新用户
        User newUser = new User(
                "测试用户",
                testStudentId,
                "计算机学院",
                "13888888888",
                "test999@example.com",
                testPassword,
                "user",
                "active"
        );

        boolean regResult = service.register(newUser);
        if (regResult)
        {
            System.out.println("✅ 注册成功");
        }
        else
        {
            // 如果已存在，尝试查询并跳过
            System.out.println("⚠️ 注册失败（可能该学号已存在），继续测试...");
        }

        // 2. 测试登录（正确的密码）
        System.out.println("\n=== 测试登录（正确密码）===");
        User loggedIn = service.login(testStudentId, testPassword);
        if (loggedIn != null)
        {
            System.out.println("✅ 登录成功，用户: " + loggedIn.getUsername() +
                    "，角色: " + loggedIn.getRole());
        }
        else
        {
            System.out.println("❌ 登录失败");
        }

        // 3. 测试登录（错误的密码）
        System.out.println("\n=== 测试登录（错误密码）===");
        User loginFail = service.login(testStudentId, "wrongpassword");
        if (loginFail == null)
        {
            System.out.println("✅ 登录失败（密码错误，符合预期）");
        }
        else
        {
            System.out.println("❌ 登录成功（不应发生）");
        }

        // 4. 测试根据学号查询
        System.out.println("\n=== 测试根据学号查询 ===");
        User found = service.findByStudentId(testStudentId);
        if (found != null)
        {
            System.out.println("查询结果: " + found.getUsername() +
                    "(" + found.getStudentId() + ")");
        }
        else
        {
            System.out.println("未找到用户");
        }

        // 5. 测试查询所有用户
        System.out.println("\n=== 测试查询所有用户 ===");
        List<User> allUsers = service.findAll();
        System.out.println("总用户数: " + allUsers.size());

        // 6. 测试修改密码（需要先有用户）
        if (found != null)
        {
            System.out.println("\n=== 测试修改密码 ===");
            boolean pwdResult = service.changePassword(
                    found.getUserId(),
                    testPassword,
                    "new123456"
            );
            System.out.println("修改密码结果: " + (pwdResult ? "✅ 成功" : "❌ 失败"));

            // 验证新密码登录
            System.out.println("\n=== 验证新密码登录 ===");
            User loginNewPwd = service.login(testStudentId, "new123456");
            System.out.println("新密码登录结果: " + (loginNewPwd != null ? "✅ 成功" : "❌ 失败"));

            // 为了方便后续测试，把密码改回原始密码
            service.changePassword(found.getUserId(), "new123456", testPassword);
            System.out.println("密码已改回原值");
        }

        // 7. 测试管理员功能（需要创建一个管理员账号或使用已有的）
        System.out.println("\n=== 测试管理员禁用用户 ===");
        // 使用学号 20240001 作为管理员（如果在 UserDao 测试中创建了该用户）
        User adminUser = service.findByStudentId("20240002");
        if (adminUser != null && "admin".equals(adminUser.getRole()))
        {
            // 如果测试用户存在，尝试禁用它
            User testTarget = service.findByStudentId(testStudentId);
            if (testTarget != null && !testTarget.getUserId().equals(adminUser.getUserId()))
            {
                boolean disableResult = service.disableUser(adminUser, testTarget.getUserId());
                System.out.println("禁用用户结果: " + (disableResult ? "✅ 成功" : "❌ 失败"));

                // 验证被禁用后无法登录
                User disabledLogin = service.login(testStudentId, testPassword);
                System.out.println("被禁用用户登录结果: " + (disabledLogin == null ? "✅ 登录失败（符合预期）" : "❌ 登录成功（不应发生）"));

                // 重新启用
                boolean enableResult = service.enableUser(adminUser, testTarget.getUserId());
                System.out.println("重新启用结果: " + (enableResult ? "✅ 成功" : "❌ 失败"));

                // 验证启用后可以登录
                User enabledLogin = service.login(testStudentId, testPassword);
                System.out.println("启用后登录结果: " + (enabledLogin != null ? "✅ 成功" : "❌ 失败"));
            }
            else
            {
                System.out.println("⚠️ 跳过管理员测试（目标用户不存在或与管理员相同）");
            }
        }
        else
        {
            System.out.println("⚠️ 跳过管理员测试（未找到管理员账号 20240002，请先创建管理员用户）");
            System.out.println("提示：可以运行 UserDao 的测试创建该用户，或手动在数据库中设置 role='admin'");
        }

        // 8. 清理测试数据（删除注册的测试用户）
        System.out.println("\n=== 清理测试数据 ===");
        User testUser = service.findByStudentId(testStudentId);
        if (testUser != null)
        {
            // 只有管理员才能删除用户，这里直接使用 UserDao 删除（或者找管理员）
            // 为避免复杂，直接用 DAO 删除（仅测试环境）
            User adminForDelete = service.findByStudentId("20240002");
            if (adminForDelete != null)
            {
                boolean deleted = service.deleteUser(adminForDelete, testUser.getUserId());
                System.out.println("删除测试用户结果: " + (deleted ? "✅ 成功" : "❌ 失败"));
            }
            else
            {
                // 如果管理员不存在，直接使用 DAO 删除（测试环境兜底）
                int result = new UserDao().delete(testUser.getUserId());
                System.out.println("删除测试用户结果（直接DAO）: " + (result > 0 ? "✅ 成功" : "❌ 失败"));
            }
        }

        System.out.println("\n测试完成！");
    }
}