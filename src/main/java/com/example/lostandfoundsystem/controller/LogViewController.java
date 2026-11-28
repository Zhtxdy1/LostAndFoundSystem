package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.Log;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.LogService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/**
 * 操作日志控制器
 */
public class LogViewController implements Initializable
{
    // ===== 搜索栏 =====
    @FXML
    private TextField userIdField;

    @FXML
    private ComboBox<String> actionCombo;

    @FXML
    private DatePicker startDatePicker;

    @FXML
    private DatePicker endDatePicker;

    // ===== 统计 =====
    @FXML
    private Label countLabel;

    // ===== 表格 =====
    @FXML
    private TableView<Log> logTableView;

    @FXML
    private TableColumn<Log, Integer> idColumn;

    @FXML
    private TableColumn<Log, String> userColumn;

    @FXML
    private TableColumn<Log, String> actionColumn;

    @FXML
    private TableColumn<Log, String> contentColumn;

    @FXML
    private TableColumn<Log, String> timeColumn;

    // ===== 分页 =====
    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // ===== 服务 =====
    private final LogService logService = new LogService();
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ===== 数据 =====
    private ObservableList<Log> logData = FXCollections.observableArrayList();
    private int currentPage = 1;
    private int totalPages = 1;
    private int pageSize = 20;
    private int totalCount = 0;

    // ===== 当前管理员 =====
    private User currentAdmin;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        initTableColumns();
        initActionCombo();
        loadData();
    }

    /**
     * 设置当前管理员
     */
    public void setCurrentUser(User user)
    {
        this.currentAdmin = user;
    }

    /**
     * 初始化表格列
     */
    private void initTableColumns()
    {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("logId"));
        userColumn.setCellValueFactory(cellData -> {
            Log log = cellData.getValue();
            String userInfo = log.getUsername() != null ?
                    log.getUsername() + "(" + log.getStudentId() + ")" :
                    "[系统]";
            return new SimpleStringProperty(userInfo);
        });
        actionColumn.setCellValueFactory(cellData -> {
            Log log = cellData.getValue();
            return new SimpleStringProperty(log.getActionText());
        });
        contentColumn.setCellValueFactory(new PropertyValueFactory<>("content"));
        timeColumn.setCellValueFactory(cellData -> {
            Log log = cellData.getValue();
            String time = log.getCreatedAt() != null ?
                    log.getCreatedAt().format(DATE_FORMATTER) : "";
            return new SimpleStringProperty(time);
        });

        logTableView.setItems(logData);
    }

    /**
     * 初始化操作类型下拉框
     */
    private void initActionCombo()
    {
        actionCombo.getItems().add("全部");
        actionCombo.getItems().addAll(
                Log.ACTION_LOGIN,
                Log.ACTION_LOGOUT,
                Log.ACTION_REGISTER,
                Log.ACTION_PUBLISH_LOST,
                Log.ACTION_PUBLISH_FOUND,
                Log.ACTION_UPDATE_LOST,
                Log.ACTION_UPDATE_FOUND,
                Log.ACTION_DELETE_LOST,
                Log.ACTION_DELETE_FOUND,
                Log.ACTION_AUDIT_LOST,
                Log.ACTION_AUDIT_FOUND,
                Log.ACTION_AUDIT_CLAIM,
                Log.ACTION_CLAIM_ITEM,
                Log.ACTION_RETURN_ITEM,
                Log.ACTION_DELETE_USER,
                Log.ACTION_DISABLE_USER,
                Log.ACTION_ENABLE_USER,
                Log.ACTION_EXPORT_EXCEL,
                Log.ACTION_BACKUP_DB
        );
        actionCombo.getSelectionModel().selectFirst();
        actionCombo.setConverter(new javafx.util.StringConverter<String>()
        {
            @Override
            public String toString(String s)
            {
                return s != null ? s : "";
            }

            @Override
            public String fromString(String s)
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
        Integer userId = null;
        String userIdText = userIdField.getText().trim();
        if (!userIdText.isEmpty())
        {
            try
            {
                userId = Integer.parseInt(userIdText);
            }
            catch (NumberFormatException e)
            {
                userId = null;
            }
        }

        String action = actionCombo.getSelectionModel().getSelectedItem();
        if ("全部".equals(action)) action = null;

        LocalDateTime start = null;
        LocalDateTime end = null;
        if (startDatePicker.getValue() != null)
        {
            start = LocalDateTime.of(startDatePicker.getValue(), LocalTime.MIN);
        }
        if (endDatePicker.getValue() != null)
        {
            end = LocalDateTime.of(endDatePicker.getValue(), LocalTime.MAX);
        }

        // 查询
        List<Log> allItems = logService.findByFilters(userId, action, start, end);
        totalCount = allItems.size();
        totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages < 1) totalPages = 1;
        if (currentPage > totalPages) currentPage = totalPages;

        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalCount);

        logData.clear();
        if (fromIndex < toIndex)
        {
            logData.addAll(allItems.subList(fromIndex, toIndex));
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
    // 搜索/重置事件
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
        userIdField.clear();
        actionCombo.getSelectionModel().selectFirst();
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);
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
        pageSize = pageSizeCombo.getValue() != null ? pageSizeCombo.getValue() : 20;
        currentPage = 1;
        loadData();
    }
}