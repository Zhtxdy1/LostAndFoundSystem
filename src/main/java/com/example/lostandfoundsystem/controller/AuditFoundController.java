package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.CategoryService;
import com.example.lostandfoundsystem.service.FoundItemService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * 招领审核控制器
 */
public class AuditFoundController implements Initializable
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
    private TableView<FoundItem> foundTableView;

    @FXML
    private TableColumn<FoundItem, Integer> idColumn;

    @FXML
    private TableColumn<FoundItem, String> itemNameColumn;

    @FXML
    private TableColumn<FoundItem, String> categoryColumn;

    @FXML
    private TableColumn<FoundItem, String> locationColumn;

    @FXML
    private TableColumn<FoundItem, String> storageColumn;

    @FXML
    private TableColumn<FoundItem, String> foundTimeColumn;

    @FXML
    private TableColumn<FoundItem, String> publisherColumn;

    @FXML
    private TableColumn<FoundItem, Void> actionColumn;

    // ===== 分页 =====
    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // ===== 服务 =====
    private final FoundItemService foundItemService = new FoundItemService();
    private final CategoryService categoryService = new CategoryService();
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ===== 数据 =====
    private ObservableList<FoundItem> foundData = FXCollections.observableArrayList();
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
        idColumn.setCellValueFactory(new PropertyValueFactory<>("foundId"));
        itemNameColumn.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        categoryColumn.setCellValueFactory(cellData -> {
            FoundItem item = cellData.getValue();
            return new SimpleStringProperty(item.getCategoryName());
        });
        locationColumn.setCellValueFactory(new PropertyValueFactory<>("foundLocation"));
        storageColumn.setCellValueFactory(new PropertyValueFactory<>("storageLocation"));
        foundTimeColumn.setCellValueFactory(cellData -> {
            FoundItem item = cellData.getValue();
            String time = item.getFoundTime() != null ?
                    item.getFoundTime().format(DATE_FORMATTER) : "";
            return new SimpleStringProperty(time);
        });
        publisherColumn.setCellValueFactory(cellData -> {
            FoundItem item = cellData.getValue();
            return new SimpleStringProperty(item.getUsername());
        });

        // 操作列：审核按钮
        actionColumn.setCellFactory(param -> new TableCell<FoundItem, Void>()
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
                    FoundItem item = getTableView().getItems().get(getIndex());
                    showDetail(item);
                });
                approveBtn.setOnAction(e -> {
                    FoundItem item = getTableView().getItems().get(getIndex());
                    handleApprove(item);
                });
                rejectBtn.setOnAction(e -> {
                    FoundItem item = getTableView().getItems().get(getIndex());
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

        foundTableView.setItems(foundData);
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
            foundData.clear();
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
        List<FoundItem> allItems = foundItemService.search(
                categoryId, null, null, null, keyword,
                FoundItem.STATUS_PENDING
        );

        totalCount = allItems.size();
        totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages < 1) totalPages = 1;
        if (currentPage > totalPages) currentPage = totalPages;

        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalCount);

        foundData.clear();
        if (fromIndex < toIndex)
        {
            foundData.addAll(allItems.subList(fromIndex, toIndex));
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
     * 显示详情对话框（含图片预览）
     */
    private void showDetail(FoundItem item)
    {
        // 创建自定义对话框
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("招领详情");
        alert.setHeaderText(item.getItemName());

        // 使用 VBox 构建内容
        VBox contentBox = new VBox(6);
        StringBuilder text = new StringBuilder();
        text.append("物品名称：").append(item.getItemName()).append("\n");
        text.append("分类：").append(item.getCategoryName()).append("\n");
        text.append("捡拾地点：").append(item.getFoundLocation()).append("\n");
        text.append("暂存位置：").append(item.getStorageLocation()).append("\n");
        text.append("捡拾时间：").append(item.getFoundTime() != null ?
                item.getFoundTime().format(DATE_FORMATTER) : "").append("\n");
        text.append("发布者：").append(item.getUsername()).append("\n");
        text.append("联系电话：").append(item.getContactInfo()).append("\n");
        text.append("描述：").append(item.getDescription() != null ? item.getDescription() : "无");

        Label textLabel = new Label(text.toString());
        textLabel.setWrapText(true);

        contentBox.getChildren().add(textLabel);

        // 添加图片预览（仅管理员可见）
        if (item.getImagePath() != null && !item.getImagePath().isEmpty())
        {
            try
            {
                Image image = new Image("file:" + item.getImagePath(), 200, 200, true, true);
                ImageView imageView = new ImageView(image);
                imageView.setPreserveRatio(true);
                contentBox.getChildren().add(new Label("物品图片："));
                contentBox.getChildren().add(imageView);
            }
            catch (Exception e)
            {
                // 图片加载失败，忽略
            }
        }

        alert.getDialogPane().setContent(contentBox);
        alert.showAndWait();
    }

    /**
     * 审核通过
     */
    private void handleApprove(FoundItem item)
    {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("审核确认");
        confirm.setHeaderText("确认通过该招领启事？");
        confirm.setContentText("物品：" + item.getItemName());

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK)
        {
            boolean success = foundItemService.auditFound(currentAdmin, item.getFoundId(), true, null);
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
    private void handleReject(FoundItem item)
    {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("驳回原因");
        dialog.setHeaderText("驳回招领启事：" + item.getItemName());
        dialog.setContentText("请输入驳回原因：");
        dialog.getEditor().setPromptText("请填写驳回理由...");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(reason -> {
            if (reason.trim().isEmpty())
            {
                showAlert("驳回原因不能为空");
                return;
            }

            boolean success = foundItemService.auditFound(currentAdmin, item.getFoundId(), false, reason.trim());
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