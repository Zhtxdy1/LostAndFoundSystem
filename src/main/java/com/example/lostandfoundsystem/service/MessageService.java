package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.dao.MessageDao;
import com.example.lostandfoundsystem.model.Message;
import com.example.lostandfoundsystem.model.User;

import java.util.List;

/**
 * 站内消息服务
 * 提供发送消息、查询收件箱、标记已读、获取未读数量等功能
 */
public class MessageService
{
    private final MessageDao messageDao = new MessageDao();
    private final LogService logService = new LogService();

    // ========== 发送消息 ==========

    /**
     * 给单个用户发送消息
     * @param receiverId 接收者ID
     * @param title 消息标题
     * @param content 消息内容
     * @return 是否成功
     */
    public boolean sendToUser(Integer receiverId, String title, String content)
    {
        boolean success = messageDao.send(receiverId, title, content);
        if (success)
        {
            // 记录日志（系统操作，无用户ID）
            logService.logCustom(null, "SEND_MESSAGE",
                    "向用户ID " + receiverId + " 发送消息：" + title);
        }
        return success;
    }

    /**
     * 给单个用户发送消息（通过 User 对象）
     */
    public boolean sendToUser(User receiver, String title, String content)
    {
        if (receiver == null) return false;
        return sendToUser(receiver.getUserId(), title, content);
    }

    /**
     * 批量发送消息给多个用户
     * @param receiverIds 接收者ID列表
     * @param title 消息标题
     * @param content 消息内容
     * @return 成功发送的数量
     */
    public int sendToUsers(List<Integer> receiverIds, String title, String content)
    {
        int count = messageDao.sendBatch(receiverIds, title, content);
        if (count > 0)
        {
            logService.logCustom(null, "SEND_BATCH_MESSAGE",
                    "向 " + count + " 位用户批量发送消息：" + title);
        }
        return count;
    }

    // ========== 查询收件箱 ==========

    /**
     * 获取某用户的所有消息（收件箱）
     */
    public List<Message> getInbox(Integer receiverId)
    {
        return messageDao.findByReceiverId(receiverId);
    }

    /**
     * 获取某用户的未读消息列表
     */
    public List<Message> getUnreadMessages(Integer receiverId)
    {
        return messageDao.findUnreadByReceiverId(receiverId);
    }

    /**
     * 获取某用户的已读消息列表
     */
    public List<Message> getReadMessages(Integer receiverId)
    {
        return messageDao.findReadByReceiverId(receiverId);
    }

    /**
     * 获取某用户的最新 N 条消息（按时间降序）
     */
    public List<Message> getLatestMessages(Integer receiverId, int limit)
    {
        return messageDao.findLatestByReceiverId(receiverId, limit);
    }

    /**
     * 根据消息ID查询单条消息
     */
    public Message findById(Integer messageId)
    {
        return messageDao.findById(messageId);
    }

    // ========== 标记已读 ==========

    /**
     * 标记单条消息为已读
     */
    public boolean markAsRead(Integer messageId)
    {
        int result = messageDao.markAsRead(messageId);
        if (result > 0)
        {
            logService.logCustom(null, "MARK_MESSAGE_READ",
                    "标记消息 ID " + messageId + " 为已读");
            return true;
        }
        return false;
    }

    /**
     * 一键全部已读（标记某用户的所有消息为已读）
     */
    public int markAllAsRead(Integer receiverId)
    {
        int count = messageDao.markAllAsRead(receiverId);
        if (count > 0)
        {
            logService.logCustom(null, "MARK_ALL_READ",
                    "用户 ID " + receiverId + " 一键标记 " + count + " 条消息为已读");
        }
        return count;
    }

    // ========== 统计 ==========

    /**
     * 获取某用户的未读消息数量（用于红点提醒）
     */
    public int countUnread(Integer receiverId)
    {
        return messageDao.countUnread(receiverId);
    }

    /**
     * 获取某用户的总消息数量
     */
    public int countByReceiverId(Integer receiverId)
    {
        return messageDao.countByReceiverId(receiverId);
    }

    /**
     * 获取全局消息总数
     */
    public int countAll()
    {
        return messageDao.count();
    }

    // ========== 删除 ==========

    /**
     * 删除单条消息
     */
    public boolean delete(Integer messageId)
    {
        int result = messageDao.delete(messageId);
        if (result > 0)
        {
            logService.logCustom(null, "DELETE_MESSAGE",
                    "删除消息 ID " + messageId);
            return true;
        }
        return false;
    }

