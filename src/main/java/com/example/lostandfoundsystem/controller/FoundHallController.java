package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.LostItem;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.CategoryService;
import com.example.lostandfoundsystem.service.ClaimService;
import com.example.lostandfoundsystem.service.FoundItemService;
import com.example.lostandfoundsystem.service.MatchService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * 招领大厅控制器
 */
public class FoundHallController implements Initializable
{
    // ===== 搜索栏 =====
    @FXML
    private ComboBox<Category> categoryCombo;

    @FXML
    private TextField keywordField;

    @FXML
    private TextField locationField;

    @FXML
    private DatePicker startDatePicker;

    @FXML
    private DatePicker endDatePicker;

    // ===== 统计信息 =====
    @FXML
    private Label resultCountLabel;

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
    private TableColumn<FoundItem, String> statusColumn;

    // ===== 分页 =====
    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // ===== 操作按钮 =====
    @FXML
    private Button applyClaimBtn;

    // 右侧详情面板
    @FXML
    private VBox detailPanel;

    @FXML
    private Label detailItemName, detailCategory, detailLocation,
            detailTime, detailPublisher, detailStatus, detailDescription;

    @FXML
    private ListView<MatchService.MatchResult> matchListView;



    // ===== 服务 =====
    private final FoundItemService foundItemService = new FoundItemService();
    private final CategoryService categoryService = new CategoryService();
    private final ClaimService claimService = new ClaimService();
    private final MatchService matchService = new MatchService();

    // ===== 数据 =====
    private ObservableList<FoundItem> foundData = FXCollections.observableArrayList();
    private int currentPage = 1;
    private int totalPages = 1;
    private int pageSize = 10;
    private int totalCount = 0;

    // ===== 当前用户（由 MainController 注入） =====
    private User currentUser;

    // ===== 日期格式化 =====
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        initTableColumns();
        initCategoryCombo();
        loadData();

