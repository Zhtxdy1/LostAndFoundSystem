package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.LostItem;
import com.example.lostandfoundsystem.service.CategoryService;
import com.example.lostandfoundsystem.service.LostItemService;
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
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/**
 * 寻物大厅控制器
 */
public class LostHallController implements Initializable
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
    private TableColumn<LostItem, String> statusColumn;

    // ===== 分页 =====
    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // 右侧详情面板
    @FXML
    private VBox detailPanel;

    @FXML
    private Label detailItemName, detailCategory, detailLocation,
            detailTime, detailPublisher, detailStatus, detailDescription;

    @FXML
    private ListView<MatchService.MatchResult> matchListView;



    // ===== 服务 =====
    private final LostItemService lostItemService = new LostItemService();
    private final CategoryService categoryService = new CategoryService();
    private final MatchService matchService = new MatchService();

    // ===== 数据 =====
    private ObservableList<LostItem> lostData = FXCollections.observableArrayList();
    private int currentPage = 1;
    private int totalPages = 1;
    private int pageSize = 10;
    private int totalCount = 0;

    // ===== 日期格式化 =====
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        initTableColumns();
        initCategoryCombo();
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
        statusColumn.setCellValueFactory(cellData -> {
            LostItem item = cellData.getValue();
            return new SimpleStringProperty(item.getStatusText());
        });

        // 双击行查看详情（预留）
        lostTableView.setRowFactory(tv -> {
            TableRow<LostItem> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty())
                {
                    showDetail(row.getItem());
                }
            });
            return row;
        });

        lostTableView.setItems(lostData);

        lostTableView.getSelectionModel().selectedItemProperty().addListener(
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
     * 加载数据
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

        // 查询数据（获取所有已通过的）
        List<LostItem> allItems = lostItemService.search(
                categoryId, startDate, endDate, location, keyword,
                LostItem.STATUS_APPROVED
        );

        totalCount = allItems.size();
        totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages < 1) totalPages = 1;
        if (currentPage > totalPages) currentPage = totalPages;

        // 分页
        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalCount);

        lostData.clear();
        if (fromIndex < toIndex)
        {
            List<LostItem> pageItems = allItems.subList(fromIndex, toIndex);
            lostData.addAll(pageItems);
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
     * 双击查看详情（预留）
     */
    private void showDetail(LostItem item)
    {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("寻物详情");
        alert.setHeaderText(item.getItemName());
        alert.setContentText(
                "物品名称：" + item.getItemName() + "\n" +
                        "分类：" + item.getCategoryName() + "\n" +
                        "丢失地点：" + item.getLostLocation() + "\n" +
                        "丢失时间：" + (item.getLostTime() != null ?
                        item.getLostTime().format(DATE_FORMATTER) : "") + "\n" +
                        "发布者：" + item.getUsername() + "\n" +
                        "状态：" + item.getStatusText() + "\n" +
                        "描述：" + item.getDescription()
        );
        alert.showAndWait();
    }

    private void showDetailAboutMatch(LostItem item)
    {
        detailItemName.setText(item.getItemName());
        detailCategory.setText("分类：" + item.getCategoryName());
        detailLocation.setText("丢失地点：" + item.getLostLocation());
        detailTime.setText("丢失时间：" + (item.getLostTime() != null ?
                item.getLostTime().format(DATE_FORMATTER) : ""));
        detailPublisher.setText("发布者：" + item.getUsername());
        detailStatus.setText("状态：" + item.getStatusText());
        detailDescription.setText("描述：" + (item.getDescription() != null ? item.getDescription() : "无"));
    }

    private void loadMatchList(LostItem item)
    {
        List<MatchService.MatchResult> results = matchService.matchLostWithFound(item);
        ObservableList<MatchService.MatchResult> data = FXCollections.observableArrayList(results);
        matchListView.setItems(data);
        matchListView.setCellFactory(param -> new MatchResultCell());
    }

}