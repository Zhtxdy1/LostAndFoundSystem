package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.dao.FoundItemDao;
import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.User;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 招领启事服务
 * 提供发布、审核、修改、删除、标记已认领/已归还、30天自动过期等功能
 */
public class FoundItemService
{
    private final FoundItemDao foundItemDao = new FoundItemDao();
    private final LogService logService = new LogService();
    private final MessageService messageService = new MessageService();

    // ========== 30天过期常量 ==========
    private static final long EXPIRE_DAYS = 30;

    // ========== 发布招领 ==========

    /**
     * 发布招领启事
     * @param publisher 发布者（普通用户）
     * @param foundItem 招领启事对象（不含 foundId、status、createdAt）
     * @return 发布成功返回 true，失败返回 false
     */
    public boolean publishFound(User publisher, FoundItem foundItem)
    {
        if (publisher == null || foundItem == null)
        {
            return false;
        }

        // 检查图片路径是否为空（必须上传图片）
        if (foundItem.getImagePath() == null || foundItem.getImagePath().trim().isEmpty())
        {
            return false;
        }

        // 设置发布者ID
        foundItem.setUserId(publisher.getUserId());
        // 默认状态为待审核
        foundItem.setStatus(FoundItem.STATUS_PENDING);

        int result = foundItemDao.insert(foundItem);
        if (result > 0)
        {
            // 查询刚插入的完整记录
            List<FoundItem> userItems = foundItemDao.findByUserId(publisher.getUserId());
            if (!userItems.isEmpty())
            {
                FoundItem inserted = userItems.get(0);
                logService.logPublishFound(publisher, inserted.getFoundId(), inserted.getItemName());
            }
            else
            {
                logService.logCustom(publisher, "PUBLISH_FOUND",
                        "用户 " + publisher.getUsername() + " 发布了招领启事：" + foundItem.getItemName());
            }
            return true;
        }
        return false;
    }

    // ========== 审核招领 ==========

    /**
     * 审核招领启事（通过或驳回）
     * @param admin 管理员
     * @param foundId 招领ID
     * @param approved true 通过，false 驳回
     * @param reason 驳回原因（通过时可填 null 或空字符串）
     * @return 是否成功
     */
    public boolean auditFound(User admin, Integer foundId, boolean approved, String reason)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        FoundItem item = foundItemDao.findById(foundId);
        if (item == null)
        {
            return false;
        }

        // 只有待审核状态才能审核
        if (!FoundItem.STATUS_PENDING.equals(item.getStatus()))
        {
            return false;
        }

