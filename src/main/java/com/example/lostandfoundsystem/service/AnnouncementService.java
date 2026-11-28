package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.dao.AnnouncementDao;
import com.example.lostandfoundsystem.model.Announcement;
import com.example.lostandfoundsystem.model.User;

import java.util.List;

/**
 * 公告管理服务
 * 提供发布、修改、删除、查询公告等功能
 */
public class AnnouncementService
{
    private final AnnouncementDao announcementDao = new AnnouncementDao();
    private final LogService logService = new LogService();

    // ========== 发布公告 ==========

    /**
     * 发布公告
     * @param admin 管理员
     * @param title 公告标题
     * @param content 公告内容
     * @return 是否成功
     */
    public boolean publishAnnouncement(User admin, String title, String content)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        if (title == null || title.trim().isEmpty())
        {
            return false;
        }

        if (content == null || content.trim().isEmpty())
        {
            return false;
        }

        Announcement announcement = new Announcement(
                admin.getUserId(),
                title.trim(),
                content.trim()
        );

        int result = announcementDao.insert(announcement);
        if (result > 0)
        {
            logService.logCustom(admin, "PUBLISH_ANNOUNCEMENT",
                    "管理员 " + admin.getUsername() + " 发布了公告：" + title);
            return true;
        }
        return false;
    }

    // ========== 修改公告 ==========

    /**
     * 修改公告
     * @param admin 管理员
     * @param announcementId 公告ID
     * @param newTitle 新标题
     * @param newContent 新内容
     * @return 是否成功
     */
    public boolean updateAnnouncement(User admin, Integer announcementId,
                                      String newTitle, String newContent)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        if (announcementId == null)
        {
            return false;
        }

        if (newTitle == null || newTitle.trim().isEmpty())
        {
            return false;
        }

        if (newContent == null || newContent.trim().isEmpty())
        {
            return false;
        }

        Announcement existing = announcementDao.findById(announcementId);
        if (existing == null)
        {
            return false;
        }

        existing.setTitle(newTitle.trim());
        existing.setContent(newContent.trim());

        int result = announcementDao.update(existing);
        if (result > 0)
        {
            logService.logCustom(admin, "UPDATE_ANNOUNCEMENT",
                    "管理员 " + admin.getUsername() + " 修改了公告 ID " + announcementId);
            return true;
        }
        return false;
    }

    // ========== 删除公告 ==========

    /**
     * 删除公告
     * @param admin 管理员
     * @param announcementId 公告ID
     * @return 是否成功
     */
    public boolean deleteAnnouncement(User admin, Integer announcementId)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        if (announcementId == null)
        {
            return false;
        }

        Announcement existing = announcementDao.findById(announcementId);
        if (existing == null)
        {
            return false;
        }

        int result = announcementDao.delete(announcementId);
        if (result > 0)
        {
            logService.logCustom(admin, "DELETE_ANNOUNCEMENT",
                    "管理员 " + admin.getUsername() + " 删除了公告：" + existing.getTitle());
            return true;
        }
        return false;
    }

    // ========== 查询公告 ==========

    /**
     * 根据ID查询公告
     */
    public Announcement findById(Integer announcementId)
    {
        return announcementDao.findById(announcementId);
    }

    /**
     * 查询所有公告（按发布时间降序）
     */
    public List<Announcement> findAll()
    {
        return announcementDao.findAll();
    }

    /**
     * 查询最新 N 条公告（用于首页展示）
     */
    public List<Announcement> findLatest(int limit)
    {
        return announcementDao.findLatest(limit);
    }

    /**
     * 查询某管理员发布的所有公告
     */
    public List<Announcement> findByUserId(Integer userId)
    {
        return announcementDao.findByUserId(userId);
    }

    // ========== 统计 ==========

    /**
     * 统计公告总数
     */
    public int count()
    {
        return announcementDao.count();
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        UserService userService = new UserService();
        AnnouncementService service = new AnnouncementService();

        // 获取管理员用户（学号 20240002）
        User admin = userService.findByStudentId("20240002");
        if (admin == null)
        {
            System.out.println("❌ 未找到管理员用户（学号: 20240002）");
            return;
        }

        System.out.println("=== 测试发布公告 ===");

        // 1. 发布第一条公告
        boolean result1 = service.publishAnnouncement(
                admin,
                "失物招领中心暑假值班安排",
                "各位同学：暑假期间，失物招领中心将于每周一、三、五上午 9:00-11:30 开放，请知悉。"
        );
        System.out.println("发布公告1: " + (result1 ? "✅ 成功" : "❌ 失败"));

        // 2. 发布第二条公告
        boolean result2 = service.publishAnnouncement(
                admin,
                "温馨提示：请妥善保管个人物品",
                "近期图书馆和食堂捡到较多校园卡，请同学们注意保管个人物品，丢失后及时登录系统查询。"
        );
        System.out.println("发布公告2: " + (result2 ? "✅ 成功" : "❌ 失败"));

        // 3. 发布第三条公告
        boolean result3 = service.publishAnnouncement(
                admin,
                "系统升级通知",
                "本系统将于 2026年7月20日凌晨 2:00-4:00 进行例行维护，届时将暂停服务，请提前做好准备。"
        );
        System.out.println("发布公告3: " + (result3 ? "✅ 成功" : "❌ 失败"));

        // 4. 查询所有公告
        System.out.println("\n=== 查询所有公告 ===");
        List<Announcement> all = service.findAll();
        System.out.println("总公告数: " + all.size());
        for (Announcement ann : all)
        {
            System.out.println("  - [" + ann.getCreatedAt() + "] " +
                    ann.getTitle() + " (发布者: " + ann.getUsername() + ")");
            System.out.println("    " + ann.getContentSummary());
        }

        // 5. 查询最新2条
        System.out.println("\n=== 查询最新2条公告 ===");
        List<Announcement> latest = service.findLatest(2);
        for (Announcement ann : latest)
        {
            System.out.println("  - " + ann.getTitle() + " (" + ann.getCreatedAt() + ")");
        }

        // 6. 测试修改公告
        if (!all.isEmpty())
        {
            Integer firstId = all.get(0).getAnnouncementId();
            System.out.println("\n=== 测试修改公告 (ID: " + firstId + ") ===");
            boolean updateResult = service.updateAnnouncement(
                    admin,
                    firstId,
                    "【更新】失物招领中心暑假值班安排",
                    "各位同学：暑假期间，失物招领中心将于每周一、三、五上午 9:00-11:30 开放。" +
                            "如有紧急情况，请联系值班电话 138-xxxx-xxxx。"
            );
            System.out.println("修改结果: " + (updateResult ? "✅ 成功" : "❌ 失败"));

            // 验证修改
            Announcement updated = service.findById(firstId);
            if (updated != null)
            {
                System.out.println("修改后标题: " + updated.getTitle());
            }
        }

        // 7. 按用户查询
        System.out.println("\n=== 按用户查询 ===");
        List<Announcement> userAnns = service.findByUserId(admin.getUserId());
        System.out.println("管理员 " + admin.getUsername() + " 发布的公告数: " + userAnns.size());

        // 8. 统计
        System.out.println("\n=== 统计 ===");
        System.out.println("总公告数: " + service.count());

        // 9. 清理测试数据（删除本次测试的公告）
        System.out.println("\n=== 清理测试数据 ===");
        String[] testTitles = {
                "失物招领中心暑假值班安排",
                "温馨提示：请妥善保管个人物品",
                "系统升级通知",
                "【更新】失物招领中心暑假值班安排"
        };
        int deletedCount = 0;
        List<Announcement> allAnnouncements = service.findAll();
        for (Announcement ann : allAnnouncements)
        {
            for (String testTitle : testTitles)
            {
                if (testTitle.equals(ann.getTitle()))
                {
                    boolean deleted = service.deleteAnnouncement(admin, ann.getAnnouncementId());
                    if (deleted)
                    {
                        deletedCount++;
                    }
                    break;
                }
            }
        }
        System.out.println("已删除 " + deletedCount + " 条测试公告");

        // 最终统计
        System.out.println("\n最终公告数: " + service.count());

        System.out.println("\n测试完成！");
    }
}