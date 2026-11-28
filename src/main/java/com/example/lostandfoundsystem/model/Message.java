package com.example.lostandfoundsystem.model;

import java.time.LocalDateTime;

/**
 * 站内消息实体类，对应数据库中的 messages 表
 */
public class Message
{
    // ========== 字段 ==========
    private Integer messageId;       // 消息ID（主键，自增）
    private Integer receiverId;      // 接收者ID（外键）
    private String title;            // 消息标题
    private String content;          // 消息内容
    private Boolean isRead;          // 是否已读（0-未读，1-已读）
    private LocalDateTime createdAt; // 发送时间

    // ========== 关联对象（用于界面显示） ==========
    private String receiverUsername; // 接收者姓名
    private String receiverStudentId;// 接收者学号/工号

    // ========== 构造方法 ==========

    public Message()
    {
    }

    // 插入用构造（不含 messageId, isRead, createdAt）
    public Message(Integer receiverId, String title, String content)
    {
        this.receiverId = receiverId;
        this.title = title;
        this.content = content;
        this.isRead = false; // 默认未读
    }

    // 查询用全参构造
    public Message(Integer messageId, Integer receiverId, String title,
                   String content, Boolean isRead, LocalDateTime createdAt)
    {
        this.messageId = messageId;
        this.receiverId = receiverId;
        this.title = title;
        this.content = content;
        this.isRead = isRead;
        this.createdAt = createdAt;
    }

    // ========== Getter & Setter ==========

    public Integer getMessageId()
    {
        return messageId;
    }

    public void setMessageId(Integer messageId)
    {
        this.messageId = messageId;
    }

    public Integer getReceiverId()
    {
        return receiverId;
    }

    public void setReceiverId(Integer receiverId)
    {
        this.receiverId = receiverId;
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

    public Boolean getIsRead()
    {
        return isRead;
    }

    public void setIsRead(Boolean isRead)
    {
        this.isRead = isRead;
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

    public String getReceiverUsername()
    {
        return receiverUsername;
    }

    public void setReceiverUsername(String receiverUsername)
    {
        this.receiverUsername = receiverUsername;
    }

    public String getReceiverStudentId()
    {
        return receiverStudentId;
    }

    public void setReceiverStudentId(String receiverStudentId)
    {
        this.receiverStudentId = receiverStudentId;
    }

    // ========== 辅助方法 ==========

    /**
     * 获取状态的中文显示名称
     */
    public String getStatusText()
    {
        return (isRead != null && isRead) ? "已读" : "未读";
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
        return "Message{" +
                "messageId=" + messageId +
                ", receiverId=" + receiverId +
                ", title='" + title + '\'' +
                ", content='" + content + '\'' +
                ", isRead=" + isRead +
                ", createdAt=" + createdAt +
                '}';
    }
}