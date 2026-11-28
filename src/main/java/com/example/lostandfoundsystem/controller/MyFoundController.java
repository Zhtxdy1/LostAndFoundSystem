package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.FoundItemService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * 我的招领控制器
 */
public class MyFoundController implements Initializable
{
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
    private TableColumn<FoundItem, String> foundTimeColumn;

    @FXML
    private TableColumn<FoundItem, String> storageColumn;

    @FXML
    private TableColumn<FoundItem, String> statusColumn;

    @FXML
    private TableColumn<FoundItem, Void> actionColumn;

    // ===== 统计 =====
    @FXML
    private Label countLabel;

    // ===== 分页 =====
    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // ===== 服务 =====
    private final FoundItemService foundItemService = new FoundItemService();
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ===== 数据 =====
    private ObservableList<FoundItem> foundData = FXCollections.observableArrayList();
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
        idColumn.setCellValueFactory(new PropertyValueFactory<>("foundId"));
        itemNameColumn.setCellValueFactory(new PropertyValueFactory<>("itemName"));
        categoryColumn.setCellValueFactory(cellData -> {
            FoundItem item = cellData.getValue();
            return new SimpleStringProperty(item.getCategoryName());
        });
        foundTimeColumn.setCellValueFactory(cellData -> {
            FoundItem item = cellData.getValue();
            String time = item.getFoundTime() != null ?
                    item.getFoundTime().format(DATE_FORMATTER) : "";
            return new SimpleStringProperty(time);
        });
        storageColumn.setCellValueFactory(new PropertyValueFactory<>("storageLocation"));
        statusColumn.setCellValueFactory(cellData -> {
            FoundItem item = cellData.getValue();
            return new SimpleStringProperty(item.getStatusText());
        });

        // 操作列：自定义按钮
        actionColumn.setCellFactory(param -> new TableCell<FoundItem, Void>()
        {
            private final Button editBtn = new Button("修改");
            private final Button deleteBtn = new Button("删除");
            private final Button returnBtn = new Button("标记已归还");
            private final HBox container = new HBox(6);

            {
                editBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 12 4 12; -fx-cursor: hand; -fx-background-radius: 4;");
                deleteBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 12 4 12; -fx-cursor: hand; -fx-background-radius: 4;");
                returnBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 12 4 12; -fx-cursor: hand; -fx-background-radius: 4;");

                container.getChildren().addAll(editBtn, deleteBtn, returnBtn);

                editBtn.setOnAction(e -> handleEdit(getTableView().getItems().get(getIndex())));
                deleteBtn.setOnAction(e -> handleDelete(getTableView().getItems().get(getIndex())));
                returnBtn.setOnAction(e -> handleMarkReturned(getTableView().getItems().get(getIndex())));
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

                FoundItem foundItem = getTableView().getItems().get(getIndex());
                String status = foundItem.getStatus();

                // 根据状态控制按钮可用性
                editBtn.setDisable(
                        FoundItem.STATUS_RETURNED.equals(status) ||
                                FoundItem.STATUS_EXPIRED.equals(status) ||
                                FoundItem.STATUS_REJECTED.equals(status)
                );
                deleteBtn.setDisable(false);
                // 只有已通过或已认领的招领才能标记已归还
                returnBtn.setDisable(
                        !FoundItem.STATUS_APPROVED.equals(status) &&
                                !FoundItem.STATUS_CLAIMED.equals(status)
                );

                setGraphic(container);
            }
        });

        foundTableView.setItems(foundData);
    }

    /**
     * 加载数据
     */
    private void loadData()
    {
        if (currentUser == null)
        {
            foundData.clear();
            updateUI();
            return;
        }

        List<FoundItem> allItems = foundItemService.findByUserId(currentUser.getUserId());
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
        countLabel.setText("共 " + totalCount + " 条");
        pageInfoLabel.setText("第 " + currentPage + " / " + totalPages + " 页");
    }

    // ============================================================
    // 操作处理
    // ============================================================

    /**
     * 修改招领（跳转到发布招领页面并填充数据）
     */
    private void handleEdit(FoundItem item)
    {
        if (mainController != null)
        {
            mainController.loadPublishFoundWithData(item);
        }
        else
        {
            showAlert("无法跳转，请重试");
        }
    }

    /**
     * 删除招领
     */
    private void handleDelete(FoundItem item)
    {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("删除确认");
        confirm.setHeaderText("确定要删除这条招领启事吗？");
        confirm.setContentText("物品：" + item.getItemName() + "\n此操作不可撤销！");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK)
        {
            boolean success = foundItemService.deleteFound(currentUser, item.getFoundId());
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
     * 标记已归还
     */
    private void handleMarkReturned(FoundItem item)
    {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("确认已归还");
        confirm.setHeaderText("确认该物品已归还给失主？");
        confirm.setContentText("物品：" + item.getItemName());

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK)
        {
            boolean success = foundItemService.markAsReturned(currentUser, item.getFoundId());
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