package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.ClaimApplication;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.ClaimService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/**
 * 认领记录控制器
 */
public class MyClaimsController implements Initializable
{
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
    private TableColumn<ClaimApplication, String> applyTimeColumn;

    @FXML
    private TableColumn<ClaimApplication, String> statusColumn;

    @FXML
    private TableColumn<ClaimApplication, Void> actionColumn;

    // ===== 统计 =====
    @FXML
    private Label countLabel;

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

    // ===== 当前用户 =====
    private User currentUser;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        initTableColumns();
    }

    /**
     * 设置当前用户
     */
    public void setCurrentUser(User user)
    {
        this.currentUser = user;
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
        applyTimeColumn.setCellValueFactory(cellData -> {
            ClaimApplication app = cellData.getValue();
            String time = app.getCreatedAt() != null ?
                    app.getCreatedAt().format(DATE_FORMATTER) : "";
            return new SimpleStringProperty(time);
        });
        statusColumn.setCellValueFactory(cellData -> {
            ClaimApplication app = cellData.getValue();
            return new SimpleStringProperty(app.getStatusText());
        });

        // 操作列：查看详情按钮
        actionColumn.setCellFactory(param -> new TableCell<ClaimApplication, Void>()
        {
            private final Button detailBtn = new Button("查看详情");

            {
                detailBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 12 4 12; -fx-cursor: hand; -fx-background-radius: 4;");
                detailBtn.setOnAction(e -> {
                    ClaimApplication app = getTableView().getItems().get(getIndex());
                    showDetail(app);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty)
            {
                super.updateItem(item, empty);
                setGraphic(empty ? null : detailBtn);
            }
        });

        claimTableView.setItems(claimData);
    }

    /**
     * 加载数据
     */
    private void loadData()
    {
        if (currentUser == null)
        {
            claimData.clear();
            updateUI();
            return;
        }

        List<ClaimApplication> allItems = claimService.findByUserId(currentUser.getUserId());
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
        countLabel.setText("共 " + totalCount + " 条");
        pageInfoLabel.setText("第 " + currentPage + " / " + totalPages + " 页");
    }

    /**
     * 显示认领详情
     */
    private void showDetail(ClaimApplication app)
    {
        StringBuilder detail = new StringBuilder();
        detail.append("物品名称：").append(app.getItemName()).append("\n");
        detail.append("分类：").append(app.getCategoryName()).append("\n");
        detail.append("申请时间：").append(app.getCreatedAt() != null ?
                app.getCreatedAt().format(DATE_FORMATTER) : "").append("\n");
        detail.append("状态：").append(app.getStatusText()).append("\n");
        detail.append("认领描述：").append(app.getClaimDescription()).append("\n");
        detail.append("招领地点：").append(app.getFoundLocation()).append("\n");
        detail.append("暂存位置：").append(app.getStorageLocation()).append("\n");

        // 如果审核通过，显示联系方式
        if (app.isApproved() && app.getFoundContactInfo() != null)
        {
            detail.append("联系人电话：").append(app.getFoundContactInfo());
        }

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("认领申请详情");
        alert.setHeaderText("认领ID: " + app.getClaimId());
        alert.setContentText(detail.toString());
        alert.showAndWait();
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
}