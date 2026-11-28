package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.dao.ClaimApplicationDao;
import com.example.lostandfoundsystem.model.ClaimApplication;
import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.User;

import java.util.List;

/**
 * 认领申请服务
 * 提供申请认领、审核认领、查询认领申请等功能
 */
public class ClaimService
{
    private final ClaimApplicationDao claimDao = new ClaimApplicationDao();
    private final FoundItemService foundItemService = new FoundItemService();
    private final LogService logService = new LogService();
    private final MessageService messageService = new MessageService();

    // ========== 申请认领 ==========

    /**
     * 用户申请认领
     * @param applicant 申请人（普通用户）
     * @param foundId 招领ID
     * @param claimDescription 认领描述（防冒领）
     * @return 成功返回 true，失败返回 false
     *         失败原因包括：招领不存在、招领不可认领、已申请过
     */
    public boolean applyClaim(User applicant, Integer foundId, String claimDescription)
    {
        if (applicant == null || foundId == null)
        {
            return false;
        }

        if (claimDescription == null || claimDescription.trim().isEmpty())
        {
            return false;
        }

        // 1. 检查招领是否存在且可认领
        FoundItem foundItem = foundItemService.findById(foundId);
        if (foundItem == null)
        {
            return false;
        }

        // 只有已通过或已认领的招领才能被申请（已认领状态允许继续申请，但逻辑上更合理的是只允许已通过）
        // 按业务逻辑：只有已通过的招领才能被申请认领
        if (!FoundItem.STATUS_APPROVED.equals(foundItem.getStatus()))
        {
            return false;
        }

        // 2. 检查是否已申请过（防止重复申请）
        ClaimApplication existing = claimDao.findByUserAndFound(applicant.getUserId(), foundId);
        if (existing != null)
        {
            // 如果已存在申请且状态为待审核，不允许重复申请
            // 如果已驳回，可以重新申请（但我们简单处理：只要有记录就不允许再次申请）
            // 更严格的逻辑：只有已驳回的可以重新申请，但为简化，我们统一不允许重复
            return false;
        }

        // 3. 创建认领申请
        ClaimApplication application = new ClaimApplication(
                applicant.getUserId(),
                foundId,
                claimDescription.trim()
        );

        int result = claimDao.insert(application);
        if (result > 0)
        {
            // 记录日志
            logService.logClaimItem(applicant, application.getClaimId(), foundItem.getItemName());

            // 发送消息通知招领发布者（有用户申请认领）
            String title = "您的招领启事收到认领申请";
            String content = "用户 " + applicant.getUsername() +
                    " 对您发布的招领启事《" + foundItem.getItemName() + "》提交了认领申请，" +
                    "请等待管理员审核。";
            messageService.sendToUser(foundItem.getUserId(), title, content);

            // 发送消息通知管理员（有待审核的认领申请）
            // 这里需要获取所有管理员，但为了简化，可以后续实现
            // 暂时只记录日志，管理员可通过后台查看待审核列表

            return true;
        }
        return false;
    }

    // ========== 审核认领 ==========

    /**
     * 审核认领申请（通过或驳回）
     * @param admin 管理员
     * @param claimId 认领申请ID
     * @param approved true 通过，false 驳回
     * @param reason 驳回原因（通过时可填 null 或空字符串）
     * @return 是否成功
     */
    public boolean auditClaim(User admin, Integer claimId, boolean approved, String reason)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        if (claimId == null)
        {
            return false;
        }

        ClaimApplication application = claimDao.findById(claimId);
        if (application == null)
        {
            return false;
        }

        // 只有待审核状态才能审核
        if (!ClaimApplication.STATUS_PENDING.equals(application.getStatus()))
        {
            return false;
        }

        // 检查招领是否存在且状态正确
        FoundItem foundItem = foundItemService.findById(application.getFoundId());
        if (foundItem == null)
        {
            return false;
        }

        // 如果审核通过，但招领状态不是已通过，则不能通过
        if (approved && !FoundItem.STATUS_APPROVED.equals(foundItem.getStatus()))
        {
            return false;
        }

