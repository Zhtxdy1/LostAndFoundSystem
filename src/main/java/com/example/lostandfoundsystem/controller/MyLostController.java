package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.LostItem;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.LostItemService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.io.IOException;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * 我的寻物控制器
 */
public class MyLostController implements Initializable
{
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
    private TableColumn<LostItem, String> lostTimeColumn;

    @FXML
    private TableColumn<LostItem, String> statusColumn;

    @FXML
    private TableColumn<LostItem, Void> actionColumn;

    // ===== 统计 =====
    @FXML
    private Label countLabel;

    // ===== 分页 =====
    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // ===== 服务 =====
    private final LostItemService lostItemService = new LostItemService();
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ===== 数据 =====
    private ObservableList<LostItem> lostData = FXCollections.observableArrayList();
    private int currentPage = 1;
    private int totalPages = 1;
    private int pageSize = 10;
    private int totalCount = 0;

    // ===== 当前用户 =====
    private User currentUser;

    // ===== 主控制器引用（用于页面跳转） =====
    private MainController mainController;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        initTableColumns();
        loadData();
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
     * 设置主控制器引用
     */
    public void setMainController(MainController mainController)
    {
        this.mainController = mainController;
    }

    /**
     * 刷新数据（外部调用）
     */
    public void refresh()
    {
        loadData();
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
        lostTimeColumn.setCellValueFactory(cellData -> {
            LostItem item = cellData.getValue();
            String time = item.getLostTime() != null ?
                    item.getLostTime().format(DATE_FORMATTER) : "";
            return new SimpleStringProperty(time);
        });
        statusColumn.setCellValueFactory(cellData -> {
            LostItem item = cellData.getValue();
            return new SimpleStringProperty(item.getStatusText());
        });

        // 操作列：自定义按钮
        actionColumn.setCellFactory(param -> new TableCell<LostItem, Void>()
        {
            private final Button editBtn = new Button("修改");
            private final Button deleteBtn = new Button("删除");
            private final Button foundBtn = new Button("标记已找到");
            private final HBox container = new HBox(6);

            {
                editBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 12 4 12; -fx-cursor: hand; -fx-background-radius: 4;");
                deleteBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 12 4 12; -fx-cursor: hand; -fx-background-radius: 4;");
                foundBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 12 4 12; -fx-cursor: hand; -fx-background-radius: 4;");

                container.getChildren().addAll(editBtn, deleteBtn, foundBtn);

                editBtn.setOnAction(e -> handleEdit(getTableView().getItems().get(getIndex())));
                deleteBtn.setOnAction(e -> handleDelete(getTableView().getItems().get(getIndex())));
                foundBtn.setOnAction(e -> handleMarkFound(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty)
            {
                super.updateItem(item, empty);
                if (empty)
                {
                    setGraphic(null);
                    return;
                }

                LostItem lostItem = getTableView().getItems().get(getIndex());
                String status = lostItem.getStatus();

                // 根据状态控制按钮可用性
                editBtn.setDisable(LostItem.STATUS_FOUND.equals(status) ||
                        LostItem.STATUS_REJECTED.equals(status));
                deleteBtn.setDisable(false);
                foundBtn.setDisable(!LostItem.STATUS_APPROVED.equals(status));

                setGraphic(container);
            }
        });

        lostTableView.setItems(lostData);
    }

    /**
     * 加载数据
     */
    private void loadData()
    {
        if (currentUser == null)
        {
            lostData.clear();
            updateUI();
            return;
        }

        List<LostItem> allItems = lostItemService.findByUserId(currentUser.getUserId());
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
        countLabel.setText("共 " + totalCount + " 条");
        pageInfoLabel.setText("第 " + currentPage + " / " + totalPages + " 页");
    }

    // ============================================================
    // 操作处理
    // ============================================================

    /**
     * 修改寻物（跳转到发布寻物页面并填充数据）
     */
    private void handleEdit(LostItem item)
    {
        if (mainController != null)
        {
            mainController.loadPublishLostWithData(item);
        }
        else
        {
            showAlert("无法跳转，请重试");
        }
    }

    /**
     * 删除寻物
     */
    private void handleDelete(LostItem item)
    {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("删除确认");
        confirm.setHeaderText("确定要删除这条寻物启事吗？");
        confirm.setContentText("物品：" + item.getItemName() + "\n此操作不可撤销！");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK)
        {
            boolean success = lostItemService.deleteLost(currentUser, item.getLostId());
            if (success)
            {
                loadData();
            }
            else
            {
                showAlert("删除失败，请稍后重试");
            }
        }
    }

    /**
     * 标记已找到
     */
    private void handleMarkFound(LostItem item)
    {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("确认已找到");
        confirm.setHeaderText("确认已找回该物品？");
        confirm.setContentText("物品：" + item.getItemName());

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK)
        {
            boolean success = lostItemService.markAsFound(currentUser, item.getLostId());
            if (success)
            {
                loadData();
            }
            else
            {
                showAlert("操作失败，请稍后重试");
            }
        }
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
    // 辅助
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