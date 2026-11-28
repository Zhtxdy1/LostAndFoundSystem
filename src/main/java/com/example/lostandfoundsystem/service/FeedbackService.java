package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.dao.FeedbackDao;
import com.example.lostandfoundsystem.model.Feedback;
import com.example.lostandfoundsystem.model.User;

import java.util.List;

/**
 * 留言反馈服务
 * 提供提交反馈、查询反馈、标记已回复、删除反馈等功能
 */
public class FeedbackService
{
    private final FeedbackDao feedbackDao = new FeedbackDao();
    private final LogService logService = new LogService();

    // ========== 提交反馈 ==========

    /**
     * 用户提交反馈
     * @param user 提交用户
     * @param content 反馈内容
     * @return 是否成功
     */
    public boolean submitFeedback(User user, String content)
    {
        if (user == null)
        {
            return false;
        }

        if (content == null || content.trim().isEmpty())
        {
            return false;
        }

        Feedback feedback = new Feedback(user.getUserId(), content.trim());
        int result = feedbackDao.insert(feedback);
        if (result > 0)
        {
            logService.logCustom(user, "SUBMIT_FEEDBACK",
                    "用户 " + user.getUsername() + " 提交了反馈：" + content.trim());
            return true;
        }
        return false;
    }

    // ========== 查询反馈 ==========

    /**
     * 根据ID查询反馈
     */
    public Feedback findById(Integer feedbackId)
    {
        return feedbackDao.findById(feedbackId);
    }

    /**
     * 查询所有反馈（管理员专用）
     */
    public List<Feedback> findAll()
    {
        return feedbackDao.findAll();
    }

    /**
     * 查询某用户的所有反馈（我的反馈记录）
     */
    public List<Feedback> findByUserId(Integer userId)
    {
        return feedbackDao.findByUserId(userId);
    }

    /**
     * 按状态查询反馈（管理员筛选）
     */
    public List<Feedback> findByStatus(String status)
    {
        return feedbackDao.findByStatus(status);
    }

    /**
     * 查询所有未读（待回复）的反馈
     */
    public List<Feedback> findUnread()
    {
        return feedbackDao.findUnread();
    }

    /**
     * 查询最新 N 条反馈（管理员仪表盘）
     */
    public List<Feedback> findLatest(int limit)
    {
        return feedbackDao.findLatest(limit);
    }

    // ========== 标记已回复 ==========

    /**
     * 标记反馈为"已回复"
     * @param admin 管理员
     * @param feedbackId 反馈ID
     * @return 是否成功
     */
    public boolean markAsReplied(User admin, Integer feedbackId)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        if (feedbackId == null)
        {
            return false;
        }

        Feedback existing = feedbackDao.findById(feedbackId);
        if (existing == null)
        {
            return false;
        }

        // 只有未回复的才能标记为已回复
        if (Feedback.STATUS_REPLIED.equals(existing.getStatus()))
        {
            return false;
        }

