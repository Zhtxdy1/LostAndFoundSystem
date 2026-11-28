package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.Announcement;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.AnnouncementService;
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
 * 公告管理控制器
 */
public class AnnouncementManageController implements Initializable
{
    // ===== 发布公告 =====
    @FXML
    private TextField titleField;

    @FXML
    private TextArea contentArea;

    @FXML
    private Label messageLabel;

    // ===== 公告列表 =====
    @FXML
    private TableView<Announcement> announcementTableView;

    @FXML
    private TableColumn<Announcement, Integer> idColumn;

    @FXML
    private TableColumn<Announcement, String> titleColumn;

    @FXML
    private TableColumn<Announcement, String> contentColumn;

    @FXML
    private TableColumn<Announcement, String> timeColumn;

    @FXML
    private TableColumn<Announcement, Void> actionColumn;

    @FXML
    private Label countLabel;

    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // ===== 服务 =====
    private final AnnouncementService announcementService = new AnnouncementService();
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ===== 数据 =====
    private ObservableList<Announcement> announcementData = FXCollections.observableArrayList();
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
        idColumn.setCellValueFactory(new PropertyValueFactory<>("announcementId"));
        titleColumn.setCellValueFactory(new PropertyValueFactory<>("title"));
        contentColumn.setCellValueFactory(cellData -> {
            Announcement ann = cellData.getValue();
            return new SimpleStringProperty(ann.getContentSummary());
        });
        timeColumn.setCellValueFactory(cellData -> {
            Announcement ann = cellData.getValue();
            String time = ann.getCreatedAt() != null ?
                    ann.getCreatedAt().format(DATE_FORMATTER) : "";
            return new SimpleStringProperty(time);
        });

        // 操作列
        actionColumn.setCellFactory(param -> new TableCell<Announcement, Void>()
        {
            private final HBox container = new HBox(8);
            private final Button editBtn = new Button("修改");
            private final Button deleteBtn = new Button("删除");

            {
                editBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 12 4 12; -fx-cursor: hand; -fx-background-radius: 4;");
                deleteBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 12 4 12; -fx-cursor: hand; -fx-background-radius: 4;");

                editBtn.setOnAction(e -> {
                    Announcement ann = getTableView().getItems().get(getIndex());
                    handleEdit(ann);
                });
                deleteBtn.setOnAction(e -> {
                    Announcement ann = getTableView().getItems().get(getIndex());
                    handleDelete(ann);
                });

                container.getChildren().addAll(editBtn, deleteBtn);
            }

            @Override
            protected void updateItem(Void item, boolean empty)
            {
                super.updateItem(item, empty);
                setGraphic(empty ? null : container);
            }
        });

        announcementTableView.setItems(announcementData);
    }

    /**
     * 加载数据
     */
    private void loadData()
    {
        if (currentAdmin == null)
        {
            announcementData.clear();
            updateUI();
            return;
        }

        List<Announcement> allItems = announcementService.findAll();
        totalCount = allItems.size();
        totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages < 1) totalPages = 1;
        if (currentPage > totalPages) currentPage = totalPages;

        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalCount);

        announcementData.clear();
        if (fromIndex < toIndex)
        {
            announcementData.addAll(allItems.subList(fromIndex, toIndex));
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
     * 发布公告
     */
    @FXML
    private void handlePublish()
    {
        if (currentAdmin == null)
        {
            showMessage("请先登录", "error");
            return;
        }

        String title = titleField.getText().trim();
        String content = contentArea.getText().trim();

        if (title.isEmpty())
        {
            showMessage("请输入公告标题", "error");
            return;
        }
        if (content.isEmpty())
        {
            showMessage("请输入公告内容", "error");
            return;
        }

        boolean success = announcementService.publishAnnouncement(currentAdmin, title, content);
        if (success)
        {
            showMessage("✅ 公告发布成功！", "success");
            titleField.clear();
            contentArea.clear();
            loadData();
        }
        else
        {
            showMessage("❌ 发布失败，请稍后重试", "error");
        }
    }

    /**
     * 重置表单
     */
    @FXML
    private void handleReset()
    {
        titleField.clear();
        contentArea.clear();
        showMessage("已重置", "info");
    }

    /**
     * 修改公告（弹出对话框）
     */
    private void handleEdit(Announcement ann)
    {
        TextInputDialog titleDialog = new TextInputDialog(ann.getTitle());
        titleDialog.setTitle("修改公告");
        titleDialog.setHeaderText("修改公告标题");
        titleDialog.setContentText("标题：");
        Optional<String> titleResult = titleDialog.showAndWait();

        if (!titleResult.isPresent()) return;
        String newTitle = titleResult.get().trim();
        if (newTitle.isEmpty())
        {
            showAlert("标题不能为空");
            return;
        }

        TextInputDialog contentDialog = new TextInputDialog(ann.getContent());
        contentDialog.setTitle("修改公告");
        contentDialog.setHeaderText("修改公告内容");
        contentDialog.setContentText("内容：");
        Optional<String> contentResult = contentDialog.showAndWait();

        if (!contentResult.isPresent()) return;
        String newContent = contentResult.get().trim();
        if (newContent.isEmpty())
        {
            showAlert("内容不能为空");
            return;
        }

        boolean success = announcementService.updateAnnouncement(
                currentAdmin, ann.getAnnouncementId(), newTitle, newContent
        );
        if (success)
        {
            loadData();
            showAlert("✅ 修改成功");
        }
        else
        {
            showAlert("❌ 修改失败，请稍后重试");
        }
    }

    /**
     * 删除公告
     */
    private void handleDelete(Announcement ann)
    {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("删除确认");
        confirm.setHeaderText("确定要删除该公告吗？");
        confirm.setContentText("标题：" + ann.getTitle());

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK)
        {
            boolean success = announcementService.deleteAnnouncement(currentAdmin, ann.getAnnouncementId());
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

    private void showMessage(String text, String type)
    {
        messageLabel.setText(text);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
        messageLabel.getStyleClass().clear();

        if ("error".equals(type))
        {
            messageLabel.setStyle("-fx-text-fill: #f44336; -fx-font-size: 14px;");
        }
        else if ("success".equals(type))
        {
            messageLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 14px; -fx-font-weight: bold;");
        }
        else
        {
            messageLabel.setStyle("-fx-text-fill: #78909C; -fx-font-size: 14px;");
        }
    }

    private void showAlert(String message)
    {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("提示");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}