package com.example.lostandfoundsystem.model;

import java.time.LocalDateTime;

/**
 * 认领申请实体类，对应数据库中的 claim_applications 表
 */
public class ClaimApplication
{
    // ========== 状态常量 ==========
    public static final String STATUS_PENDING  = "pending";   // 待审核
    public static final String STATUS_APPROVED = "approved";  // 已通过
    public static final String STATUS_REJECTED = "rejected";  // 已驳回

    // ========== 字段 ==========
    private Integer claimId;          // 认领申请ID（主键，自增）
    private Integer userId;           // 申请人ID（外键）
    private Integer foundId;          // 招领ID（外键）
    private String claimDescription;  // 认领描述（防冒领，如描述物品特征）
    private String status;            // 状态（pending/approved/rejected）
    private LocalDateTime createdAt;  // 申请时间

    // ========== 关联对象（用于界面显示，不直接映射数据库字段） ==========
    private String username;          // 申请人姓名
    private String studentId;         // 申请入学号/工号
    private String phone;             // 申请人电话
    private String itemName;          // 招领物品名称
    private String foundLocation;     // 招领捡拾地点
    private String storageLocation;   // 招领暂存位置
    private String foundImagePath;    // 招领图片路径
    private String foundContactInfo;  // 招领联系方式（审核通过后由Service层控制显示）
    private String foundStatus;       // 招领当前状态

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    private String categoryName;    // 分类名称（唯一）

    // ========== 构造方法 ==========

    public ClaimApplication()
    {
    }

    // 插入用构造（不含 claimId 和 createdAt）
    public ClaimApplication(Integer userId, Integer foundId, String claimDescription)
    {
        this.userId = userId;
        this.foundId = foundId;
        this.claimDescription = claimDescription;
        this.status = STATUS_PENDING; // 默认待审核
    }

    // 查询用全参构造
    public ClaimApplication(Integer claimId, Integer userId, Integer foundId,
                            String claimDescription, String status,
                            LocalDateTime createdAt)
    {
        this.claimId = claimId;
        this.userId = userId;
        this.foundId = foundId;
        this.claimDescription = claimDescription;
        this.status = status;
        this.createdAt = createdAt;
    }

    // ========== Getter & Setter ==========

    public Integer getClaimId()
    {
        return claimId;
    }

    public void setClaimId(Integer claimId)
    {
        this.claimId = claimId;
    }

    public Integer getUserId()
    {
        return userId;
    }

    public void setUserId(Integer userId)
    {
        this.userId = userId;
    }

    public Integer getFoundId()
    {
        return foundId;
    }

    public void setFoundId(Integer foundId)
    {
        this.foundId = foundId;
    }

    public String getClaimDescription()
    {
        return claimDescription;
    }

    public void setClaimDescription(String claimDescription)
    {
        this.claimDescription = claimDescription;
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

    public String getItemName()
    {
        return itemName;
    }

    public void setItemName(String itemName)
    {
        this.itemName = itemName;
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

    public String getFoundImagePath()
    {
        return foundImagePath;
    }

    public void setFoundImagePath(String foundImagePath)
    {
        this.foundImagePath = foundImagePath;
    }

    public String getFoundContactInfo()
    {
        return foundContactInfo;
    }

    public void setFoundContactInfo(String foundContactInfo)
    {
        this.foundContactInfo = foundContactInfo;
    }

    public String getFoundStatus()
    {
        return foundStatus;
    }

    public void setFoundStatus(String foundStatus)
    {
        this.foundStatus = foundStatus;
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
            default:
                return status;
        }
    }

    /**
     * 判断申请是否处于待审核状态
     */
    public boolean isPending()
    {
        return STATUS_PENDING.equals(status);
    }

    /**
     * 判断申请是否已通过
     */
    public boolean isApproved()
    {
        return STATUS_APPROVED.equals(status);
    }

    @Override
    public String toString()
    {
        return "ClaimApplication{" +
                "claimId=" + claimId +
                ", userId=" + userId +
                ", foundId=" + foundId +
                ", claimDescription='" + claimDescription + '\'' +
                ", status='" + status + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}