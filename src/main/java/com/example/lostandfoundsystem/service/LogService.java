package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.dao.LogDao;
import com.example.lostandfoundsystem.dao.UserDao;
import com.example.lostandfoundsystem.model.Log;
import com.example.lostandfoundsystem.model.User;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 操作日志服务
 * 提供各类操作的便捷日志记录方法，以及日志查询功能
 */
public class LogService
{
    private final LogDao logDao = new LogDao();

    // ========== 记录日志的便捷方法（供其他 Service 调用） ==========

    /**
     * 记录登录日志
     */
    public void logLogin(User user)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + "(" + user.getStudentId() + ") 登录了系统";
        logDao.log(user.getUserId(), Log.ACTION_LOGIN, content);
    }

    /**
     * 记录登出日志
     */
    public void logLogout(User user)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + "(" + user.getStudentId() + ") 登出了系统";
        logDao.log(user.getUserId(), Log.ACTION_LOGOUT, content);
    }

    /**
     * 记录注册日志
     */
    public void logRegister(User user)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + "(" + user.getStudentId() + ") 注册了账号";
        logDao.log(user.getUserId(), Log.ACTION_REGISTER, content);
    }

    /**
     * 记录发布寻物日志
     */
    public void logPublishLost(User user, Integer lostId, String itemName)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + " 发布了寻物启事：" + itemName + "(ID:" + lostId + ")";
        logDao.log(user.getUserId(), Log.ACTION_PUBLISH_LOST, content);
    }

    /**
     * 记录发布招领日志
     */
    public void logPublishFound(User user, Integer foundId, String itemName)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + " 发布了招领启事：" + itemName + "(ID:" + foundId + ")";
        logDao.log(user.getUserId(), Log.ACTION_PUBLISH_FOUND, content);
    }

    /**
     * 记录修改寻物日志
     */
    public void logUpdateLost(User user, Integer lostId, String itemName)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + " 修改了寻物启事：" + itemName + "(ID:" + lostId + ")";
        logDao.log(user.getUserId(), Log.ACTION_UPDATE_LOST, content);
    }

    /**
     * 记录修改招领日志
     */
    public void logUpdateFound(User user, Integer foundId, String itemName)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + " 修改了招领启事：" + itemName + "(ID:" + foundId + ")";
        logDao.log(user.getUserId(), Log.ACTION_UPDATE_FOUND, content);
    }

    /**
     * 记录删除寻物日志
     */
    public void logDeleteLost(User user, Integer lostId, String itemName)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + " 删除了寻物启事：" + itemName + "(ID:" + lostId + ")";
        logDao.log(user.getUserId(), Log.ACTION_DELETE_LOST, content);
    }

    /**
     * 记录删除招领日志
     */
    public void logDeleteFound(User user, Integer foundId, String itemName)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + " 删除了招领启事：" + itemName + "(ID:" + foundId + ")";
        logDao.log(user.getUserId(), Log.ACTION_DELETE_FOUND, content);
    }

    /**
     * 记录审核寻物日志
     * @param user 审核管理员
     * @param lostId 寻物ID
     * @param itemName 物品名称
     * @param approved true-通过, false-驳回
     * @param reason 驳回原因（驳回时填写）
     */
    public void logAuditLost(User user, Integer lostId, String itemName,
                             boolean approved, String reason)
    {
        if (user == null) return;
        String status = approved ? "通过" : "驳回";
        String content = "管理员 " + user.getUsername() + " " + status + "了寻物启事：" +
                itemName + "(ID:" + lostId + ")" +
                (approved ? "" : "，原因：" + reason);
        logDao.log(user.getUserId(), Log.ACTION_AUDIT_LOST, content);
    }

    /**
     * 记录审核招领日志
     */
    public void logAuditFound(User user, Integer foundId, String itemName,
                              boolean approved, String reason)
    {
        if (user == null) return;
        String status = approved ? "通过" : "驳回";
        String content = "管理员 " + user.getUsername() + " " + status + "了招领启事：" +
                itemName + "(ID:" + foundId + ")" +
                (approved ? "" : "，原因：" + reason);
        logDao.log(user.getUserId(), Log.ACTION_AUDIT_FOUND, content);
    }

    /**
     * 记录审核认领日志
     */
    public void logAuditClaim(User user, Integer claimId, String itemName,
                              boolean approved, String reason)
    {
        if (user == null) return;
        String status = approved ? "通过" : "驳回";
        String content = "管理员 " + user.getUsername() + " " + status + "了认领申请：" +
                itemName + "(申请ID:" + claimId + ")" +
                (approved ? "" : "，原因：" + reason);
        logDao.log(user.getUserId(), Log.ACTION_AUDIT_CLAIM, content);
    }

    /**
     * 记录申请认领日志
     */
    public void logClaimItem(User user, Integer claimId, String itemName)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + " 申请认领物品：" + itemName + "(申请ID:" + claimId + ")";
        logDao.log(user.getUserId(), Log.ACTION_CLAIM_ITEM, content);
    }

    /**
     * 记录归还物品日志（招领发布者标记已归还）
     */
    public void logReturnItem(User user, Integer foundId, String itemName)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + " 标记招领启事为已归还：" + itemName + "(ID:" + foundId + ")";
        logDao.log(user.getUserId(), Log.ACTION_RETURN_ITEM, content);
    }

    /**
     * 记录删除用户日志（管理员操作）
     */
    public void logDeleteUser(User admin, User targetUser)
    {
        if (admin == null || targetUser == null) return;
        String content = "管理员 " + admin.getUsername() + " 删除了用户：" +
                targetUser.getUsername() + "(" + targetUser.getStudentId() + ")";
        logDao.log(admin.getUserId(), Log.ACTION_DELETE_USER, content);
    }

    /**
     * 记录禁用用户日志（管理员操作）
     */
    public void logDisableUser(User admin, User targetUser)
    {
        if (admin == null || targetUser == null) return;
        String content = "管理员 " + admin.getUsername() + " 禁用了用户：" +
                targetUser.getUsername() + "(" + targetUser.getStudentId() + ")";
        logDao.log(admin.getUserId(), Log.ACTION_DISABLE_USER, content);
    }

    /**
     * 记录启用用户日志（管理员操作）
     */
    public void logEnableUser(User admin, User targetUser)
    {
        if (admin == null || targetUser == null) return;
        String content = "管理员 " + admin.getUsername() + " 启用了用户：" +
                targetUser.getUsername() + "(" + targetUser.getStudentId() + ")";
        logDao.log(admin.getUserId(), Log.ACTION_ENABLE_USER, content);
    }

    /**
     * 记录导出 Excel 日志
     */
    public void logExportExcel(User user, String fileName)
    {
        if (user == null) return;
        String content = "用户 " + user.getUsername() + " 导出了数据文件：" + fileName;
        logDao.log(user.getUserId(), Log.ACTION_EXPORT_EXCEL, content);
    }

    /**
     * 记录备份数据库日志（系统操作，无用户ID）
     */
    public void logBackupDb(String backupFileName)
    {
        String content = "系统自动备份数据库完成，备份文件：" + backupFileName;
        logDao.logSystem(Log.ACTION_BACKUP_DB, content);
    }

    /**
     * 记录自定义操作日志（通用方法）
     * @param user 操作用户（可为 null）
     * @param action 操作类型（使用 Log 类中的常量）
     * @param content 操作内容
     */
    public void logCustom(User user, String action, String content)
    {
        if (user != null)
        {
            logDao.log(user.getUserId(), action, content);
        }
        else
        {
            logDao.logSystem(action, content);
        }
    }

    // ========== 查询方法 ==========

    /**
     * 查询所有日志（管理员审计）
     */
    public List<Log> findAll()
    {
        return logDao.findAll();
    }

    /**
     * 按用户ID查询日志
     */
    public List<Log> findByUserId(Integer userId)
    {
        return logDao.findByUserId(userId);
    }

    /**
     * 按操作类型查询日志
     */
    public List<Log> findByAction(String action)
    {
        return logDao.findByAction(action);
    }

    /**
     * 按时间段查询日志
     */
    public List<Log> findByTimeRange(LocalDateTime start, LocalDateTime end)
    {
        return logDao.findByTimeRange(start, end);
    }

    /**
     * 组合条件查询日志
     */
    public List<Log> findByFilters(Integer userId, String action,
                                   LocalDateTime start, LocalDateTime end)
    {
        return logDao.findByFilters(userId, action, start, end);
    }

    /**
     * 查询最新 N 条日志
     */
    public List<Log> findLatest(int limit)
    {
        return logDao.findLatest(limit);
    }

    // ========== 统计方法 ==========

    /**
     * 统计日志总数
     */
    public int count()
    {
        return logDao.count();
    }

    /**
     * 统计某用户的操作日志数
     */
    public int countByUserId(Integer userId)
    {
        return logDao.countByUserId(userId);
    }

    /**
     * 统计某操作类型的日志数
     */
    public int countByAction(String action)
    {
        return logDao.countByAction(action);
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        LogService service = new LogService();
        UserDao userService = new UserDao();

        // 获取测试用户（学号 20240001）
        User testUser = userService.findByStudentId("20240001");
        if (testUser == null)
        {
            System.out.println("❌ 请先运行 UserDao 创建测试用户（学号: 20240001）");
            return;
        }

        System.out.println("=== 测试 LogService 便捷日志记录 ===");

        // 1. 记录各类操作日志
        service.logLogin(testUser);
        System.out.println("✅ 记录登录日志");

        service.logRegister(testUser);
        System.out.println("✅ 记录注册日志");

        service.logPublishLost(testUser, 1, "黑色双肩包");
        System.out.println("✅ 记录发布寻物日志");

        service.logPublishFound(testUser, 1, "蓝色校园卡");
        System.out.println("✅ 记录发布招领日志");

        service.logAuditFound(testUser, 1, "蓝色校园卡", true, "");
        System.out.println("✅ 记录审核招领日志（通过）");

        service.logAuditLost(testUser, 1, "黑色双肩包", false, "图片不清晰，请重新上传");
        System.out.println("✅ 记录审核寻物日志（驳回）");

        service.logClaimItem(testUser, 1, "蓝色校园卡");
        System.out.println("✅ 记录申请认领日志");

        service.logReturnItem(testUser, 1, "蓝色校园卡");
        System.out.println("✅ 记录归还物品日志");

        service.logExportExcel(testUser, "lost_items_20260715.xlsx");
        System.out.println("✅ 记录导出Excel日志");

        service.logBackupDb("backup_20260715.sql");
        System.out.println("✅ 记录系统备份日志");

        // 2. 查询所有日志
        System.out.println("\n=== 查询所有日志 ===");
        List<Log> all = service.findAll();
        System.out.println("总日志数: " + all.size());
        for (Log log : all.stream().limit(10).collect(Collectors.toList()))
        {
            String userInfo = (log.getUsername() != null) ?
                    log.getUsername() : "[系统]";
            System.out.println("  - " + log.getActionText() +
                    " | " + userInfo +
                    " | " + log.getContent());
        }

        // 3. 按用户查询
        System.out.println("\n=== 按用户查询 ===");
        List<Log> userLogs = service.findByUserId(testUser.getUserId());
        System.out.println("用户 " + testUser.getUsername() + " 的日志数: " + userLogs.size());

        // 4. 按操作类型查询
        System.out.println("\n=== 按操作类型查询 (LOGIN) ===");
        List<Log> loginLogs = service.findByAction(Log.ACTION_LOGIN);
        System.out.println("登录操作日志数: " + loginLogs.size());

        // 5. 组合条件查询
        System.out.println("\n=== 组合条件查询 (用户ID + 操作类型) ===");
        List<Log> filtered = service.findByFilters(
                testUser.getUserId(),
                Log.ACTION_PUBLISH_LOST,
                null,
                null
        );
        System.out.println("发布寻物操作数: " + filtered.size());

        // 6. 查询最新5条
        System.out.println("\n=== 查询最新5条日志 ===");
        List<Log> latest = service.findLatest(5);
        for (Log log : latest)
        {
            System.out.println("  - " + log.getActionText() + ": " + log.getContent());
        }

        // 7. 统计信息
        System.out.println("\n=== 统计信息 ===");
        System.out.println("总日志数: " + service.count());
        System.out.println("登录操作数: " + service.countByAction(Log.ACTION_LOGIN));
        System.out.println("发布寻物操作数: " + service.countByAction(Log.ACTION_PUBLISH_LOST));

        // 8. 清理测试数据（删除本次测试产生的日志）
        System.out.println("\n=== 清理测试数据 ===");
        String[] testContents = {
                "登录了系统",
                "注册了账号",
                "发布了寻物启事",
                "发布了招领启事",
                "审核招领日志",
                "审核寻物日志",
                "申请认领物品",
                "标记招领启事为已归还",
                "导出了数据文件",
                "系统自动备份数据库完成"
        };
        int deletedCount = 0;
        List<Log> allLogs = service.findAll();
        for (Log log : allLogs)
        {
            for (String testContent : testContents)
            {
                if (log.getContent() != null && log.getContent().contains(testContent))
                {
                    int result = new LogDao().delete(log.getLogId());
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
        System.out.println("\n最终日志数: " + service.count());

        System.out.println("\n测试完成！");
    }
}