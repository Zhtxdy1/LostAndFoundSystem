package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.LostItem;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.CategoryService;
import com.example.lostandfoundsystem.service.LostItemService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * 寻物审核控制器
 */
public class AuditLostController implements Initializable
{
    // ===== 搜索栏 =====
    @FXML
    private TextField keywordField;

    @FXML
    private ComboBox<Category> categoryCombo;

    // ===== 统计 =====
    @FXML
    private Label countLabel;

    // ===== 表格 =====
    @FXML
    private TableView<LostItem> lostTableView;

    @FXML
    private TableColumn<LostItem, Integer> idColumn;

    @FXML
    private TableColumn<LostItem, String> itemNameColumn;

    @FXML
    private TableColumn<LostItem, String> categoryColumn;

    @FXML
    private TableColumn<LostItem, String> locationColumn;

    @FXML
    private TableColumn<LostItem, String> lostTimeColumn;

    @FXML
    private TableColumn<LostItem, String> publisherColumn;

    @FXML
    private TableColumn<LostItem, Void> actionColumn;

    // ===== 分页 =====
    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // ===== 服务 =====
    private final LostItemService lostItemService = new LostItemService();
    private final CategoryService categoryService = new CategoryService();
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ===== 数据 =====
    private ObservableList<LostItem> lostData = FXCollections.observableArrayList();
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
        initCategoryCombo();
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
        idColumn.setCellValueFactory(new PropertyValueFactory<>("lostId"));
        itemNameColumn.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        categoryColumn.setCellValueFactory(cellData -> {
            LostItem item = cellData.getValue();
            return new SimpleStringProperty(item.getCategoryName());
        });
        locationColumn.setCellValueFactory(new PropertyValueFactory<>("lostLocation"));
        lostTimeColumn.setCellValueFactory(cellData -> {
            LostItem item = cellData.getValue();
            String time = item.getLostTime() != null ?
                    item.getLostTime().format(DATE_FORMATTER) : "";
            return new SimpleStringProperty(time);
        });
        publisherColumn.setCellValueFactory(cellData -> {
            LostItem item = cellData.getValue();
            return new SimpleStringProperty(item.getUsername());
        });

        // 操作列：审核按钮
        actionColumn.setCellFactory(param -> new TableCell<LostItem, Void>()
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
                    LostItem item = getTableView().getItems().get(getIndex());
                    showDetail(item);
                });
                approveBtn.setOnAction(e -> {
                    LostItem item = getTableView().getItems().get(getIndex());
                    handleApprove(item);
                });
                rejectBtn.setOnAction(e -> {
                    LostItem item = getTableView().getItems().get(getIndex());
                    handleReject(item);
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

        lostTableView.setItems(lostData);
    }

    /**
     * 初始化分类下拉框
     */
    private void initCategoryCombo()
    {
        List<Category> categories = categoryService.findAll();
        categoryCombo.getItems().add(new Category(0, "全部分类"));
        categoryCombo.getItems().addAll(categories);
        categoryCombo.getSelectionModel().selectFirst();

        categoryCombo.setConverter(new javafx.util.StringConverter<Category>()
        {
            @Override
            public String toString(Category c)
            {
                return c != null ? c.getCategoryName() : "";
            }

            @Override
            public Category fromString(String s)
            {
                return null;
            }
        });
    }

    /**
     * 加载数据（只加载待审核状态）
     */
    private void loadData()
    {
        if (currentAdmin == null)
        {
            lostData.clear();
            updateUI();
            return;
        }

        // 获取搜索条件
        Category selectedCategory = categoryCombo.getSelectionModel().getSelectedItem();
        Integer categoryId = (selectedCategory != null && selectedCategory.getCategoryId() != 0) ?
                selectedCategory.getCategoryId() : null;

        String keyword = keywordField.getText().trim();
        if (keyword.isEmpty()) keyword = null;

        // 只查询待审核状态
        List<LostItem> allItems = lostItemService.search(
                categoryId, null, null, null, keyword,
                LostItem.STATUS_PENDING
        );

        totalCount = allItems.size();
        totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages < 1) totalPages = 1;
        if (currentPage > totalPages) currentPage = totalPages;

        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalCount);

        lostData.clear();
        if (fromIndex < toIndex)
        {
            lostData.addAll(allItems.subList(fromIndex, toIndex));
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
    private void showDetail(LostItem item)
    {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("寻物详情");
        alert.setHeaderText(item.getItemName());

        StringBuilder content = new StringBuilder();
        content.append("物品名称：").append(item.getItemName()).append("\n");
        content.append("分类：").append(item.getCategoryName()).append("\n");
        content.append("丢失地点：").append(item.getLostLocation()).append("\n");
        content.append("丢失时间：").append(item.getLostTime() != null ?
                item.getLostTime().format(DATE_FORMATTER) : "").append("\n");
        content.append("发布者：").append(item.getUsername()).append("（").append(item.getUserId() != null ? item.getUserId() : "未知").append("）").append("\n");
        content.append("联系电话：").append(item.getContactInfo()).append("\n");
        content.append("联系方式公开：").append(item.getContactVisible() ? "是" : "否").append("\n");
        content.append("描述：").append(item.getDescription() != null ? item.getDescription() : "无");

        alert.setContentText(content.toString());
        alert.showAndWait();
    }

    /**
     * 审核通过
     */
    private void handleApprove(LostItem item)
    {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("审核确认");
        confirm.setHeaderText("确认通过该寻物启事？");
        confirm.setContentText("物品：" + item.getItemName());

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK)
        {
            boolean success = lostItemService.auditLost(currentAdmin, item.getLostId(), true, null);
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
    private void handleReject(LostItem item)
    {
        // 弹出驳回原因输入对话框
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("驳回原因");
        dialog.setHeaderText("驳回寻物启事：" + item.getItemName());
        dialog.setContentText("请输入驳回原因：");
        dialog.getEditor().setPromptText("请填写驳回理由...");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(reason -> {
            if (reason.trim().isEmpty())
            {
                showAlert("驳回原因不能为空");
                return;
            }

            boolean success = lostItemService.auditLost(currentAdmin, item.getLostId(), false, reason.trim());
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
        categoryCombo.getSelectionModel().selectFirst();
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