        // 添加选择监听，更新按钮状态
        foundTableView.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> updateUI()
        );
    }

    /**
     * 设置当前用户（由 MainController 调用）
     */
    public void setCurrentUser(User user)
    {
        this.currentUser = user;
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
        statusColumn.setCellValueFactory(cellData -> {
            FoundItem item = cellData.getValue();
            return new SimpleStringProperty(item.getStatusText());
        });

        // 双击行查看详情（预留）
        foundTableView.setRowFactory(tv -> {
            TableRow<FoundItem> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty())
                {
                    showDetail(row.getItem());
                }
            });
            return row;
        });

        foundTableView.setItems(foundData);

        foundTableView.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> {
                    if (newVal != null) {
                        showDetailAboutMatch(newVal);
                        loadMatchList(newVal);
                    }
                }
        );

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
     * 加载数据（显示已通过和已认领的招领）
     */
    private void loadData()
    {
        // 获取搜索条件
        Category selectedCategory = categoryCombo.getSelectionModel().getSelectedItem();
        Integer categoryId = (selectedCategory != null && selectedCategory.getCategoryId() != 0) ?
                selectedCategory.getCategoryId() : null;

        String keyword = keywordField.getText().trim();
        if (keyword.isEmpty()) keyword = null;

        String location = locationField.getText().trim();
        if (location.isEmpty()) location = null;

        LocalDateTime startDate = null;
        LocalDateTime endDate = null;

        if (startDatePicker.getValue() != null)
        {
            startDate = LocalDateTime.of(startDatePicker.getValue(), LocalTime.MIN);
        }
        if (endDatePicker.getValue() != null)
        {
            endDate = LocalDateTime.of(endDatePicker.getValue(), LocalTime.MAX);
        }

        // 查询数据（显示已通过和已认领的）
        List<FoundItem> allItems = foundItemService.search(
                categoryId, startDate, endDate, location, keyword, null
        );

        totalCount = allItems.size();
        totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages < 1) totalPages = 1;
        if (currentPage > totalPages) currentPage = totalPages;

        // 分页
        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalCount);

        foundData.clear();
        if (fromIndex < toIndex)
        {
            List<FoundItem> pageItems = allItems.subList(fromIndex, toIndex);
            foundData.addAll(pageItems);
        }

        updateUI();
    }

    /**
     * 更新界面信息
     */
    private void updateUI()
    {
        resultCountLabel.setText("共 " + totalCount + " 条结果");
        pageInfoLabel.setText("第 " + currentPage + " / " + totalPages + " 页");

        // 根据选中行启用/禁用申请按钮
        FoundItem selected = foundTableView.getSelectionModel().getSelectedItem();
        applyClaimBtn.setDisable(
                selected == null ||
                        currentUser == null ||
                        !FoundItem.STATUS_APPROVED.equals(selected.getStatus())
        );
    }

    // ============================================================
    // 事件处理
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
        categoryCombo.getSelectionModel().selectFirst();
        keywordField.clear();
        locationField.clear();
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);
        currentPage = 1;
        loadData();
    }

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

    /**
     * 申请认领
     */
    @FXML
    private void handleApplyClaim()
    {
        FoundItem selected = foundTableView.getSelectionModel().getSelectedItem();

        if (selected == null)
        {
            showAlert("请先选择一条招领信息");
            return;
        }

        if (currentUser == null)
        {
            showAlert("请先登录");
            return;
        }

        if (!FoundItem.STATUS_APPROVED.equals(selected.getStatus()))
        {
            showAlert("该物品当前不可认领（只有状态为\"待认领\"的物品才能申请）");
            return;
        }

        // 弹出认领描述输入对话框
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("申请认领");
        dialog.setHeaderText("认领物品：" + selected.getItemName());
        dialog.setContentText("请填写认领描述（如物品特征、标记等，用于防冒领）：");
        dialog.getEditor().setPromptText("请详细描述物品特征...");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(description -> {
            if (description.trim().isEmpty())
            {
                showAlert("认领描述不能为空");
                return;
            }

            boolean success = claimService.applyClaim(
                    currentUser,
                    selected.getFoundId(),
                    description.trim()
            );

            if (success)
            {
                Alert info = new Alert(Alert.AlertType.INFORMATION);
                info.setTitle("申请成功");
                info.setHeaderText("✅ 认领申请已提交");
                info.setContentText("您的认领申请已提交，请等待管理员审核。");
                info.showAndWait();

                // 刷新列表
                loadData();
            }
            else
            {
                showAlert("申请失败，请确认您是否已对该物品提交过申请");
            }
        });
    }

    /**
     * 双击查看详情（预留）
     */
    private void showDetail(FoundItem item)
    {
        String statusText = item.getStatusText();

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("招领详情");
        alert.setHeaderText(item.getItemName());
        alert.setContentText(
                "物品名称：" + item.getItemName() + "\n" +
                        "分类：" + item.getCategoryName() + "\n" +
                        "捡拾地点：" + item.getFoundLocation() + "\n" +
                        "暂存位置：" + (item.getStorageLocation() != null ? item.getStorageLocation() : "未填写") + "\n" +
                        "捡拾时间：" + (item.getFoundTime() != null ?
                        item.getFoundTime().format(DATE_FORMATTER) : "") + "\n" +
                        "发布者：" + item.getUsername() + "\n" +
                        "状态：" + statusText + "\n" +
                        "描述：" + item.getDescription()
        );
        alert.showAndWait();
    }

    /**
     * 显示简单提示
     */
    private void showAlert(String message)
    {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("提示");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // ============================================================
    // 表格选择监听（在初始化时绑定）
    // ============================================================

    @FXML
    private void initialize()
    {
        // 已经通过 @FXML initialize 方法处理，但需要额外的选择监听
        // 由于 initialize 已经实现，这里不再重复
    }

    private void showDetailAboutMatch(FoundItem item)
    {
        detailItemName.setText(item.getItemName());
        detailCategory.setText("分类：" + item.getCategoryName());
        detailLocation.setText("丢失地点：" + item.getFoundLocation());
        detailTime.setText("丢失时间：" + (item.getFoundTime() != null ?
                item.getFoundTime().format(DATE_FORMATTER) : ""));
        detailPublisher.setText("发布者：" + item.getUsername());
        detailStatus.setText("状态：" + item.getStatusText());
        detailDescription.setText("描述：" + (item.getDescription() != null ? item.getDescription() : "无"));
    }

    private void loadMatchList(FoundItem item)
    {
        List<MatchService.MatchResult> results = matchService.matchFoundWithLost(item);
        ObservableList<MatchService.MatchResult> data = FXCollections.observableArrayList(results);
        matchListView.setItems(data);
        matchListView.setCellFactory(param -> new MatchResultCell());
    }


}