package com.example.lostandfoundsystem.model;

import java.time.LocalDateTime;

/**
 * 寻物启事实体类，对应数据库中的 lost_items 表
 */
public class LostItem
{
    // ========== 状态常量 ==========
    public static final String STATUS_PENDING   = "pending";    // 待审核
    public static final String STATUS_APPROVED  = "approved";   // 已通过
    public static final String STATUS_REJECTED  = "rejected";   // 已驳回
    public static final String STATUS_FOUND     = "found";      // 已找到

    // ========== 字段 ==========
    private Integer lostId;           // 寻物ID（主键，自增）
    private Integer userId;           // 发布者ID（外键）
    private Integer categoryId;       // 分类ID（外键）
    private String itemName;          // 物品名称
    private LocalDateTime lostTime;   // 丢失时间
    private String lostLocation;      // 丢失地点
    private String description;       // 物品描述
    private String imagePath;         // 图片路径
    private Boolean contactVisible;   // 联系方式是否公开（0-否，1-是）
    private String contactInfo;       // 联系方式（电话/邮箱）
    private String status;            // 状态（pending/approved/rejected/found）
    private LocalDateTime createdAt;  // 发布时间

    // ========== 关联对象（用于界面显示，不直接映射数据库字段） ==========
    private String username;          // 发布者姓名（联查时填充）
    private String categoryName;      // 分类名称（联查时填充）

    // ========== 构造方法 ==========

    public LostItem()
    {
    }

    // 插入用构造（不含 lostId 和 createdAt）
    public LostItem(Integer userId, Integer categoryId, String itemName,
                    LocalDateTime lostTime, String lostLocation, String description,
                    String imagePath, Boolean contactVisible, String contactInfo)
    {
        this.userId = userId;
        this.categoryId = categoryId;
        this.itemName = itemName;
        this.lostTime = lostTime;
        this.lostLocation = lostLocation;
        this.description = description;
        this.imagePath = imagePath;
        this.contactVisible = contactVisible;
        this.contactInfo = contactInfo;
        this.status = STATUS_PENDING; // 默认待审核
    }

    // 查询用全参构造
    public LostItem(Integer lostId, Integer userId, Integer categoryId,
                    String itemName, LocalDateTime lostTime, String lostLocation,
                    String description, String imagePath, Boolean contactVisible,
                    String contactInfo, String status, LocalDateTime createdAt)
    {
        this.lostId = lostId;
        this.userId = userId;
        this.categoryId = categoryId;
        this.itemName = itemName;
        this.lostTime = lostTime;
        this.lostLocation = lostLocation;
        this.description = description;
        this.imagePath = imagePath;
        this.contactVisible = contactVisible;
        this.contactInfo = contactInfo;
        this.status = status;
        this.createdAt = createdAt;
    }

    // ========== Getter & Setter ==========

    public Integer getLostId()
    {
        return lostId;
    }

    public void setLostId(Integer lostId)
    {
        this.lostId = lostId;
    }

    public Integer getUserId()
    {
        return userId;
    }

    public void setUserId(Integer userId)
    {
        this.userId = userId;
    }

    public Integer getCategoryId()
    {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId)
    {
        this.categoryId = categoryId;
    }

    public String getItemName()
    {
        return itemName;
    }

    public void setItemName(String itemName)
    {
        this.itemName = itemName;
    }

    public LocalDateTime getLostTime()
    {
        return lostTime;
    }

    public void setLostTime(LocalDateTime lostTime)
    {
        this.lostTime = lostTime;
    }

    public String getLostLocation()
    {
        return lostLocation;
    }

    public void setLostLocation(String lostLocation)
    {
        this.lostLocation = lostLocation;
    }

    public String getDescription()
    {
        return description;
    }

    public void setDescription(String description)
    {
        this.description = description;
    }

    public String getImagePath()
    {
        return imagePath;
    }

    public void setImagePath(String imagePath)
    {
        this.imagePath = imagePath;
    }

    public Boolean getContactVisible()
    {
        return contactVisible;
    }

    public void setContactVisible(Boolean contactVisible)
    {
        this.contactVisible = contactVisible;
    }

    public String getContactInfo()
    {
        return contactInfo;
    }

    public void setContactInfo(String contactInfo)
    {
        this.contactInfo = contactInfo;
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

    public String getCategoryName()
    {
        return categoryName;
    }

    public void setCategoryName(String categoryName)
    {
        this.categoryName = categoryName;
    }

    // ========== 辅助方法 ==========

    /**
     * 获取状态的中文显示名称
     */
    public String getStatusText()
    {
        switch (status)
        {
            case STATUS_PENDING:
                return "待审核";
            case STATUS_APPROVED:
                return "已通过";
            case STATUS_REJECTED:
                return "已驳回";
            case STATUS_FOUND:
                return "已找到";
            default:
                return status;
        }
    }

    @Override
    public String toString()
    {
        return "LostItem{" +
                "lostId=" + lostId +
                ", userId=" + userId +
                ", categoryId=" + categoryId +
                ", itemName='" + itemName + '\'' +
                ", lostTime=" + lostTime +
                ", lostLocation='" + lostLocation + '\'' +
                ", status='" + status + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}