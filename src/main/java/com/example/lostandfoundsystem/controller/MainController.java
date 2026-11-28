package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.*;
import com.example.lostandfoundsystem.service.AnnouncementService;
import com.example.lostandfoundsystem.service.StatisticsService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 主界面控制器
 */
public class MainController
{
    // ===== 顶部导航 =====
    @FXML
    private Label usernameLabel;

    @FXML
    private Label roleLabel;

    // ===== 侧边栏 =====
    @FXML
    private ToggleGroup menuGroup;

    // 普通用户菜单
    @FXML
    private ToggleButton menuHome, menuLostHall, menuFoundHall,
            menuPublishLost, menuPublishFound,
            menuMyLost, menuMyFound, menuMyMessages,menuMyClaims,
            menuProfile, menuFeedback;

    // 管理员菜单
    @FXML
    private Separator adminSeparator;

    @FXML
    private ToggleButton menuDashboard, menuUserManage,
            menuAuditLost, menuAuditFound, menuAuditClaim,
            menuCategory, menuAnnouncement, menuFeedbackManage,
            menuLog, menuExport, menuBackup;

    // ===== 内容区域 =====
    @FXML
    private StackPane contentArea;

    @FXML
    private VBox homeContent;

    // ===== 首页数据 =====
    @FXML
    private Label welcomeLabel;

    @FXML
    private Label dateLabel;

    @FXML
    private Label todayLostCount;

    @FXML
    private Label todayFoundCount;

    @FXML
    private Label todayClaimCount;

    @FXML
    private VBox announcementList;

    @FXML
    private Label noAnnouncementLabel;


    // ===== 服务 =====
    private final StatisticsService statisticsService = new StatisticsService();
    private final AnnouncementService announcementService = new AnnouncementService();

    // ===== 当前用户 =====
    private User currentUser;

    /**
     * 设置当前登录用户
     */
    public void setCurrentUser(User user)
    {
        this.currentUser = user;
    }

    /**
     * 初始化数据（登录后调用）
     */
    public void initData()
    {
        if (currentUser == null)
        {
            return;
        }

        // ===== 初始化菜单分组 =====
        ToggleGroup menuGroup = new ToggleGroup();
        menuHome.setToggleGroup(menuGroup);
        menuLostHall.setToggleGroup(menuGroup);
        menuFoundHall.setToggleGroup(menuGroup);
        menuPublishLost.setToggleGroup(menuGroup);
        menuPublishFound.setToggleGroup(menuGroup);
        menuMyLost.setToggleGroup(menuGroup);
        menuMyFound.setToggleGroup(menuGroup);
        menuMyMessages.setToggleGroup(menuGroup);
        menuMyClaims.setToggleGroup(menuGroup);
        menuProfile.setToggleGroup(menuGroup);
        menuFeedback.setToggleGroup(menuGroup);


        // 管理员菜单
        menuDashboard.setToggleGroup(menuGroup);
        menuUserManage.setToggleGroup(menuGroup);
        menuAuditLost.setToggleGroup(menuGroup);
        menuAuditFound.setToggleGroup(menuGroup);
        menuAuditClaim.setToggleGroup(menuGroup);
        menuCategory.setToggleGroup(menuGroup);
        menuAnnouncement.setToggleGroup(menuGroup);
        menuFeedbackManage.setToggleGroup(menuGroup);
        menuLog.setToggleGroup(menuGroup);
        menuExport.setToggleGroup(menuGroup);
        menuBackup.setToggleGroup(menuGroup);

        // 默认选中首页
        menuHome.setSelected(true);

        // 顶部导航显示用户信息
        usernameLabel.setText(currentUser.getUsername());
        boolean isAdmin = "admin".equals(currentUser.getRole());
        roleLabel.setText(isAdmin ? "管理员" : "普通用户");

        // 根据角色显示/隐藏管理员菜单
        adminSeparator.setVisible(isAdmin);
        menuDashboard.setVisible(isAdmin);
        menuUserManage.setVisible(isAdmin);
        menuAuditLost.setVisible(isAdmin);
        menuAuditFound.setVisible(isAdmin);
        menuAuditClaim.setVisible(isAdmin);
        menuCategory.setVisible(isAdmin);
        menuAnnouncement.setVisible(isAdmin);
        menuFeedbackManage.setVisible(isAdmin);
        menuLog.setVisible(isAdmin);
        menuExport.setVisible(isAdmin);
        menuBackup.setVisible(isAdmin);

        // 加载首页数据
        loadHomeData();
    }