        int result = feedbackDao.markAsReplied(feedbackId);
        if (result > 0)
        {
            logService.logCustom(admin, "MARK_FEEDBACK_REPLIED",
                    "管理员 " + admin.getUsername() + " 标记反馈 ID " + feedbackId + " 为已回复");
            return true;
        }
        return false;
    }

    /**
     * 管理员回复反馈
     * @param admin 管理员
     * @param feedbackId 反馈ID
     * @param replyContent 回复内容
     * @return 是否成功
     */
    public boolean replyFeedback(User admin, Integer feedbackId, String replyContent)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        if (feedbackId == null || replyContent == null || replyContent.trim().isEmpty())
        {
            return false;
        }

        Feedback existing = feedbackDao.findById(feedbackId);
        if (existing == null)
        {
            return false;
        }

        // 更新回复内容
        int result = feedbackDao.updateReply(feedbackId, replyContent.trim());
        if (result <= 0)
        {
            return false;
        }

        // 标记为已回复
        boolean marked = markAsReplied(admin, feedbackId);
        if (!marked)
        {
            return false;
        }

        logService.logCustom(admin, "REPLY_FEEDBACK",
                "管理员 " + admin.getUsername() + " 回复了反馈 ID " + feedbackId);
        return true;
    }

    // ========== 删除反馈 ==========

    /**
     * 删除反馈
     * @param user 操作用户（普通用户只能删除自己的，管理员可删除任意）
     * @param feedbackId 反馈ID
     * @return 是否成功
     */
    public boolean deleteFeedback(User user, Integer feedbackId)
    {
        if (user == null || feedbackId == null)
        {
            return false;
        }

        Feedback existing = feedbackDao.findById(feedbackId);
        if (existing == null)
        {
            return false;
        }

        // 权限检查：普通用户只能删除自己的，管理员可删除任意
        if (!"admin".equals(user.getRole()) && !existing.getUserId().equals(user.getUserId()))
        {
            return false;
        }

        int result = feedbackDao.delete(feedbackId);
        if (result > 0)
        {
            logService.logCustom(user, "DELETE_FEEDBACK",
                    "用户 " + user.getUsername() + " 删除了反馈 ID " + feedbackId);
            return true;
        }
        return false;
    }

    // ========== 统计 ==========

    /**
     * 统计反馈总数
     */
    public int count()
    {
        return feedbackDao.count();
    }

    /**
     * 按状态统计反馈数
     */
    public int countByStatus(String status)
    {
        return feedbackDao.countByStatus(status);
    }

    /**
     * 统计未读（待回复）反馈数
     */
    public int countUnread()
    {
        return feedbackDao.countUnread();
    }

    /**
     * 统计某用户的反馈数
     */
    public int countByUserId(Integer userId)
    {
        return feedbackDao.countByUserId(userId);
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        UserService userService = new UserService();
        FeedbackService service = new FeedbackService();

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

        System.out.println("=== 测试提交反馈 ===");

        // 1. 提交第一条反馈
        boolean result1 = service.submitFeedback(
                testUser,
                "建议增加按物品颜色筛选的功能，方便快速查找。"
        );
        System.out.println("提交反馈1: " + (result1 ? "✅ 成功" : "❌ 失败"));

        // 2. 提交第二条反馈
        boolean result2 = service.submitFeedback(
                testUser,
                "我在系统里找到了我的校园卡，非常感谢！但是认领流程说明不太清楚，建议加个提示。"
        );
        System.out.println("提交反馈2: " + (result2 ? "✅ 成功" : "❌ 失败"));

        // 3. 提交第三条反馈（用另一个用户？不，继续用同一个用户）
        boolean result3 = service.submitFeedback(
                testUser,
                "建议增加手机短信通知功能，这样用户能更及时地收到消息。"
        );
        System.out.println("提交反馈3: " + (result3 ? "✅ 成功" : "❌ 失败"));

        // 4. 查询所有反馈
        System.out.println("\n=== 查询所有反馈 ===");
        List<Feedback> all = service.findAll();
        System.out.println("总反馈数: " + all.size());
        for (Feedback f : all)
        {
            System.out.println("  - [" + f.getCreatedAt() + "] " +
                    f.getUsername() + ": " + f.getContentSummary() +
                    " [状态: " + f.getStatusText() + "]");
        }

        // 5. 查询用户自己的反馈
        System.out.println("\n=== 查询用户自己的反馈 ===");
        List<Feedback> myFeedbacks = service.findByUserId(testUser.getUserId());
        System.out.println("用户 " + testUser.getUsername() + " 的反馈数: " + myFeedbacks.size());

        // 6. 查询未读反馈
        System.out.println("\n=== 查询未读（待回复）反馈 ===");
        List<Feedback> unreadList = service.findUnread();
        System.out.println("待回复反馈数: " + unreadList.size());

        // 7. 测试标记已回复
        if (!all.isEmpty())
        {
            Integer firstId = all.get(0).getFeedbackId();
            System.out.println("\n=== 测试标记已回复 (ID: " + firstId + ") ===");
            boolean markResult = service.markAsReplied(admin, firstId);
            System.out.println("标记结果: " + (markResult ? "✅ 成功" : "❌ 失败"));

            // 验证状态
            Feedback afterMark = service.findById(firstId);
            if (afterMark != null)
            {
                System.out.println("标记后状态: " + afterMark.getStatusText());
            }
        }

        // 8. 查询最新3条反馈
        System.out.println("\n=== 查询最新3条反馈 ===");
        List<Feedback> latest = service.findLatest(3);
        for (Feedback f : latest)
        {
            System.out.println("  - " + f.getUsername() + ": " + f.getContentSummary());
        }

        // 9. 统计
        System.out.println("\n=== 统计信息 ===");
        System.out.println("总反馈数: " + service.count());
        System.out.println("待回复数: " + service.countUnread());
        System.out.println("已回复数: " + service.countByStatus(Feedback.STATUS_REPLIED));
        System.out.println("用户反馈数: " + service.countByUserId(testUser.getUserId()));

        // 10. 清理测试数据（删除本次测试的反馈）
        System.out.println("\n=== 清理测试数据 ===");
        String[] testContents = {
                "建议增加按物品颜色筛选的功能",
                "我在系统里找到了我的校园卡",
                "建议增加手机短信通知功能"
        };
        int deletedCount = 0;
        List<Feedback> allFeedbacks = service.findAll();
        for (Feedback f : allFeedbacks)
        {
            for (String testContent : testContents)
            {
                if (f.getContent() != null && f.getContent().contains(testContent))
                {
                    boolean deleted = service.deleteFeedback(admin, f.getFeedbackId());
                    if (deleted)
                    {
                        deletedCount++;
                    }
                    break;
                }
            }
        }
        System.out.println("已删除 " + deletedCount + " 条测试反馈");

        // 最终统计
        System.out.println("\n最终反馈数: " + service.count());

        System.out.println("\n测试完成！");
    }
}