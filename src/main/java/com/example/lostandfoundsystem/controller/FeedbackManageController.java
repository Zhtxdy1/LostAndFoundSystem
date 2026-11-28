package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.Feedback;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.FeedbackService;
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
import java.util.stream.Collectors;

/**
 * 留言管理控制器（管理员）
 */
public class FeedbackManageController implements Initializable
{
    // ===== 筛选栏 =====
    @FXML
    private ComboBox<String> statusFilterCombo;

    @FXML
    private TextField keywordField;

    // ===== 统计 =====
    @FXML
    private Label countLabel;

    // ===== 表格 =====
    @FXML
    private TableView<Feedback> feedbackTableView;

    @FXML
    private TableColumn<Feedback, Integer> idColumn;

    @FXML
    private TableColumn<Feedback, String> userColumn;

    @FXML
    private TableColumn<Feedback, String> contentColumn;

    @FXML
    private TableColumn<Feedback, String> timeColumn;

    @FXML
    private TableColumn<Feedback, String> statusColumn;

    @FXML
    private TableColumn<Feedback, Void> actionColumn;

    // ===== 分页 =====
    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // ===== 服务 =====
    private final FeedbackService feedbackService = new FeedbackService();
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ===== 数据 =====
    private ObservableList<Feedback> feedbackData = FXCollections.observableArrayList();
    private List<Feedback> allItems = null;
    private int currentPage = 1;
    private int totalPages = 1;
    private int pageSize = 10;
    private int totalCount = 0;

    // ===== 当前管理员 =====
    private User currentAdmin;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        initTableColumns();
        statusFilterCombo.getSelectionModel().selectFirst();
        statusFilterCombo.setOnAction(e -> {
            currentPage = 1;
            loadData();
        });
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
        idColumn.setCellValueFactory(new PropertyValueFactory<>("feedbackId"));
        userColumn.setCellValueFactory(cellData -> {
            Feedback f = cellData.getValue();
            return new SimpleStringProperty(f.getUsername() + "(" + f.getStudentId() + ")");
        });
        contentColumn.setCellValueFactory(cellData -> {
            Feedback f = cellData.getValue();
            return new SimpleStringProperty(f.getContentSummary());
        });
        timeColumn.setCellValueFactory(cellData -> {
            Feedback f = cellData.getValue();
            String time = f.getCreatedAt() != null ?
                    f.getCreatedAt().format(DATE_FORMATTER) : "";
            return new SimpleStringProperty(time);
        });
        statusColumn.setCellValueFactory(cellData -> {
            Feedback f = cellData.getValue();
            return new SimpleStringProperty(f.getStatusText());
        });

        // 操作列
        actionColumn.setCellFactory(param -> new TableCell<Feedback, Void>()
        {
            private final Button detailBtn = new Button("查看详情");
            private final Button replyBtn = new Button("标记已回复");
            private final HBox container = new HBox(8);

            {
                detailBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 10 4 10; -fx-cursor: hand; -fx-background-radius: 4;");
                replyBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 10 4 10; -fx-cursor: hand; -fx-background-radius: 4;");

                detailBtn.setOnAction(e -> {
                    Feedback item = getTableView().getItems().get(getIndex());
                    showDetail(item);
                });
                replyBtn.setOnAction(e -> {
                    Feedback item = getTableView().getItems().get(getIndex());
                    handleReply(item);
                });

                container.setAlignment(Pos.CENTER);
                container.getChildren().addAll(detailBtn, replyBtn);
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

                Feedback f = getTableView().getItems().get(getIndex());
                if (Feedback.STATUS_REPLIED.equals(f.getStatus()))
                {
                    replyBtn.setDisable(true);
                    replyBtn.setStyle("-fx-background-color: #BDBDBD; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 10 4 10; -fx-cursor: default; -fx-background-radius: 4;");
                }
                else
                {
                    replyBtn.setDisable(false);
                    replyBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 10 4 10; -fx-cursor: hand; -fx-background-radius: 4;");
                }

                setGraphic(container);
            }
        });

        feedbackTableView.setItems(feedbackData);
    }

    /**
     * 加载数据
     */
    private void loadData()
    {
        if (currentAdmin == null) return;

        // 获取所有数据
        allItems = feedbackService.findAll();

        // 状态筛选
        String statusFilter = statusFilterCombo.getSelectionModel().getSelectedItem();
        if (statusFilter != null && !"全部".equals(statusFilter))
        {
            String status = "待回复".equals(statusFilter) ? Feedback.STATUS_UNREAD : Feedback.STATUS_REPLIED;
            allItems = allItems.stream()
                    .filter(f -> status.equals(f.getStatus()))
                    .collect(Collectors.toList());
        }

        // 关键词筛选
        String keyword = keywordField.getText().trim();
        if (!keyword.isEmpty())
        {
            allItems = allItems.stream()
                    .filter(f -> f.getContent().contains(keyword) ||
                            (f.getUsername() != null && f.getUsername().contains(keyword)) ||
                            (f.getStudentId() != null && f.getStudentId().contains(keyword)))
                    .collect(Collectors.toList());
        }

        totalCount = allItems.size();
        totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages < 1) totalPages = 1;
        if (currentPage > totalPages) currentPage = totalPages;

        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalCount);

        feedbackData.clear();
        if (fromIndex < toIndex)
        {
            feedbackData.addAll(allItems.subList(fromIndex, toIndex));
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
     * 查看详情
     */
    private void showDetail(Feedback item)
    {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("反馈详情");
        alert.setHeaderText("反馈ID: " + item.getFeedbackId());

        StringBuilder content = new StringBuilder();
        content.append("提交用户：").append(item.getUsername()).append("（").append(item.getStudentId()).append("）\n");
        content.append("电话：").append(item.getPhone()).append("\n");
        content.append("提交时间：").append(item.getCreatedAt() != null ?
                item.getCreatedAt().format(DATE_FORMATTER) : "").append("\n");
        content.append("状态：").append(item.getStatusText()).append("\n");
        content.append("内容：\n").append(item.getContent());
        if (item.getReplyContent() != null && !item.getReplyContent().isEmpty())
        {
            content.append("\n\n【管理员回复】\n").append(item.getReplyContent());
        }

        alert.setContentText(content.toString());
        alert.showAndWait();

    }

    /**
     * 回复反馈（弹出回复输入框）
     */
    private void handleReply(Feedback item)
    {
        if (currentAdmin == null) return;

        if (Feedback.STATUS_REPLIED.equals(item.getStatus()))
        {
            showAlert("该反馈已回复");
            return;
        }

        // 弹出回复输入对话框
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("回复反馈");
        dialog.setHeaderText("回复用户：" + item.getUsername() + "（" + item.getStudentId() + "）");
        dialog.setContentText("请输入回复内容：");
        dialog.getEditor().setPromptText("请填写回复内容...");
        dialog.getEditor().setPrefHeight(80);

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(reply -> {
            if (reply.trim().isEmpty())
            {
                showAlert("回复内容不能为空");
                return;
            }

            boolean success = feedbackService.replyFeedback(currentAdmin, item.getFeedbackId(), reply.trim());
            if (success)
            {
                loadData();
            }
            else
            {
                showAlert("回复失败，请稍后重试");
            }
        });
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
        statusFilterCombo.getSelectionModel().selectFirst();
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