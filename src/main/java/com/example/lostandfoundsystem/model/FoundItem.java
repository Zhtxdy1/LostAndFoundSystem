package com.example.lostandfoundsystem.model;

import java.time.LocalDateTime;

/**
 * 招领启事实体类，对应数据库中的 found_items 表
 */
public class FoundItem
{
    // ========== 状态常量 ==========
    public static final String STATUS_PENDING   = "pending";    // 待审核
    public static final String STATUS_APPROVED  = "approved";   // 已通过（待认领）
    public static final String STATUS_CLAIMED   = "claimed";    // 已认领（等待归还确认）
    public static final String STATUS_RETURNED  = "returned";   // 已归还（闭环）
    public static final String STATUS_EXPIRED   = "expired";    // 已过期（超时自动归档）
    public static final String STATUS_REJECTED  = "rejected";   // 已驳回

    // ========== 字段 ==========
    private Integer foundId;          // 招领ID（主键，自增）
    private Integer userId;           // 发布者ID（外键）
    private Integer categoryId;       // 分类ID（外键）
    private String itemName;          // 物品名称
    private LocalDateTime foundTime;  // 捡拾时间
    private String foundLocation;     // 捡拾地点
    private String storageLocation;   // 暂存位置（如：二食堂值班室）
    private String description;       // 物品描述/特征
    private String imagePath;         // 图片路径（必须上传）
    private String contactInfo;       // 联系方式（强制隐藏，审核通过后对申请人可见）
    private String status;            // 状态
    private LocalDateTime createdAt;  // 发布时间

    // ========== 关联对象（用于界面显示，不直接映射数据库字段） ==========
    private String username;          // 发布者姓名
    private String categoryName;      // 分类名称

    // ========== 构造方法 ==========

    public FoundItem()
    {
    }

    // 插入用构造（不含 foundId 和 createdAt）
    public FoundItem(Integer userId, Integer categoryId, String itemName,
                     LocalDateTime foundTime, String foundLocation,
                     String storageLocation, String description,
                     String imagePath, String contactInfo)
    {
        this.userId = userId;
        this.categoryId = categoryId;
        this.itemName = itemName;
        this.foundTime = foundTime;
        this.foundLocation = foundLocation;
        this.storageLocation = storageLocation;
        this.description = description;
        this.imagePath = imagePath;
        this.contactInfo = contactInfo;
        this.status = STATUS_PENDING; // 默认待审核
    }

    // 查询用全参构造
    public FoundItem(Integer foundId, Integer userId, Integer categoryId,
                     String itemName, LocalDateTime foundTime,
                     String foundLocation, String storageLocation,
                     String description, String imagePath,
                     String contactInfo, String status,
                     LocalDateTime createdAt)
    {
        this.foundId = foundId;
        this.userId = userId;
        this.categoryId = categoryId;
        this.itemName = itemName;
        this.foundTime = foundTime;
        this.foundLocation = foundLocation;
        this.storageLocation = storageLocation;
        this.description = description;
        this.imagePath = imagePath;
        this.contactInfo = contactInfo;
        this.status = status;
        this.createdAt = createdAt;
    }

    // ========== Getter & Setter ==========

    public Integer getFoundId()
    {
        return foundId;
    }

    public void setFoundId(Integer foundId)
    {
        this.foundId = foundId;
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

    public LocalDateTime getFoundTime()
    {
        return foundTime;
    }

    public void setFoundTime(LocalDateTime foundTime)
    {
        this.foundTime = foundTime;
    }

    public String getFoundLocation()
    {
        return foundLocation;
    }

    public void setFoundLocation(String foundLocation)
    {
        this.foundLocation = foundLocation;
    }

    public String getStorageLocation()
    {
        return storageLocation;
    }

    public void setStorageLocation(String storageLocation)
    {
        this.storageLocation = storageLocation;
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
                return "待认领";
            case STATUS_CLAIMED:
                return "已认领";
            case STATUS_RETURNED:
                return "已归还";
            case STATUS_EXPIRED:
                return "已过期";
            case STATUS_REJECTED:
                return "已驳回";
            default:
                return status;
        }
    }

    /**
     * 判断是否可被认领（状态为“已通过”或“待认领”）
     */
    public boolean isClaimable()
    {
        return STATUS_APPROVED.equals(status);
    }

    /**
     * 判断是否已闭环（已归还或已过期）
     */
    public boolean isClosed()
    {
        return STATUS_RETURNED.equals(status) || STATUS_EXPIRED.equals(status);
    }

    @Override
    public String toString()
    {
        return "FoundItem{" +
                "foundId=" + foundId +
                ", userId=" + userId +
                ", categoryId=" + categoryId +
                ", itemName='" + itemName + '\'' +
                ", foundTime=" + foundTime +
                ", foundLocation='" + foundLocation + '\'' +
                ", status='" + status + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}