    /**
     * 加载首页数据
     */
    private void loadHomeData()
    {
        // 欢迎语 + 日期
        welcomeLabel.setText("欢迎回来，" + currentUser.getUsername() + "！");
        dateLabel.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy年MM月dd日 EEEE")));

        // 今日统计
        TodayStats todayStats = statisticsService.getTodayStats();
        todayLostCount.setText(String.valueOf(todayStats.getTodayLostCount()));
        todayFoundCount.setText(String.valueOf(todayStats.getTodayFoundCount()));
        todayClaimCount.setText(String.valueOf(todayStats.getTodayClaimSuccessCount()));

        // 最新公告（最多3条）
        List<Announcement> announcements = announcementService.findLatest(3);
        announcementList.getChildren().clear();

        if (announcements == null || announcements.isEmpty())
        {
            noAnnouncementLabel.setVisible(true);
        }
        else
        {
            noAnnouncementLabel.setVisible(false);
            for (Announcement ann : announcements)
            {
                HBox item = new HBox();
                item.setSpacing(12);
                item.setStyle("-fx-padding: 6 0 6 0; -fx-alignment: CENTER_LEFT;");

                Label dot = new Label("•");
                dot.setStyle("-fx-text-fill: #1976D2; -fx-font-size: 16px; -fx-font-weight: bold;");

                Label titleLabel = new Label(ann.getTitle());
                titleLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #263238; -fx-font-weight: 600;");

                Label timeLabel = new Label(ann.getCreatedAt() != null ?
                        ann.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) : "");
                timeLabel.setStyle("-fx-text-fill: #78909C; -fx-font-size: 12px;");

                Label summaryLabel = new Label(ann.getContentSummary());
                summaryLabel.setStyle("-fx-text-fill: #546E7A; -fx-font-size: 13px;");

                Region spacer = new Region();
                HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

                item.getChildren().addAll(dot, titleLabel, timeLabel, spacer, summaryLabel);
                announcementList.getChildren().add(item);
            }
        }
    }

    /**
     * 加载发布寻物页面并填充数据（用于编辑）
     */
    public void loadPublishLostWithData(LostItem item)
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/publish_lost.fxml")
            );
            Parent publishLost = loader.load();

            PublishLostController controller = loader.getController();
            controller.setCurrentUser(currentUser);
            controller.setMainController(this);          // 添加这一行
            controller.setEditItem(item);

            contentArea.getChildren().add(publishLost);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载编辑页面：" + e.getMessage());
        }
    }

    /**
     * 加载发布招领页面并填充数据（用于编辑）
     */
    public void loadPublishFoundWithData(FoundItem item)
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/publish_found.fxml")
            );
            Parent publishFound = loader.load();

            PublishFoundController controller = loader.getController();
            controller.setCurrentUser(currentUser);
            controller.setMainController(this);
            controller.setEditItem(item);

            contentArea.getChildren().add(publishFound);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载编辑页面：" + e.getMessage());
        }
    }



    /**
     * 加载寻物大厅
     */
    private void loadLostHall()
    {
        try
        {
            // 隐藏首页
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            // 加载寻物大厅
            Parent lostHall = FXMLLoader.load(
                    getClass().getResource("/fxml/lost_hall.fxml")
            );
            contentArea.getChildren().add(lostHall);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载寻物大厅：" + e.getMessage());
        }
    }

    /**
     * 加载招领大厅
     */
    private void loadFoundHall()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            // 加载招领大厅
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/found_hall.fxml")
            );
            Parent foundHall = loader.load();

            // 传递当前用户
            FoundHallController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(foundHall);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载招领大厅：" + e.getMessage());
        }
    }

    /**
     * 加载发布寻物
     */
    private void loadPublishLost()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/publish_lost.fxml")
            );
            Parent publishLost = loader.load();

            PublishLostController controller = loader.getController();
            controller.setCurrentUser(currentUser);
            controller.setMainController(this);

            contentArea.getChildren().add(publishLost);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载发布寻物页面：" + e.getMessage());
        }
    }

    /**
     * 加载发布招领
     */
    private void loadPublishFound()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/publish_found.fxml")
            );
            Parent publishFound = loader.load();

            PublishFoundController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(publishFound);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载发布招领页面：" + e.getMessage());
        }
    }

    /**
     * 加载我的寻物
     */
    public void loadMyLost()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/my_lost.fxml")
            );
            Parent myLost = loader.load();

            MyLostController controller = loader.getController();
            controller.setCurrentUser(currentUser);
            controller.setMainController(this);

            contentArea.getChildren().add(myLost);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载我的寻物页面：" + e.getMessage());
        }
    }

    /**
     * 加载我的招领
     */
    public void loadMyFound()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/my_found.fxml")
            );
            Parent myFound = loader.load();

            MyFoundController controller = loader.getController();
            controller.setCurrentUser(currentUser);
            controller.setMainController(this);

            contentArea.getChildren().add(myFound);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载我的招领页面：" + e.getMessage());
        }
    }

    /**
     * 加载我的消息
     */
    public void loadMyMessages()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/my_messages.fxml")
            );
            Parent myMessages = loader.load();

            MyMessagesController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(myMessages);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载我的消息页面：" + e.getMessage());
        }
    }

    /**
     * 加载认领记录
     */
    public void loadMyClaims()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/my_claims.fxml")
            );
            Parent myClaims = loader.load();

            MyClaimsController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(myClaims);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载认领记录页面：" + e.getMessage());
        }
    }

    /**
     * 加载个人信息
     */
    public void loadProfile()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/profile.fxml")
            );
            Parent profile = loader.load();

            ProfileController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(profile);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载个人信息页面：" + e.getMessage());
        }
    }

    /**
     * 加载留言反馈
     */
    public void loadFeedback()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/feedback.fxml")
            );
            Parent feedback = loader.load();

            FeedbackController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(feedback);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载留言反馈页面：" + e.getMessage());
        }
    }

    /**
     * 加载仪表盘
     */
    public void loadDashboard()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/dashboard.fxml")
            );
            Parent dashboard = loader.load();

            DashboardController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(dashboard);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载仪表盘页面：" + e.getMessage());
        }
    }

    /**
     * 加载用户管理
     */
    public void loadUserManage()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/user_manage.fxml")
            );
            Parent userManage = loader.load();

            UserManageController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(userManage);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载用户管理页面：" + e.getMessage());
        }
    }

    /**
     * 加载寻物审核
     */
    public void loadAuditLost()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/audit_lost.fxml")
            );
            Parent auditLost = loader.load();

            AuditLostController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(auditLost);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载寻物审核页面：" + e.getMessage());
        }
    }

    /**
     * 加载招领审核
     */
    public void loadAuditFound()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/audit_found.fxml")
            );
            Parent auditFound = loader.load();

            AuditFoundController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(auditFound);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载招领审核页面：" + e.getMessage());
        }
    }

    /**
     * 加载认领审核
     */
    public void loadAuditClaim()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/audit_claim.fxml")
            );
            Parent auditClaim = loader.load();

            AuditClaimController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(auditClaim);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载认领审核页面：" + e.getMessage());
        }
    }

    /**
     * 加载分类管理
     */
    public void loadCategoryManage()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/category_manage.fxml")
            );
            Parent categoryManage = loader.load();

            CategoryManageController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(categoryManage);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载分类管理页面：" + e.getMessage());
        }
    }

    /**
     * 加载公告管理
     */
    public void loadAnnouncementManage()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/announcement_manage.fxml")
            );
            Parent announcementManage = loader.load();

            AnnouncementManageController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(announcementManage);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载公告管理页面：" + e.getMessage());
        }
    }

    /**
     * 加载留言管理
     */
    public void loadFeedbackManage()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/feedback_manage.fxml")
            );
            Parent feedbackManage = loader.load();

            FeedbackManageController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(feedbackManage);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载留言管理页面：" + e.getMessage());
        }
    }

    /**
     * 加载操作日志
     */
    public void loadLogView()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/log_view.fxml")
            );
            Parent logView = loader.load();

            LogViewController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(logView);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载操作日志页面：" + e.getMessage());
        }
    }

    /**
     * 加载数据导出
     */
    public void loadExport()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/export.fxml")
            );
            Parent export = loader.load();

            ExportController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(export);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载数据导出页面：" + e.getMessage());
        }
    }

    /**
     * 加载数据备份
     */
    public void loadBackup()
    {
        try
        {
            homeContent.setVisible(false);
            homeContent.setManaged(false);
            contentArea.getChildren().clear();

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/backup.fxml")
            );
            Parent backup = loader.load();

            BackupController controller = loader.getController();
            controller.setCurrentUser(currentUser);

            contentArea.getChildren().add(backup);
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showPlaceholder("加载失败", "无法加载数据备份页面：" + e.getMessage());
        }
    }


    // ============================================================
    // 菜单点击事件
    // ============================================================

    @FXML
    private void handleMenuHome()
    {
        // 清空 contentArea 中的所有内容
        contentArea.getChildren().clear();

        // 将首页内容重新添加并显示
        homeContent.setVisible(true);
        homeContent.setManaged(true);
        contentArea.getChildren().add(homeContent);

        // 重新加载首页数据
        loadHomeData();
    }

    @FXML
    private void handleMenuLostHall()
    {
        // TODO: 加载寻物大厅
        loadLostHall();
    }

    @FXML
    private void handleMenuFoundHall()
    {
        // TODO: 加载招领大厅
        loadFoundHall();
    }

    @FXML
    private void handleMenuPublishLost()
    {
        // TODO: 加载发布寻物表单
        loadPublishLost();
    }

    @FXML
    private void handleMenuPublishFound()
    {
        // TODO: 加载发布招领表单
        loadPublishFound();
    }

    @FXML
    private void handleMenuMyLost()
    {
        // TODO: 加载我的寻物
        loadMyLost();
    }

    @FXML
    private void handleMenuMyFound()
    {
        // TODO: 加载我的招领
        loadMyFound();
    }

    @FXML
    private void handleMenuMyMessages()
    {
        // TODO: 加载我的消息
        loadMyMessages();
    }

    @FXML
    private void handleMenuMyClaims()
    {
        // TODO: 加载认领记录
        loadMyClaims();
    }

    @FXML
    private void handleMenuProfile()
    {
        // TODO: 加载个人信息
        loadProfile();
    }

    @FXML
    private void handleMenuFeedback()
    {
        // TODO: 加载留言反馈
        loadFeedback();
    }

    @FXML
    private void handleMenuDashboard()
    {
        // TODO: 加载仪表盘
        loadDashboard();
    }

    @FXML
    private void handleMenuUserManage()
    {
        // TODO: 加载用户管理
        loadUserManage();
    }

    @FXML
    private void handleMenuAuditLost()
    {
        // TODO: 加载寻物审核
        loadAuditLost();
    }

    @FXML
    private void handleMenuAuditFound()
    {
        // TODO: 加载招领审核
        loadAuditFound();
    }

    @FXML
    private void handleMenuAuditClaim()
    {
        // TODO: 加载认领审核
        loadAuditClaim();
    }

    @FXML
    private void handleMenuCategory()
    {
        // TODO: 加载分类管理
        loadCategoryManage();
    }

    @FXML
    private void handleMenuAnnouncement()
    {
        // TODO: 加载公告管理
        loadAnnouncementManage();
    }

    @FXML
    private void handleMenuFeedbackManage()
    {
        // TODO: 加载留言管理
        loadFeedbackManage();
    }

    @FXML
    private void handleMenuLog()
    {
        // TODO: 加载操作日志
        loadLogView();
    }

    @FXML
    private void handleMenuExport()
    {
        // TODO: 加载数据导出
        loadExport();
    }

    @FXML
    private void handleMenuBackup()
    {
        // TODO: 加载数据备份
        loadBackup();
    }

    // ============================================================

    /**
     * 切换内容区域显示占位页（开发中使用）
     */
    private void showPlaceholder(String title, String message)
    {
        // 隐藏首页内容
        homeContent.setVisible(false);
        homeContent.setManaged(false);

        // 清空并添加占位内容
        contentArea.getChildren().clear();

        VBox placeholder = new VBox();
        placeholder.setAlignment(javafx.geometry.Pos.CENTER);
        placeholder.setSpacing(16);
        placeholder.setStyle("-fx-padding: 60;");

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #37474F;");

        Label msgLabel = new Label(message);
        msgLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #78909C;");

        placeholder.getChildren().addAll(titleLabel, msgLabel);
        contentArea.getChildren().add(placeholder);
    }

    /**
     * 处理退出登录
     */
    @FXML
    private void handleLogout() throws IOException
    {
        // 返回登录界面
        Parent root = FXMLLoader.load(
                getClass().getResource("/fxml/login.fxml")
        );
        Stage stage = (Stage) usernameLabel.getScene().getWindow();
        Scene scene = new Scene(root);
        scene.getStylesheets().add(
                getClass().getResource("/css/style.css").toExternalForm()
        );
        stage.setScene(scene);
        stage.setScene(new Scene(root));
        stage.setTitle("校园失物招领系统 - 登录");
        stage.setWidth(960);
        stage.setHeight(540);
        stage.setResizable(true);
        stage.setMinWidth(400);
        stage.setMinHeight(500);
        stage.show();
    }
}