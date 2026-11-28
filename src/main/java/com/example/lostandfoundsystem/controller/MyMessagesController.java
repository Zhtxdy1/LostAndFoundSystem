package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.Message;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.MessageService;
import javafx.beans.property.SimpleStringProperty;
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
 * 我的消息控制器
 */
public class MyMessagesController implements Initializable
{
    // ===== 标题栏 =====
    @FXML
    private Label unreadLabel;

    // ===== 列表 =====
    @FXML
    private ListView<Message> messageListView;

    // ===== 分页 =====
    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // ===== 详情区域 =====
    @FXML
    private Label noSelectionLabel;

    @FXML
    private VBox detailContainer;

    @FXML
    private Label detailTitle;

    @FXML
    private Label detailStatus;

    @FXML
    private Label detailTime;

    @FXML
    private Label detailContent;

    @FXML
    private Button markReadBtn;

    // ===== 服务 =====
    private final MessageService messageService = new MessageService();
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ===== 数据 =====
    private ObservableList<Message> messageData = FXCollections.observableArrayList();
    private List<Message> allMessages;
    private int currentPage = 1;
    private int totalPages = 1;
    private int pageSize = 10;
    private int totalCount = 0;

    // ===== 当前用户 =====
    private User currentUser;

    // ===== 当前选中的消息 =====
    private Message selectedMessage;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        messageListView.setCellFactory(param -> new MessageListCell());
        messageListView.setItems(messageData);
        messageListView.getSelectionModel().selectedItemProperty().addListener(
                (obs, oldVal, newVal) -> {
                    if (newVal != null)
                    {
                        selectedMessage = newVal;
                        showDetail(newVal);
                    }
                }
        );

        // 默认选中第一项（加载数据后设置）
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
     * 加载数据
     */
    private void loadData()
    {
        if (currentUser == null)
        {
            messageData.clear();
            updateUI();
            return;
        }

        allMessages = messageService.getInbox(currentUser.getUserId());
        totalCount = allMessages.size();
        totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages < 1) totalPages = 1;
        if (currentPage > totalPages) currentPage = totalPages;

        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalCount);

        messageData.clear();
        if (fromIndex < toIndex)
        {
            messageData.addAll(allMessages.subList(fromIndex, toIndex));
        }

        // 默认选中第一条
        if (!messageData.isEmpty())
        {
            messageListView.getSelectionModel().selectFirst();
        }
        else
        {
            showEmptyDetail();
        }

        updateUI();
    }

    /**
     * 更新界面（统计、分页）
     */
    private void updateUI()
    {
        if (currentUser == null) return;

        int unread = messageService.countUnread(currentUser.getUserId());
        unreadLabel.setText("未读：" + unread + " 条");

        pageInfoLabel.setText(currentPage + " / " + totalPages);
    }

    /**
     * 显示消息详情
     */
    private void showDetail(Message msg)
    {
        noSelectionLabel.setVisible(false);
        noSelectionLabel.setManaged(false);
        detailContainer.setVisible(true);
        detailContainer.setManaged(true);

        detailTitle.setText(msg.getTitle());
        detailTime.setText(msg.getCreatedAt() != null ?
                msg.getCreatedAt().format(DATE_FORMATTER) : "");
        detailContent.setText(msg.getContent());

        // 状态显示
        if (msg.getIsRead() != null && msg.getIsRead())
        {
            detailStatus.setText("已读");
            detailStatus.setStyle("-fx-background-color: #E8F5E9; -fx-text-fill: #4CAF50; -fx-font-weight: bold;");
            markReadBtn.setDisable(true);
            markReadBtn.setStyle("-fx-background-color: #BDBDBD; -fx-text-fill: white; -fx-cursor: default;");
        }
        else
        {
            detailStatus.setText("未读");
            detailStatus.setStyle("-fx-background-color: #FFEBEE; -fx-text-fill: #f44336; -fx-font-weight: bold;");
            markReadBtn.setDisable(false);
            markReadBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-cursor: hand;");
        }
    }

    /**
     * 清空详情区域（无消息时）
     */
    private void showEmptyDetail()
    {
        noSelectionLabel.setVisible(true);
        noSelectionLabel.setManaged(true);
        detailContainer.setVisible(false);
        detailContainer.setManaged(false);
    }

    /**
     * 标记当前消息为已读
     */
    @FXML
    private void handleMarkRead()
    {
        if (selectedMessage == null || currentUser == null) return;

        // 如果已读则跳过
        if (selectedMessage.getIsRead() != null && selectedMessage.getIsRead()) return;

        boolean success = messageService.markAsRead(selectedMessage.getMessageId());
        if (success)
        {
            // 更新本地数据
            selectedMessage.setIsRead(true);
            // 刷新列表和详情
            messageListView.refresh();
            showDetail(selectedMessage);
            // 更新未读数
            updateUI();
        }
    }

    /**
     * 全部已读
     */
    @FXML
    private void handleMarkAllRead()
    {
        if (currentUser == null) return;

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("确认");
        confirm.setHeaderText("确定要将所有消息标记为已读吗？");
        confirm.setContentText("此操作不可撤销。");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        int count = messageService.markAllAsRead(currentUser.getUserId());
        if (count > 0)
        {
            // 刷新列表
            loadData();
        }
        else
        {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("提示");
            alert.setHeaderText(null);
            alert.setContentText("没有未读消息需要标记");
            alert.showAndWait();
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
    // 内部类：自定义 ListCell
    // ============================================================

    private class MessageListCell extends ListCell<Message>
    {
        private final HBox root = new HBox(10);
        private final VBox contentBox = new VBox(4);
        private final Label titleLabel = new Label();
        private final Label timeLabel = new Label();
        private final Label unreadDot = new Label("●");
        private final Region spacer = new Region();

        {
            root.setAlignment(Pos.CENTER_LEFT);
            root.setStyle("-fx-padding: 10 12 10 12; -fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");
            root.setPrefWidth(0);

            titleLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #263238; -fx-font-weight: 600;");
            timeLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #78909C;");
            unreadDot.setStyle("-fx-text-fill: #f44336; -fx-font-size: 12px;");

            contentBox.getChildren().addAll(titleLabel, timeLabel);
            HBox.setHgrow(contentBox, Priority.ALWAYS);
            root.getChildren().addAll(contentBox, spacer, unreadDot);
        }

        @Override
        protected void updateItem(Message item, boolean empty)
        {
            super.updateItem(item, empty);
            if (empty || item == null)
            {
                setGraphic(null);
                return;
            }

            titleLabel.setText(item.getTitle());
            timeLabel.setText(item.getCreatedAt() != null ?
                    item.getCreatedAt().format(DATE_FORMATTER) : "");

            // 是否已读：未读显示红点，已读隐藏
            if (item.getIsRead() != null && item.getIsRead())
            {
                unreadDot.setVisible(false);
                titleLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #78909C; -fx-font-weight: 400;");
            }
            else
            {
                unreadDot.setVisible(true);
                titleLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #263238; -fx-font-weight: 600;");
            }

            setGraphic(root);
        }
    }
}