        // 更新申请状态
        int result = claimDao.audit(claimId, approved);
        if (result <= 0)
        {
            return false;
        }

        // 记录日志
        logService.logAuditClaim(admin, claimId, foundItem.getItemName(), approved, reason);

        if (approved)
        {
            // ===== 审核通过逻辑 =====

            // 1. 将招领标记为"已认领"
            foundItemService.markAsClaimed(foundItem.getFoundId());

            // 2. 批量驳回同一招领的其他待审核申请（同一物品只允许一人认领）
            claimDao.batchRejectOthers(claimId, foundItem.getFoundId());

            // 3. 获取申请人和招领发布者的信息，发送通知
            User applicant = new User();
            applicant.setUserId(application.getUserId());
            // 实际开发中，需要从数据库获取完整用户信息，这里简化

            // 给申请人发送通过通知
            String titleToApplicant = "您的认领申请已通过审核";
            String contentToApplicant = "您对《" + foundItem.getItemName() + "》的认领申请已通过审核。\n" +
                    "请前往 " + foundItem.getStorageLocation() + " 领取物品。\n" +
                    "联系人电话：" + foundItem.getContactInfo() + "（认领时请出示有效证件）";
            messageService.sendToUser(application.getUserId(), titleToApplicant, contentToApplicant);

            // 给招领发布者发送通知（物品已被认领）
            String titleToPublisher = "您的招领物品已被认领";
            String contentToPublisher = "您发布的《" + foundItem.getItemName() + "》已被用户 " +
                    "（认领申请ID：" + claimId + "）认领，" +
                    "请尽快完成线下交接并标记为已归还。";
            messageService.sendToUser(foundItem.getUserId(), titleToPublisher, contentToPublisher);
        }
        else
        {
            // ===== 审核驳回逻辑 =====

            // 给申请人发送驳回通知
            String title = "您的认领申请被驳回";
            String content = "您对《" + foundItem.getItemName() + "》的认领申请已被管理员驳回。" +
                    (reason != null && !reason.trim().isEmpty() ? "原因：" + reason : "");
            messageService.sendToUser(application.getUserId(), title, content);
        }

