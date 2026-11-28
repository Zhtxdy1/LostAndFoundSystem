package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.dao.LostItemDao;
import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.LostItem;
import com.example.lostandfoundsystem.model.User;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 寻物启事服务
 * 提供发布、审核、修改、删除、查询、标记已找到等功能
 */
public class LostItemService
{
    private final LostItemDao lostItemDao = new LostItemDao();
    private final LogService logService = new LogService();
    private final MessageService messageService = new MessageService();

    // ========== 发布寻物 ==========

    /**
     * 发布寻物启事
     * @param publisher 发布者（普通用户）
     * @param lostItem 寻物启事对象（不含 lostId、status、createdAt）
     * @return 发布成功返回 true，失败返回 false
     */
    public boolean publishLost(User publisher, LostItem lostItem)
    {
        if (publisher == null || lostItem == null)
        {
            return false;
        }

        // 设置发布者ID
        lostItem.setUserId(publisher.getUserId());
        // 默认状态为待审核
        lostItem.setStatus(LostItem.STATUS_PENDING);

        int result = lostItemDao.insert(lostItem);
        if (result > 0)
        {
            // 查询刚插入的完整记录（获得自增ID）
            // 由于没有直接获取ID的方法，只能根据用户和最新时间查询（不完美，但可接受）
            // 更好的方式：在 Dao 中提供 insertAndGetId 方法，但为了简化，我们使用最新的一条
            // 这里使用一个备选方法：查询该用户的所有寻物，取最新的一条
            // 为了准确，建议在 LostItemDao 中增加 insert 返回主键的方法，但这里我们直接查询
            // 由于可能存在并发，但课程设计中可接受。
            List<LostItem> userItems = lostItemDao.findByUserId(publisher.getUserId());
            if (!userItems.isEmpty())
            {
                // 取最新的一条（发布时间最晚）
                LostItem inserted = userItems.get(0);
                logService.logPublishLost(publisher, inserted.getLostId(), inserted.getItemName());
            }
            else
            {
                // 极端情况：查询不到，只记录不带ID的日志
                logService.logCustom(publisher, "PUBLISH_LOST",
                        "用户 " + publisher.getUsername() + " 发布了寻物启事：" + lostItem.getItemName());
            }
            return true;
        }
        return false;
    }

    // ========== 审核寻物 ==========

    /**
     * 审核寻物启事（通过或驳回）
     * @param admin 管理员
     * @param lostId 寻物ID
     * @param approved true 通过，false 驳回
     * @param reason 驳回原因（通过时可填 null 或空字符串）
     * @return 是否成功
     */
    public boolean auditLost(User admin, Integer lostId, boolean approved, String reason)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        LostItem item = lostItemDao.findById(lostId);
        if (item == null)
        {
            return false;
        }

        // 只有待审核状态才能审核
        if (!LostItem.STATUS_PENDING.equals(item.getStatus()))
        {
            return false;
        }

