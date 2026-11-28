package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.ClaimApplication;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.ClaimService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * 认领审核控制器
 */
public class AuditClaimController implements Initializable
{
    // ===== 搜索栏 =====
    @FXML
    private TextField keywordField;

    // ===== 统计 =====
    @FXML
    private Label countLabel;

    // ===== 表格 =====
    @FXML
    private TableView<ClaimApplication> claimTableView;

    @FXML
    private TableColumn<ClaimApplication, Integer> idColumn;

    @FXML
    private TableColumn<ClaimApplication, String> itemNameColumn;

    @FXML
    private TableColumn<ClaimApplication, String> categoryColumn;

    @FXML
    private TableColumn<ClaimApplication, String> applicantColumn;

    @FXML
    private TableColumn<ClaimApplication, String> applyTimeColumn;

    @FXML
    private TableColumn<ClaimApplication, Void> actionColumn;

    // ===== 分页 =====
    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // ===== 服务 =====
    private final ClaimService claimService = new ClaimService();
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ===== 数据 =====
    private ObservableList<ClaimApplication> claimData = FXCollections.observableArrayList();
    private int currentPage = 1;
    private int totalPages = 1;
    private int pageSize = 10;
    private int totalCount = 0;

    // ===== 当前用户（管理员） =====
    private User currentAdmin;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        initTableColumns();
    }

    /**
     * 设置当前管理员
     */
    public void setCurrentUser(User user)
    {
        this.currentAdmin = user;
        if (user != null)
        {
            loadData();
        }
    }

    /**
     * 初始化表格列
     */
    private void initTableColumns()
    {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("claimId"));
        itemNameColumn.setCellValueFactory(cellData -> {
            ClaimApplication app = cellData.getValue();
            return new SimpleStringProperty(app.getItemName());
        });
        categoryColumn.setCellValueFactory(cellData -> {
            ClaimApplication app = cellData.getValue();
            return new SimpleStringProperty(app.getCategoryName());
        });
        applicantColumn.setCellValueFactory(cellData -> {
            ClaimApplication app = cellData.getValue();
            return new SimpleStringProperty(app.getUsername() != null ? app.getUsername() : "匿名");
        });
        applyTimeColumn.setCellValueFactory(cellData -> {
            ClaimApplication app = cellData.getValue();
            String time = app.getCreatedAt() != null ?
                    app.getCreatedAt().format(DATE_FORMATTER) : "";
            return new SimpleStringProperty(time);
        });

        // 操作列：审核按钮
        actionColumn.setCellFactory(param -> new TableCell<ClaimApplication, Void>()
        {
            private final HBox container = new HBox(8);
            private final Button detailBtn = new Button("查看详情");
            private final Button approveBtn = new Button("通过");
            private final Button rejectBtn = new Button("驳回");

            {
                container.setAlignment(Pos.CENTER);

                detailBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 10 4 10; -fx-cursor: hand; -fx-background-radius: 4;");
                approveBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 10 4 10; -fx-cursor: hand; -fx-background-radius: 4;");
                rejectBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 10 4 10; -fx-cursor: hand; -fx-background-radius: 4;");

                detailBtn.setOnAction(e -> {
                    ClaimApplication app = getTableView().getItems().get(getIndex());
                    showDetail(app);
                });
                approveBtn.setOnAction(e -> {
                    ClaimApplication app = getTableView().getItems().get(getIndex());
                    handleApprove(app);
                });
                rejectBtn.setOnAction(e -> {
                    ClaimApplication app = getTableView().getItems().get(getIndex());
                    handleReject(app);
                });

                container.getChildren().addAll(detailBtn, approveBtn, rejectBtn);
            }

            @Override
            protected void updateItem(Void item, boolean empty)
            {
                super.updateItem(item, empty);
                setGraphic(empty ? null : container);
            }
        });

        claimTableView.setItems(claimData);
    }

    /**
     * 加载数据（只加载待审核状态）
     */
    private void loadData()
    {
        if (currentAdmin == null)
        {
            claimData.clear();
            updateUI();
            return;
        }

        String keyword = keywordField.getText().trim();
        if (keyword.isEmpty()) keyword = null;

        // 查询所有待审核的认领申请
        List<ClaimApplication> allItems = claimService.findByStatus(ClaimApplication.STATUS_PENDING);

        // 如果有关键词，手动过滤（因为 ClaimService 没有关键词搜索方法）
        if (keyword != null)
        {
            String lowerKeyword = keyword.toLowerCase();
            allItems.removeIf(app -> {
                String itemName = app.getItemName() != null ? app.getItemName().toLowerCase() : "";
                String username = app.getUsername() != null ? app.getUsername().toLowerCase() : "";
                return !itemName.contains(lowerKeyword) && !username.contains(lowerKeyword);
            });
        }

        totalCount = allItems.size();
        totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages < 1) totalPages = 1;
        if (currentPage > totalPages) currentPage = totalPages;

        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalCount);

        claimData.clear();
        if (fromIndex < toIndex)
        {
            claimData.addAll(allItems.subList(fromIndex, toIndex));
        }

        updateUI();
    }

    /**
     * 更新界面
     */
    private void updateUI()
    {
        countLabel.setText("待审核：" + totalCount + " 条");
        pageInfoLabel.setText("第 " + currentPage + " / " + totalPages + " 页");
    }

    /**
     * 显示详情对话框
     */
    private void showDetail(ClaimApplication app)
    {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("认领申请详情");
        alert.setHeaderText("申请ID: " + app.getClaimId());

        StringBuilder content = new StringBuilder();
        content.append("物品名称：").append(app.getItemName()).append("\n");
        content.append("分类：").append(app.getCategoryName()).append("\n");
        content.append("招领地点：").append(app.getFoundLocation()).append("\n");
        content.append("暂存位置：").append(app.getStorageLocation() != null ? app.getStorageLocation() : "未填写").append("\n");
        content.append("申请人：").append(app.getUsername()).append("（").append(app.getStudentId() != null ? app.getStudentId() : "未知").append("）").append("\n");
        content.append("申请人电话：").append(app.getPhone() != null ? app.getPhone() : "未提供").append("\n");
        content.append("申请时间：").append(app.getCreatedAt() != null ?
                app.getCreatedAt().format(DATE_FORMATTER) : "").append("\n");
        content.append("认领描述：").append(app.getClaimDescription()).append("\n");
        content.append("招领物品当前状态：").append(app.getFoundStatus() != null ?
                app.getFoundStatus() : "未知");

        alert.setContentText(content.toString());
        alert.showAndWait();
    }

    /**
     * 审核通过
     */
    private void handleApprove(ClaimApplication app)
    {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("审核确认");
        confirm.setHeaderText("确认通过该认领申请？");
        confirm.setContentText("物品：" + app.getItemName() + "\n申请人：" + app.getUsername());

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK)
        {
            boolean success = claimService.auditClaim(currentAdmin, app.getClaimId(), true, null);
            if (success)
            {
                loadData();
            }
            else
            {
                showAlert("审核失败，请稍后重试");
            }
        }
    }

    /**
     * 审核驳回
     */
    private void handleReject(ClaimApplication app)
    {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("驳回原因");
        dialog.setHeaderText("驳回认领申请：" + app.getItemName());
        dialog.setContentText("请输入驳回原因：");
        dialog.getEditor().setPromptText("请填写驳回理由...");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(reason -> {
            if (reason.trim().isEmpty())
            {
                showAlert("驳回原因不能为空");
                return;
            }

            boolean success = claimService.auditClaim(currentAdmin, app.getClaimId(), false, reason.trim());
            if (success)
            {
                loadData();
            }
            else
            {
                showAlert("审核失败，请稍后重试");
            }
        });
    }

    // ============================================================
    // 搜索事件
    // ============================================================

    @FXML
    private void handleSearch()
    {
        currentPage = 1;
        loadData();
    }

    @FXML
    private void handleReset()
    {
        keywordField.clear();
        currentPage = 1;
        loadData();
    }

    // ============================================================
    // 分页事件
    // ============================================================

    @FXML
    private void handlePrevPage()
    {
        if (currentPage > 1)
        {
            currentPage--;
            loadData();
        }
    }

    @FXML
    private void handleNextPage()
    {
        if (currentPage < totalPages)
        {
            currentPage++;
            loadData();
        }
    }

    @FXML
    private void handlePageSizeChange()
    {
        pageSize = pageSizeCombo.getValue() != null ? pageSizeCombo.getValue() : 10;
        currentPage = 1;
        loadData();
    }

    // ============================================================
    // 辅助方法
    // ============================================================

    private void showAlert(String message)
    {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("提示");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}