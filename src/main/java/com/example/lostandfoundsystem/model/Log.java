package com.example.lostandfoundsystem.model;

import java.time.LocalDateTime;

/**
 * 操作日志实体类，对应数据库中的 logs 表
 *
 * 操作类型建议常量（用于 action 字段）：
 * - LOGIN         登录
 * - LOGOUT        登出
 * - REGISTER      注册
 * - PUBLISH_LOST  发布寻物
 * - PUBLISH_FOUND 发布招领
 * - UPDATE_LOST   修改寻物
 * - UPDATE_FOUND  修改招领
 * - DELETE_LOST   删除寻物
 * - DELETE_FOUND  删除招领
 * - AUDIT_LOST    审核寻物
 * - AUDIT_FOUND   审核招领
 * - AUDIT_CLAIM   审核认领
 * - CLAIM_ITEM    申请认领
 * - RETURN_ITEM   归还物品
 * - DELETE_USER   删除用户
 * - DISABLE_USER  禁用用户
 * - ENABLE_USER   启用用户
 * - EXPORT_EXCEL  导出Excel
 * - BACKUP_DB     备份数据库
 */
public class Log
{
    // ========== 常用操作类型常量 ==========
    public static final String ACTION_LOGIN          = "LOGIN";
    public static final String ACTION_LOGOUT         = "LOGOUT";
    public static final String ACTION_REGISTER       = "REGISTER";
    public static final String ACTION_PUBLISH_LOST   = "PUBLISH_LOST";
    public static final String ACTION_PUBLISH_FOUND  = "PUBLISH_FOUND";
    public static final String ACTION_UPDATE_LOST    = "UPDATE_LOST";
    public static final String ACTION_UPDATE_FOUND   = "UPDATE_FOUND";
    public static final String ACTION_DELETE_LOST    = "DELETE_LOST";
    public static final String ACTION_DELETE_FOUND   = "DELETE_FOUND";
    public static final String ACTION_AUDIT_LOST     = "AUDIT_LOST";
    public static final String ACTION_AUDIT_FOUND    = "AUDIT_FOUND";
    public static final String ACTION_AUDIT_CLAIM    = "AUDIT_CLAIM";
    public static final String ACTION_CLAIM_ITEM     = "CLAIM_ITEM";
    public static final String ACTION_RETURN_ITEM    = "RETURN_ITEM";
    public static final String ACTION_DELETE_USER    = "DELETE_USER";
    public static final String ACTION_DISABLE_USER   = "DISABLE_USER";
    public static final String ACTION_ENABLE_USER    = "ENABLE_USER";
    public static final String ACTION_EXPORT_EXCEL   = "EXPORT_EXCEL";
    public static final String ACTION_BACKUP_DB      = "BACKUP_DB";

    // ========== 字段 ==========
    private Integer logId;           // 日志ID（主键，自增）
    private Integer userId;          // 操作用户ID（外键，可为空，如系统自动操作）
    private String action;           // 操作类型（如：LOGIN, PUBLISH_LOST, AUDIT_CLAIM）
    private String content;          // 操作内容详情（如：用户张三登录了系统）
    private LocalDateTime createdAt; // 操作时间

    // ========== 关联对象（用于界面显示） ==========
    private String username;         // 操作用户姓名
    private String studentId;        // 操作用户学号/工号

    // ========== 构造方法 ==========

    public Log()
    {
    }

    // 插入用构造（不含 logId 和 createdAt）
    public Log(Integer userId, String action, String content)
    {
        this.userId = userId;
        this.action = action;
        this.content = content;
    }

    // 查询用全参构造
    public Log(Integer logId, Integer userId, String action,
               String content, LocalDateTime createdAt)
    {
        this.logId = logId;
        this.userId = userId;
        this.action = action;
        this.content = content;
        this.createdAt = createdAt;
    }

    // ========== Getter & Setter ==========

    public Integer getLogId()
    {
        return logId;
    }

    public void setLogId(Integer logId)
    {
        this.logId = logId;
    }

    public Integer getUserId()
    {
        return userId;
    }

    public void setUserId(Integer userId)
    {
        this.userId = userId;
    }

    public String getAction()
    {
        return action;
    }

    public void setAction(String action)
    {
        this.action = action;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public LocalDateTime getCreatedAt()
    {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt)
    {
        this.createdAt = createdAt;
    }

    // ========== 关联对象的 Getter & Setter ==========

    public String getUsername()
    {
        return username;
    }

    public void setUsername(String username)
    {
        this.username = username;
    }

    public String getStudentId()
    {
        return studentId;
    }

    public void setStudentId(String studentId)
    {
        this.studentId = studentId;
    }

    // ========== 辅助方法 ==========

    /**
     * 获取操作类型的中文显示名称
     */
    public String getActionText()
    {
        switch (action)
        {
            case ACTION_LOGIN:
                return "登录";
            case ACTION_LOGOUT:
                return "登出";
            case ACTION_REGISTER:
                return "注册";
            case ACTION_PUBLISH_LOST:
                return "发布寻物";
            case ACTION_PUBLISH_FOUND:
                return "发布招领";
            case ACTION_UPDATE_LOST:
                return "修改寻物";
            case ACTION_UPDATE_FOUND:
                return "修改招领";
            case ACTION_DELETE_LOST:
                return "删除寻物";
            case ACTION_DELETE_FOUND:
                return "删除招领";
            case ACTION_AUDIT_LOST:
                return "审核寻物";
            case ACTION_AUDIT_FOUND:
                return "审核招领";
            case ACTION_AUDIT_CLAIM:
                return "审核认领";
            case ACTION_CLAIM_ITEM:
                return "申请认领";
            case ACTION_RETURN_ITEM:
                return "归还物品";
            case ACTION_DELETE_USER:
                return "删除用户";
            case ACTION_DISABLE_USER:
                return "禁用用户";
            case ACTION_ENABLE_USER:
                return "启用用户";
            case ACTION_EXPORT_EXCEL:
                return "导出Excel";
            case ACTION_BACKUP_DB:
                return "备份数据库";
            default:
                return action;
        }
    }

    @Override
    public String toString()
    {
        return "Log{" +
                "logId=" + logId +
                ", userId=" + userId +
                ", action='" + action + '\'' +
                ", content='" + content + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}