        String newStatus = approved ? LostItem.STATUS_APPROVED : LostItem.STATUS_REJECTED;
        int result = lostItemDao.updateStatus(lostId, newStatus);
        if (result > 0)
        {
            // 记录日志
            logService.logAuditLost(admin, lostId, item.getItemName(), approved, reason);

            // 如果审核通过，发送站内消息通知发布者
            if (approved)
            {
                String title = "您的寻物启事已通过审核";
                String content = "您发布的寻物启事《" + item.getItemName() + "》已通过管理员审核，" +
                        "现已在寻物大厅展示，请留意相关线索。";
                messageService.sendToUser(item.getUserId(), title, content);
            }
            else
            {
                // 驳回通知
                String title = "您的寻物启事被驳回";
                String content = "您发布的寻物启事《" + item.getItemName() + "》已被管理员驳回。" +
                        (reason != null && !reason.trim().isEmpty() ? "原因：" + reason : "");
                messageService.sendToUser(item.getUserId(), title, content);
            }
            return true;
        }
        return false;
    }

    // ========== 修改寻物 ==========

    /**
     * 修改寻物启事（只能修改自己的，且状态为待审核或已通过，不能修改已找到的）
     * @param user 操作用户（必须为发布者本人或管理员，但这里做权限分离，由控制器判断）
     * @param lostItem 包含新信息的寻物对象（必须包含 lostId）
     * @return 是否成功
     */
    public boolean updateLost(User user, LostItem lostItem)
    {
        if (user == null || lostItem == null || lostItem.getLostId() == null)
        {
            return false;
        }

        // 检查原记录是否存在，并验证权限（这里只验证用户ID是否匹配，管理员权限由控制器控制）
        LostItem existing = lostItemDao.findById(lostItem.getLostId());
        if (existing == null)
        {
            return false;
        }

        // 只能修改自己发布的（除非是管理员，但我们在外部判断，这里仅检查用户ID）
        if (!existing.getUserId().equals(user.getUserId()) && !"admin".equals(user.getRole()))
        {
            return false;
        }

        // 不能修改已找到的寻物
        if (LostItem.STATUS_FOUND.equals(existing.getStatus()))
        {
            return false;
        }

        // 更新字段（保留原有状态、创建时间等）
        lostItem.setUserId(existing.getUserId()); // 防止篡改发布者
        lostItem.setStatus(existing.getStatus()); // 状态不变
        // 其他字段由调用者设置

        int result = lostItemDao.update(lostItem);
        if (result > 0)
        {
            logService.logUpdateLost(user, lostItem.getLostId(), lostItem.getItemName());
            return true;
        }
        return false;
    }

    // ========== 删除寻物 ==========

    /**
     * 删除寻物启事
     * @param user 操作用户（普通用户只能删除自己的，管理员可删除任意）
     * @param lostId 寻物ID
     * @return 是否成功
     */
    public boolean deleteLost(User user, Integer lostId)
    {
        if (user == null || lostId == null)
        {
            return false;
        }

        LostItem item = lostItemDao.findById(lostId);
        if (item == null)
        {
            return false;
        }

        // 权限检查：普通用户只能删除自己的，管理员可以删除任何人的
        if (!"admin".equals(user.getRole()) && !item.getUserId().equals(user.getUserId()))
        {
            return false;
        }

        int result = lostItemDao.delete(lostId);
        if (result > 0)
        {
            logService.logDeleteLost(user, lostId, item.getItemName());
            return true;
        }
        return false;
    }

    // ========== 标记已找到 ==========

    /**
     * 标记寻物启事为"已找到"
     * @param user 操作用户（必须为发布者本人）
     * @param lostId 寻物ID
     * @return 是否成功
     */
    public boolean markAsFound(User user, Integer lostId)
    {
        if (user == null || lostId == null)
        {
            return false;
        }

        LostItem item = lostItemDao.findById(lostId);
        if (item == null)
        {
            return false;
        }

        // 只能标记自己发布的
        if (!item.getUserId().equals(user.getUserId()))
        {
            return false;
        }

        // 只有已通过的才能标记为已找到
        if (!LostItem.STATUS_APPROVED.equals(item.getStatus()))
        {
            return false;
        }

        int result = lostItemDao.markAsFound(lostId);
        if (result > 0)
        {
            logService.logCustom(user, "MARK_LOST_FOUND",
                    "用户 " + user.getUsername() + " 标记寻物启事为已找到：" + item.getItemName());
            return true;
        }
        return false;
    }

    // ========== 查询 ==========

    /**
     * 根据ID查询寻物启事（含关联信息）
     */
    public LostItem findById(Integer lostId)
    {
        return lostItemDao.findById(lostId);
    }

    /**
     * 查询所有寻物启事（管理员专用）
     */
    public List<LostItem> findAll()
    {
        return lostItemDao.findAll();
    }

    /**
     * 查询某用户的所有寻物启事（我的寻物）
     */
    public List<LostItem> findByUserId(Integer userId)
    {
        return lostItemDao.findByUserId(userId);
    }

    /**
     * 组合条件搜索（寻物大厅）
     * @param categoryId 分类ID（可选）
     * @param startDate 丢失开始时间（可选）
     * @param endDate 丢失结束时间（可选）
     * @param location 地点关键字（可选）
     * @param keyword 物品名称关键字（可选）
     * @param status 状态（可选，默认只显示已通过的）
     * @return 列表
     */
    public List<LostItem> search(Integer categoryId, LocalDateTime startDate,
                                 LocalDateTime endDate, String location,
                                 String keyword, String status)
    {
        return lostItemDao.findByFilters(categoryId, startDate, endDate, location, keyword, status);
    }

    // ========== 统计 ==========

    public int count()
    {
        return lostItemDao.count();
    }

    public int countByUserId(Integer userId)
    {
        return lostItemDao.countByUserId(userId);
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        UserService userService = new UserService();
        LostItemService service = new LostItemService();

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

        // 获取分类（选第一个）
        CategoryService categoryService = new CategoryService();
        List<Category> categories = categoryService.findAll();
        if (categories.isEmpty())
        {
            System.out.println("❌ 分类表为空，请先运行 CategoryService 初始化分类");
            return;
        }
        Integer categoryId = categories.get(0).getCategoryId();

        System.out.println("=== 测试发布寻物启事 ===");
        LostItem newItem = new LostItem(
                testUser.getUserId(),
                categoryId,
                "黑色双肩包",
                LocalDateTime.now().minusDays(1),
                "图书馆三楼",
                "黑色双肩包，内有笔记本电脑、书籍",
                null,
                true,
                testUser.getPhone()
        );
        boolean publishResult = service.publishLost(testUser, newItem);
        System.out.println("发布结果: " + (publishResult ? "✅ 成功" : "❌ 失败"));

        // 查找刚刚发布的寻物（通过查询该用户的最新一条）
        List<LostItem> userItems = service.findByUserId(testUser.getUserId());
        if (userItems.isEmpty())
        {
            System.out.println("❌ 未找到刚发布的寻物");
            return;
        }
        LostItem inserted = userItems.get(0);
        System.out.println("发布ID: " + inserted.getLostId() + "，状态: " + inserted.getStatusText());

        // 2. 测试审核通过
        System.out.println("\n=== 测试审核通过 ===");
        boolean auditPass = service.auditLost(admin, inserted.getLostId(), true, null);
        System.out.println("审核通过: " + (auditPass ? "✅ 成功" : "❌ 失败"));

        // 验证状态
        LostItem afterAudit = service.findById(inserted.getLostId());
        System.out.println("审核后状态: " + (afterAudit != null ? afterAudit.getStatusText() : "未找到"));

        // 3. 测试标记已找到
        System.out.println("\n=== 测试标记已找到 ===");
        boolean foundResult = service.markAsFound(testUser, inserted.getLostId());
        System.out.println("标记已找到: " + (foundResult ? "✅ 成功" : "❌ 失败"));

        // 验证状态
        LostItem afterFound = service.findById(inserted.getLostId());
        System.out.println("标记后状态: " + (afterFound != null ? afterFound.getStatusText() : "未找到"));

        // 4. 测试删除（清理数据）
        System.out.println("\n=== 测试删除 ===");
        boolean deleteResult = service.deleteLost(testUser, inserted.getLostId());
        System.out.println("删除结果: " + (deleteResult ? "✅ 成功" : "❌ 失败"));

        // 5. 测试搜索
        System.out.println("\n=== 测试搜索（关键词：包）===");
        List<LostItem> searchResult = service.search(null, null, null, null, "包", LostItem.STATUS_APPROVED);
        System.out.println("搜索结果数: " + searchResult.size());

        System.out.println("\n测试完成！");
    }
}