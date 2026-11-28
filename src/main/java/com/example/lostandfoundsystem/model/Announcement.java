package com.example.lostandfoundsystem.model;

import java.time.LocalDateTime;

/**
 * 公告实体类，对应数据库中的 announcements 表
 */
public class Announcement
{
    // ========== 字段 ==========
    private Integer announcementId;   // 公告ID（主键，自增）
    private Integer userId;           // 发布管理员ID（外键）
    private String title;             // 公告标题
    private String content;           // 公告内容
    private LocalDateTime createdAt;  // 发布时间

    // ========== 关联对象（用于界面显示） ==========
    private String username;          // 发布者姓名

    // ========== 构造方法 ==========

    public Announcement()
    {
    }

    // 插入用构造（不含 announcementId 和 createdAt）
    public Announcement(Integer userId, String title, String content)
    {
        this.userId = userId;
        this.title = title;
        this.content = content;
    }

    // 查询用全参构造
    public Announcement(Integer announcementId, Integer userId, String title,
                        String content, LocalDateTime createdAt)
    {
        this.announcementId = announcementId;
        this.userId = userId;
        this.title = title;
        this.content = content;
        this.createdAt = createdAt;
    }

    // ========== Getter & Setter ==========

    public Integer getAnnouncementId()
    {
        return announcementId;
    }

    public void setAnnouncementId(Integer announcementId)
    {
        this.announcementId = announcementId;
    }

    public Integer getUserId()
    {
        return userId;
    }

    public void setUserId(Integer userId)
    {
        this.userId = userId;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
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

    // ========== 辅助方法 ==========

    /**
     * 获取内容摘要（用于列表显示，截取前30个字符）
     */
    public String getContentSummary()
    {
        if (content == null || content.isEmpty())
        {
            return "";
        }
        if (content.length() <= 30)
        {
            return content;
        }
        return content.substring(0, 30) + "...";
    }

    @Override
    public String toString()
    {
        return "Announcement{" +
                "announcementId=" + announcementId +
                ", userId=" + userId +
                ", title='" + title + '\'' +
                ", content='" + content + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}