        return true;
    }

    // ========== 查询认领申请 ==========

    /**
     * 根据ID查询认领申请
     */
    public ClaimApplication findById(Integer claimId)
    {
        return claimDao.findById(claimId);
    }

    /**
     * 查询所有认领申请（管理员列表）
     */
    public List<ClaimApplication> findAll()
    {
        return claimDao.findAll();
    }

    /**
     * 查询某用户的所有认领申请（我的认领记录）
     */
    public List<ClaimApplication> findByUserId(Integer userId)
    {
        return claimDao.findByUserId(userId);
    }

    /**
     * 查询某条招领的所有认领申请
     */
    public List<ClaimApplication> findByFoundId(Integer foundId)
    {
        return claimDao.findByFoundId(foundId);
    }

    /**
     * 按状态查询认领申请
     */
    public List<ClaimApplication> findByStatus(String status)
    {
        return claimDao.findByStatus(status);
    }

    /**
     * 查询某用户对某招领的申请（用于防重复）
     */
    public ClaimApplication findByUserAndFound(Integer userId, Integer foundId)
    {
        return claimDao.findByUserAndFound(userId, foundId);
    }

    // ========== 统计 ==========

    public int count()
    {
        return claimDao.count();
    }

    public int countByStatus(String status)
    {
        return claimDao.countByStatus(status);
    }

    public int countByFoundId(Integer foundId)
    {
        return claimDao.countByFoundId(foundId);
    }

    /**
     * 计算认领成功率
     * 成功率 = 已通过的认领数 / 总认领申请数 * 100%
     */
    public double getSuccessRate()
    {
        int total = count();
        if (total == 0)
        {
            return 0.0;
        }
        int approved = countByStatus(ClaimApplication.STATUS_APPROVED);
        return (double) approved / total * 100;
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        UserService userService = new UserService();
        ClaimService service = new ClaimService();
        FoundItemService foundItemService = new FoundItemService();

        ClaimApplicationDao claimDao = new ClaimApplicationDao();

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

        // 获取一个已通过的招领用于测试
        List<FoundItem> foundItems = foundItemService.search(null, null, null, null, null, FoundItem.STATUS_APPROVED);
        if (foundItems.isEmpty())
        {
            System.out.println("❌ 没有已通过的招领用于测试，请先创建一条");
            System.out.println("提示：运行 FoundItemService 测试创建招领并审核通过");
            return;
        }
        FoundItem testFound = foundItems.get(0);
        Integer foundId = testFound.getFoundId();

        System.out.println("=== 测试申请认领 ===");
        String description = "我的校园卡是蓝色的，背面有学号标签，卡套是皮卡丘图案。";
        boolean applyResult = service.applyClaim(testUser, foundId, description);
        System.out.println("申请结果: " + (applyResult ? "✅ 成功" : "❌ 失败"));

        // 如果是重复申请，可能会失败，但不影响后续测试
        // 获取刚申请的ID
        ClaimApplication app = service.findByUserAndFound(testUser.getUserId(), foundId);
        if (app == null)
        {
            System.out.println("⚠️ 未找到认领申请（可能申请失败或已存在），尝试查找所有待审核的申请");
            // 查找所有待审核申请，如果存在就用第一个
            List<ClaimApplication> pendingList = service.findByStatus(ClaimApplication.STATUS_PENDING);
            if (!pendingList.isEmpty())
            {
                app = pendingList.get(0);
                System.out.println("使用已有的待审核申请 ID: " + app.getClaimId());
            }
            else
            {
                System.out.println("❌ 没有找到任何待审核的认领申请，测试终止");
                return;
            }
        }

        Integer claimId = app.getClaimId();

        // 2. 查询所有认领申请
        System.out.println("\n=== 查询所有认领申请 ===");
        List<ClaimApplication> all = service.findAll();
        System.out.println("总申请数: " + all.size());
        for (ClaimApplication c : all)
        {
            System.out.println("  - ID:" + c.getClaimId() +
                    " | 用户:" + c.getUsername() +
                    " | 物品:" + c.getItemName() +
                    " | 状态:" + c.getStatusText());
        }

        // 3. 按用户查询
        System.out.println("\n=== 按用户查询 ===");
        List<ClaimApplication> userClaims = service.findByUserId(testUser.getUserId());
        System.out.println("用户申请数: " + userClaims.size());

        // 4. 按招领查询
        System.out.println("\n=== 按招领查询 ===");
        List<ClaimApplication> foundClaims = service.findByFoundId(foundId);
        System.out.println("该招领申请数: " + foundClaims.size());

        // 5. 测试审核通过
        System.out.println("\n=== 测试审核通过 ===");
        boolean auditResult = service.auditClaim(admin, claimId, true, null);
        System.out.println("审核通过结果: " + (auditResult ? "✅ 成功" : "❌ 失败"));

        // 验证状态
        ClaimApplication afterAudit = service.findById(claimId);
        if (afterAudit != null)
        {
            System.out.println("申请当前状态: " + afterAudit.getStatusText());
            // 验证招领状态是否变为已认领
            FoundItem updatedFound = foundItemService.findById(foundId);
            if (updatedFound != null)
            {
                System.out.println("招领状态: " + updatedFound.getStatusText());
            }
        }

        // 6. 测试统计
        System.out.println("\n=== 测试统计 ===");
        System.out.println("总申请数: " + service.count());
        System.out.println("待审核数: " + service.countByStatus(ClaimApplication.STATUS_PENDING));
        System.out.println("已通过数: " + service.countByStatus(ClaimApplication.STATUS_APPROVED));
        System.out.println("已驳回数: " + service.countByStatus(ClaimApplication.STATUS_REJECTED));
        System.out.println("认领成功率: " + String.format("%.2f%%", service.getSuccessRate()));

        // 7. 测试删除（清理数据）
        System.out.println("\n=== 测试删除 ===");
        if (afterAudit != null)
        {
            int deleteResult = claimDao.delete(claimId);
            System.out.println("删除申请结果: " + (deleteResult > 0 ? "✅ 成功" : "❌ 失败"));
        }

        System.out.println("\n测试完成！");
    }
}