    /**
     * 删除某用户的所有消息
     */
    public int deleteByReceiverId(Integer receiverId)
    {
        int count = messageDao.deleteByReceiverId(receiverId);
        if (count > 0)
        {
            logService.logCustom(null, "DELETE_ALL_MESSAGES",
                    "删除用户 ID " + receiverId + " 的所有消息（共 " + count + " 条）");
        }
        return count;
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        // 临时使用 UserDao 获取测试用户
        com.example.lostandfoundsystem.dao.UserDao userDao =
                new com.example.lostandfoundsystem.dao.UserDao();
        MessageService service = new MessageService();

        User testUser = userDao.findByStudentId("20240001");
        if (testUser == null)
        {
            System.out.println("❌ 请先运行 UserDao 创建测试用户（学号: 20240001）");
            return;
        }

        Integer userId = testUser.getUserId();

        System.out.println("=== 测试发送消息 ===");

        // 1. 发送单条消息
        boolean s1 = service.sendToUser(userId, "系统通知：欢迎使用失物招领系统",
                "感谢您注册使用校园失物招领管理系统，祝您使用愉快！");
        System.out.println("发送欢迎消息: " + (s1 ? "✅" : "❌"));

        boolean s2 = service.sendToUser(userId, "系统通知：您的寻物启事已通过审核",
                "您发布的寻物启事（黑色双肩包）已通过管理员审核，现已在寻物大厅展示。");
        System.out.println("发送审核通过消息: " + (s2 ? "✅" : "❌"));

        boolean s3 = service.sendToUser(userId, "系统通知：有新的认领申请",
                "用户 张三 对您发布的招领启事（蓝色校园卡）提交了认领申请，请等待管理员审核。");
        System.out.println("发送认领申请消息: " + (s3 ? "✅" : "❌"));

        // 2. 查询收件箱
        System.out.println("\n=== 查询收件箱 ===");
        List<Message> inbox = service.getInbox(userId);
        System.out.println("总消息数: " + inbox.size());
        for (Message msg : inbox)
        {
            System.out.println("  - [" + msg.getCreatedAt() + "] " +
                    msg.getTitle() + " [状态: " + msg.getStatusText() + "]");
            System.out.println("    " + msg.getContentSummary());
        }

        // 3. 统计未读
        int unreadCount = service.countUnread(userId);
        System.out.println("\n未读消息数: " + unreadCount);

        // 4. 获取未读列表
        System.out.println("\n=== 未读消息列表 ===");
        List<Message> unreadList = service.getUnreadMessages(userId);
        for (Message msg : unreadList)
        {
            System.out.println("  - " + msg.getTitle());
        }

        // 5. 标记单条已读
        if (!inbox.isEmpty())
        {
            Integer firstId = inbox.get(0).getMessageId();
            System.out.println("\n=== 标记单条已读 (ID: " + firstId + ") ===");
            boolean marked = service.markAsRead(firstId);
            System.out.println("标记结果: " + (marked ? "✅" : "❌"));
            System.out.println("当前未读数: " + service.countUnread(userId));
        }

        // 6. 一键全部已读
        System.out.println("\n=== 一键全部已读 ===");
        int markAllCount = service.markAllAsRead(userId);
        System.out.println("标记了 " + markAllCount + " 条消息为已读");
        System.out.println("最终未读数: " + service.countUnread(userId));

        // 7. 查询已读列表
        System.out.println("\n=== 已读消息列表 ===");
        List<Message> readList = service.getReadMessages(userId);
        System.out.println("已读消息数: " + readList.size());

        // 8. 查询最新3条
        System.out.println("\n=== 最新3条消息 ===");
        List<Message> latest = service.getLatestMessages(userId, 3);
        for (Message msg : latest)
        {
            System.out.println("  - " + msg.getTitle() + " (" + msg.getCreatedAt() + ")");
        }

        // 9. 统计信息
        System.out.println("\n=== 统计信息 ===");
        System.out.println("用户总消息数: " + service.countByReceiverId(userId));
        System.out.println("全局总消息数: " + service.countAll());

        // 10. 清理测试数据
        System.out.println("\n=== 清理测试数据 ===");
        String[] testTitles = {
                "系统通知：欢迎使用失物招领系统",
                "系统通知：您的寻物启事已通过审核",
                "系统通知：有新的认领申请"
        };
        int deletedCount = 0;
        List<Message> allMessages = service.getInbox(userId);
        for (Message msg : allMessages)
        {
            for (String testTitle : testTitles)
            {
                if (testTitle.equals(msg.getTitle()))
                {
                    boolean deleted = service.delete(msg.getMessageId());
                    if (deleted) deletedCount++;
                    break;
                }
            }
        }
        System.out.println("已删除 " + deletedCount + " 条测试消息");

        System.out.println("\n最终用户消息数: " + service.countByReceiverId(userId));
        System.out.println("\n测试完成！");
    }
}