        int result = foundItemDao.audit(foundId, approved);
        if (result > 0)
        {
            logService.logAuditFound(admin, foundId, item.getItemName(), approved, reason);

            if (approved)
            {
                String title = "您的招领启事已通过审核";
                String content = "您发布的招领启事《" + item.getItemName() + "》已通过管理员审核，" +
                        "现已在招领大厅展示，等待失主认领。";
                messageService.sendToUser(item.getUserId(), title, content);
            }
            else
            {
                String title = "您的招领启事被驳回";
                String content = "您发布的招领启事《" + item.getItemName() + "》已被管理员驳回。" +
                        (reason != null && !reason.trim().isEmpty() ? "原因：" + reason : "");
                messageService.sendToUser(item.getUserId(), title, content);
            }
            return true;
        }
        return false;
    }

    // ========== 修改招领 ==========

    /**
     * 修改招领启事
     * @param user 操作用户
     * @param foundItem 包含新信息的招领对象（必须包含 foundId）
     * @return 是否成功
     */
    public boolean updateFound(User user, FoundItem foundItem)
    {
        if (user == null || foundItem == null || foundItem.getFoundId() == null)
        {
            return false;
        }

        FoundItem existing = foundItemDao.findById(foundItem.getFoundId());
        if (existing == null)
        {
            return false;
        }

        // 权限检查：只能修改自己发布的（管理员可修改任何人的）
        if (!existing.getUserId().equals(user.getUserId()) && !"admin".equals(user.getRole()))
        {
            return false;
        }

        // 不能修改已归还或已过期的招领
        if (FoundItem.STATUS_RETURNED.equals(existing.getStatus()) ||
                FoundItem.STATUS_EXPIRED.equals(existing.getStatus()))
        {
            return false;
        }

        // 保留原有状态和发布者ID
        foundItem.setUserId(existing.getUserId());
        foundItem.setStatus(existing.getStatus());

        // 如果图片路径为空但原有图片不为空，保留原图片
        if ((foundItem.getImagePath() == null || foundItem.getImagePath().trim().isEmpty()) &&
                existing.getImagePath() != null)
        {
            foundItem.setImagePath(existing.getImagePath());
        }

        int result = foundItemDao.update(foundItem);
        if (result > 0)
        {
            logService.logUpdateFound(user, foundItem.getFoundId(), foundItem.getItemName());
            return true;
        }
        return false;
    }

    // ========== 删除招领 ==========

    /**
     * 删除招领启事
     * @param user 操作用户
     * @param foundId 招领ID
     * @return 是否成功
     */
    public boolean deleteFound(User user, Integer foundId)
    {
        if (user == null || foundId == null)
        {
            return false;
        }

        FoundItem item = foundItemDao.findById(foundId);
        if (item == null)
        {
            return false;
        }

        // 权限检查
        if (!"admin".equals(user.getRole()) && !item.getUserId().equals(user.getUserId()))
        {
            return false;
        }

        int result = foundItemDao.delete(foundId);
        if (result > 0)
        {
            logService.logDeleteFound(user, foundId, item.getItemName());
            return true;
        }
        return false;
    }

    // ========== 状态流转 ==========

    /**
     * 标记招领为"已认领"（由认领审核通过时调用）
     * @param foundId 招领ID
     * @return 是否成功
     */
    public boolean markAsClaimed(Integer foundId)
    {
        if (foundId == null)
        {
            return false;
        }

        FoundItem item = foundItemDao.findById(foundId);
        if (item == null)
        {
            return false;
        }

        // 只有已通过的招领才能被标记为已认领
        if (!FoundItem.STATUS_APPROVED.equals(item.getStatus()))
        {
            return false;
        }

        int result = foundItemDao.markAsClaimed(foundId);
        if (result > 0)
        {
            logService.logCustom(null, "MARK_CLAIMED",
                    "招领启事 ID " + foundId + " 被标记为已认领（物品：" + item.getItemName() + "）");
            return true;
        }
        return false;
    }

    /**
     * 标记招领为"已归还"（捡到者/发布者自行操作）
     * @param user 操作用户（必须为发布者本人）
     * @param foundId 招领ID
     * @return 是否成功
     */
    public boolean markAsReturned(User user, Integer foundId)
    {
        if (user == null || foundId == null)
        {
            return false;
        }

        FoundItem item = foundItemDao.findById(foundId);
        if (item == null)
        {
            return false;
        }

        // 只能标记自己发布的招领
        if (!item.getUserId().equals(user.getUserId()))
        {
            return false;
        }

        // 只有已认领或已通过的招领才能标记为已归还
        if (!FoundItem.STATUS_CLAIMED.equals(item.getStatus()) &&
                !FoundItem.STATUS_APPROVED.equals(item.getStatus()))
        {
            return false;
        }

        int result = foundItemDao.markAsReturned(foundId);
        if (result > 0)
        {
            logService.logReturnItem(user, foundId, item.getItemName());
            return true;
        }
        return false;
    }

    // ========== 30天自动过期机制 ==========

    /**
     * 检查所有已通过且未过期的招领，将超过30天的标记为已过期
     * 建议由定时任务每天调用一次（如：每天凌晨2点执行）
     * @return 被标记为过期的记录数
     */
    public int checkAndExpireItems()
    {
        // 查询所有已通过或已认领的招领（即活跃的招领）
        List<FoundItem> activeItems = foundItemDao.findActiveApproved();
        if (activeItems.isEmpty())
        {
            return 0;
        }

        List<Integer> toExpireIds = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (FoundItem item : activeItems)
        {
            // 计算发布时间到现在的天数
            LocalDateTime createdAt = item.getCreatedAt();
            if (createdAt == null)
            {
                continue;
            }

            long daysDiff = java.time.temporal.ChronoUnit.DAYS.between(createdAt, now);
            if (daysDiff >= EXPIRE_DAYS)
            {
                toExpireIds.add(item.getFoundId());
                // 发送过期通知
                String title = "招领启事已过期";
                String content = "您发布的招领启事《" + item.getItemName() + "》已超过 " +
                        EXPIRE_DAYS + " 天未被认领，系统已自动将其归档为'已过期'状态。";
                messageService.sendToUser(item.getUserId(), title, content);
            }
        }

        if (toExpireIds.isEmpty())
        {
            return 0;
        }

        int count = foundItemDao.batchMarkExpired(toExpireIds);
        if (count > 0)
        {
            logService.logCustom(null, "EXPIRE_BATCH",
                    "系统自动将 " + count + " 条招领启事标记为已过期（超过 " + EXPIRE_DAYS + " 天）");
        }
        return count;
    }

    // ========== 查询 ==========

    public FoundItem findById(Integer foundId)
    {
        return foundItemDao.findById(foundId);
    }

    public List<FoundItem> findAll()
    {
        return foundItemDao.findAll();
    }

    public List<FoundItem> findByUserId(Integer userId)
    {
        return foundItemDao.findByUserId(userId);
    }

    /**
     * 组合条件搜索（招领大厅）
     * @param categoryId 分类ID（可选）
     * @param startDate 捡拾开始时间（可选）
     * @param endDate 捡拾结束时间（可选）
     * @param location 地点关键字（可选）
     * @param keyword 物品名称关键字（可选）
     * @param status 状态（可选，默认显示已通过和已认领的）
     * @return 列表
     */
    public List<FoundItem> search(Integer categoryId, LocalDateTime startDate,
                                  LocalDateTime endDate, String location,
                                  String keyword, String status)
    {
        return foundItemDao.findByFilters(categoryId, startDate, endDate, location, keyword, status);
    }

    // ========== 统计 ==========

    public int count()
    {
        return foundItemDao.count();
    }

    public int countByUserId(Integer userId)
    {
        return foundItemDao.countByUserId(userId);
    }

    public int countByStatus(String status)
    {
        return foundItemDao.countByStatus(status);
    }

    /**
     * 获取当前活跃的招领数（已通过 + 已认领）
     */
    public int countActive()
    {
        return foundItemDao.countByStatus(FoundItem.STATUS_APPROVED) +
                foundItemDao.countByStatus(FoundItem.STATUS_CLAIMED);
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        UserService userService = new UserService();
        FoundItemService service = new FoundItemService();

        // 获取测试用户（学号 20240001）
        User testUser = userService.findByStudentId("20240001");
        if (testUser == null)
        {
            System.out.println("❌ 未找到测试用户（学号: 20240001）");
            return;
        }

        // 获取管理员（学号 20240002）
        User admin = userService.findByStudentId("20240002");
        if (admin == null)
        {
            System.out.println("❌ 未找到管理员用户（学号: 20240002）");
            return;
        }

        // 获取分类
        CategoryService categoryService = new CategoryService();
        List<Category> categories = categoryService.findAll();
        if (categories.isEmpty())
        {
            System.out.println("❌ 分类表为空，请先运行 CategoryService 初始化分类");
            return;
        }
        Integer categoryId = categories.get(0).getCategoryId();

        System.out.println("=== 测试发布招领启事 ===");
        FoundItem newItem = new FoundItem(
                testUser.getUserId(),
                categoryId,
                "蓝色校园卡",
                LocalDateTime.now().minusDays(1),
                "二食堂一楼",
                "二食堂失物招领处",
                "蓝色卡套，内有校园卡一张",
                "G:/images/test_card.jpg",   // 必须上传图片
                testUser.getPhone()            // 联系方式（存储但界面隐藏）
        );
        boolean publishResult = service.publishFound(testUser, newItem);
        System.out.println("发布结果: " + (publishResult ? "✅ 成功" : "❌ 失败"));

        // 查找刚发布的招领
        List<FoundItem> userItems = service.findByUserId(testUser.getUserId());
        if (userItems.isEmpty())
        {
            System.out.println("❌ 未找到刚发布的招领");
            return;
        }
        FoundItem inserted = userItems.get(0);
        System.out.println("发布ID: " + inserted.getFoundId() + "，状态: " + inserted.getStatusText());

        // 2. 测试审核通过
        System.out.println("\n=== 测试审核通过 ===");
        boolean auditPass = service.auditFound(admin, inserted.getFoundId(), true, null);
        System.out.println("审核通过: " + (auditPass ? "✅ 成功" : "❌ 失败"));

        FoundItem afterAudit = service.findById(inserted.getFoundId());
        System.out.println("审核后状态: " + (afterAudit != null ? afterAudit.getStatusText() : "未找到"));

//        // 3. 测试标记已认领（模拟认领审核通过后调用）
//        System.out.println("\n=== 测试标记已认领 ===");
//        boolean claimedResult = service.markAsClaimed(inserted.getFoundId());
//        System.out.println("标记已认领: " + (claimedResult ? "✅ 成功" : "❌ 失败"));
//
//        FoundItem afterClaimed = service.findById(inserted.getFoundId());
//        System.out.println("已认领后状态: " + (afterClaimed != null ? afterClaimed.getStatusText() : "未找到"));
//
//        // 4. 测试标记已归还（捡到者操作）
//        System.out.println("\n=== 测试标记已归还 ===");
//        boolean returnedResult = service.markAsReturned(testUser, inserted.getFoundId());
//        System.out.println("标记已归还: " + (returnedResult ? "✅ 成功" : "❌ 失败"));
//
//        FoundItem afterReturned = service.findById(inserted.getFoundId());
//        System.out.println("已归还后状态: " + (afterReturned != null ? afterReturned.getStatusText() : "未找到"));
//
//        // 5. 测试删除（清理数据）
//        System.out.println("\n=== 测试删除 ===");
//        boolean deleteResult = service.deleteFound(testUser, inserted.getFoundId());
//        System.out.println("删除结果: " + (deleteResult ? "✅ 成功" : "❌ 失败"));

        // 6. 测试搜索
        System.out.println("\n=== 测试搜索（关键词：卡）===");
        List<FoundItem> searchResult = service.search(null, null, null, null, "卡", null);
        System.out.println("搜索结果数: " + searchResult.size());

        // 7. 测试过期机制（模拟检查）
        System.out.println("\n=== 测试过期机制检查 ===");
        // 如果存在已通过超过30天的招领，会被标记为过期
        int expiredCount = service.checkAndExpireItems();
        System.out.println("本次过期标记数: " + expiredCount);

        System.out.println("\n测试完成！");
    }
}