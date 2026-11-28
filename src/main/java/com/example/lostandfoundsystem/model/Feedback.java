package com.example.lostandfoundsystem.model;

import java.time.LocalDateTime;

/**
 * 留言反馈实体类，对应数据库中的 feedbacks 表
 */
public class Feedback
{
    // ========== 状态常量 ==========
    public static final String STATUS_UNREAD  = "unread";   // 未读/未回复
    public static final String STATUS_REPLIED = "replied";  // 已回复

    // ========== 字段 ==========
    private Integer feedbackId;      // 反馈ID（主键，自增）
    private Integer userId;          // 提交用户ID（外键）
    private String content;          // 反馈内容
    private String status;           // 状态（unread/replied）
    private LocalDateTime createdAt; // 提交时间
    private String replyContent;  // 管理员回复内容

    // ========== 关联对象（用于界面显示） ==========
    private String username;         // 提交者姓名
    private String studentId;        // 提交者学号/工号
    private String phone;            // 提交者电话

    // ========== 构造方法 ==========

    public Feedback()
    {
    }

    // 插入用构造（不含 feedbackId 和 createdAt）
    public Feedback(Integer userId, String content)
    {
        this.userId = userId;
        this.content = content;
        this.status = STATUS_UNREAD; // 默认未读
    }

    // 查询用全参构造
    public Feedback(Integer feedbackId, Integer userId, String content,
                    String status, LocalDateTime createdAt , String replyContent)
    {
        this.feedbackId = feedbackId;
        this.userId = userId;
        this.content = content;
        this.status = status;
        this.createdAt = createdAt;
        this.replyContent=replyContent;
    }

    // ========== Getter & Setter ==========

    public Integer getFeedbackId()
    {
        return feedbackId;
    }

    public void setFeedbackId(Integer feedbackId)
    {
        this.feedbackId = feedbackId;
    }

    public Integer getUserId()
    {
        return userId;
    }

    public void setUserId(Integer userId)
    {
        this.userId = userId;
    }

    public String getContent()
    {
        return content;
    }

    public void setContent(String content)
    {
        this.content = content;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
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

    public String getPhone()
    {
        return phone;
    }

    public void setPhone(String phone)
    {
        this.phone = phone;
    }

    public String getReplyContent()
    {
        return replyContent;
    }

    public void setReplyContent(String replyContent)
    {
        this.replyContent = replyContent;
    }

    // ========== 辅助方法 ==========

    /**
     * 获取状态的中文显示名称
     */
    public String getStatusText()
    {
        if (STATUS_UNREAD.equals(status))
        {
            return "待回复";
        }
        else if (STATUS_REPLIED.equals(status))
        {
            return "已回复";
        }
        return status;
    }

    /**
     * 判断是否已回复
     */
    public boolean isReplied()
    {
        return STATUS_REPLIED.equals(status);
    }

    /**
     * 获取内容摘要（用于列表显示）
     */
    public String getContentSummary()
    {
        if (content == null || content.isEmpty())
        {
            return "";
        }
        if (content.length() <= 50)
        {
            return content;
        }
        return content.substring(0, 50) + "...";
    }

    @Override
    public String toString()
    {
        return "Feedback{" +
                "feedbackId=" + feedbackId +
                ", userId=" + userId +
                ", content='" + content + '\'' +
                ", status='" + status + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}