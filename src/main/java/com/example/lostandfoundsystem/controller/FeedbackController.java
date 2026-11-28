package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.Feedback;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.FeedbackService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

/**
 * 留言反馈控制器
 */
public class FeedbackController implements Initializable
{
    // ===== 提交反馈 =====
    @FXML
    private TextArea feedbackArea;

    @FXML
    private Label feedbackMessageLabel;

    // ===== 反馈列表 =====
    @FXML
    private ListView<Feedback> feedbackListView;

    @FXML
    private Label countLabel;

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
    private int currentPage = 1;
    private int totalPages = 1;
    private int pageSize = 5;
    private int totalCount = 0;

    // ===== 当前用户 =====
    private User currentUser;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        feedbackListView.setCellFactory(param -> new FeedbackListCell());
        feedbackListView.setItems(feedbackData);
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
     * 刷新数据
     */
    public void refresh()
    {
        loadData();
    }

    /**
     * 加载数据
     */
    private void loadData()
    {
        if (currentUser == null)
        {
            feedbackData.clear();
            updateUI();
            return;
        }

        List<Feedback> allItems = feedbackService.findByUserId(currentUser.getUserId());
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
     * 提交反馈
     */
    @FXML
    private void handleSubmitFeedback()
    {
        if (currentUser == null)
        {
            showFeedbackMessage("请先登录", "error");
            return;
        }

        String content = feedbackArea.getText().trim();
        if (content.isEmpty())
        {
            showFeedbackMessage("反馈内容不能为空", "error");
            return;
        }

        boolean success = feedbackService.submitFeedback(currentUser, content);
        if (success)
        {
            showFeedbackMessage("✅ 反馈提交成功！感谢您的宝贵意见。", "success");
            feedbackArea.clear();
            loadData();
        }
        else
        {
            showFeedbackMessage("❌ 提交失败，请稍后重试", "error");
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
        pageSize = pageSizeCombo.getValue() != null ? pageSizeCombo.getValue() : 5;
        currentPage = 1;
        loadData();
    }

    // ============================================================
    // 辅助方法
    // ============================================================

    private void showFeedbackMessage(String text, String type)
    {
        feedbackMessageLabel.setText(text);
        feedbackMessageLabel.setVisible(true);
        feedbackMessageLabel.setManaged(true);
        feedbackMessageLabel.getStyleClass().clear();

        if ("error".equals(type))
        {
            feedbackMessageLabel.setStyle("-fx-text-fill: #f44336; -fx-font-size: 14px;");
        }
        else if ("success".equals(type))
        {
            feedbackMessageLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 14px; -fx-font-weight: bold;");
        }
        else
        {
            feedbackMessageLabel.setStyle("-fx-text-fill: #78909C; -fx-font-size: 14px;");
        }
    }

    // ============================================================
    // 内部类：自定义 ListCell
    // ============================================================

    private class FeedbackListCell extends ListCell<Feedback>
    {
        private final HBox root = new HBox(8);
        private final VBox contentBox = new VBox(4);
        private final Label timeLabel = new Label();
        private final Label statusLabel = new Label();
        private final Label contentLabel = new Label();
        private final Label replyLabel = new Label();  // 回复内容标签
        private final Region spacer = new Region();

        {
            root.setAlignment(Pos.CENTER_LEFT);
            root.setStyle("-fx-padding: 8 12 8 12; -fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");
            root.setPrefWidth(0);

            timeLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #78909C;");
            statusLabel.setStyle("-fx-font-size: 12px; -fx-padding: 2 8 2 8; -fx-background-radius: 10;");
            contentLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #263238; -fx-wrap-text: true;");
            contentLabel.setMaxWidth(Double.MAX_VALUE);

            // 回复标签样式
            replyLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #1976D2; -fx-wrap-text: true; -fx-background-color: #E3F2FD; -fx-padding: 4 8 4 8; -fx-background-radius: 4;");
            replyLabel.setMaxWidth(Double.MAX_VALUE);
            replyLabel.setVisible(false);
            replyLabel.setManaged(false);

            contentBox.getChildren().addAll(timeLabel, contentLabel, replyLabel);
            HBox.setHgrow(contentBox, Priority.ALWAYS);
            root.getChildren().addAll(contentBox, spacer, statusLabel);
        }

        @Override
        protected void updateItem(Feedback item, boolean empty)
        {
            super.updateItem(item, empty);
            if (empty || item == null)
            {
                setGraphic(null);
                return;
            }

            timeLabel.setText(item.getCreatedAt() != null ?
                    item.getCreatedAt().format(DATE_FORMATTER) : "");
            contentLabel.setText(item.getContent());

            // 显示回复内容
            if (item.getReplyContent() != null && !item.getReplyContent().isEmpty())
            {
                replyLabel.setText("💬 管理员回复：" + item.getReplyContent());
                replyLabel.setVisible(true);
                replyLabel.setManaged(true);
            }
            else
            {
                replyLabel.setVisible(false);
                replyLabel.setManaged(false);
            }

            // 状态标签
            if (Feedback.STATUS_REPLIED.equals(item.getStatus()))
            {
                statusLabel.setText("已回复");
                statusLabel.setStyle("-fx-text-fill: #4CAF50; -fx-background-color: #E8F5E9; -fx-font-weight: bold; -fx-padding: 2 8 2 8; -fx-background-radius: 10;");
            }
            else
            {
                statusLabel.setText("待回复");
                statusLabel.setStyle("-fx-text-fill: #FF9800; -fx-background-color: #FFF3E0; -fx-font-weight: bold; -fx-padding: 2 8 2 8; -fx-background-radius: 10;");
            }

            setGraphic(root);
        }
    }
}