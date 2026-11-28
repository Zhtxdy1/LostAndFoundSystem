package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.UserService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

/**
 * 用户管理控制器
 */
public class UserManageController implements Initializable
{
    // ===== 表格 =====
    @FXML
    private TableView<User> userTableView;

    @FXML
    private TableColumn<User, Integer> idColumn;

    @FXML
    private TableColumn<User, String> nameColumn;

    @FXML
    private TableColumn<User, String> studentIdColumn;

    @FXML
    private TableColumn<User, String> departmentColumn;

    @FXML
    private TableColumn<User, String> phoneColumn;

    @FXML
    private TableColumn<User, String> roleColumn;

    @FXML
    private TableColumn<User, String> statusColumn;

    @FXML
    private TableColumn<User, Void> actionColumn;

    // ===== 搜索 =====
    @FXML
    private TextField searchField;

    // ===== 统计 =====
    @FXML
    private Label countLabel;

    // ===== 分页 =====
    @FXML
    private Label pageInfoLabel;

    @FXML
    private ComboBox<Integer> pageSizeCombo;

    // ===== 服务 =====
    private final UserService userService = new UserService();

    // ===== 数据 =====
    private ObservableList<User> userData = FXCollections.observableArrayList();
    private List<User> allUsers = FXCollections.observableArrayList();
    private int currentPage = 1;
    private int totalPages = 1;
    private int pageSize = 10;
    private int totalCount = 0;

    // ===== 当前管理员用户 =====
    private User currentAdmin;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        initTableColumns();
        loadData();
    }

    /**
     * 设置当前管理员用户
     */
    public void setCurrentUser(User admin)
    {
        this.currentAdmin = admin;
    }

    /**
     * 初始化表格列
     */
    private void initTableColumns()
    {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("userId"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        studentIdColumn.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        departmentColumn.setCellValueFactory(new PropertyValueFactory<>("department"));
        phoneColumn.setCellValueFactory(new PropertyValueFactory<>("phone"));
        roleColumn.setCellValueFactory(cellData -> {
            User u = cellData.getValue();
            return new SimpleStringProperty("admin".equals(u.getRole()) ? "管理员" : "普通用户");
        });
        statusColumn.setCellValueFactory(cellData -> {
            User u = cellData.getValue();
            return new SimpleStringProperty("active".equals(u.getStatus()) ? "正常" : "已禁用");
        });

        // 操作列
        actionColumn.setCellFactory(param -> new TableCell<User, Void>()
        {
            private final Button toggleBtn = new Button();
            private final Button resetPwdBtn = new Button("重置密码");
            private final HBox container = new HBox(6);

            {
                resetPwdBtn.setStyle("-fx-background-color: #FF9800; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 10 4 10; -fx-cursor: hand; -fx-background-radius: 4;");
                resetPwdBtn.setOnAction(e -> handleResetPassword(getTableView().getItems().get(getIndex())));

                container.getChildren().addAll(toggleBtn, resetPwdBtn);

                toggleBtn.setOnAction(e -> handleToggleStatus(getTableView().getItems().get(getIndex())));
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

                User user = getTableView().getItems().get(getIndex());

                // 不能操作自己
                if (currentAdmin != null && user.getUserId().equals(currentAdmin.getUserId()))
                {
                    toggleBtn.setDisable(true);
                    resetPwdBtn.setDisable(true);
                    toggleBtn.setText("自己");
                    toggleBtn.setStyle("-fx-background-color: #BDBDBD; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 10 4 10; -fx-background-radius: 4;");
                }
                else
                {
                    toggleBtn.setDisable(false);
                    resetPwdBtn.setDisable(false);
                    if ("active".equals(user.getStatus()))
                    {
                        toggleBtn.setText("禁用");
                        toggleBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 10 4 10; -fx-cursor: hand; -fx-background-radius: 4;");
                    }
                    else
                    {
                        toggleBtn.setText("启用");
                        toggleBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 10 4 10; -fx-cursor: hand; -fx-background-radius: 4;");
                    }
                }

                setGraphic(container);
            }
        });

        userTableView.setItems(userData);
    }

    /**
     * 加载数据
     */
    private void loadData()
    {
        allUsers = userService.findAll();
        // 根据搜索过滤
        String keyword = searchField.getText().trim();
        if (!keyword.isEmpty())
        {
            allUsers = allUsers.stream()
                    .filter(u -> u.getUsername().contains(keyword) ||
                            u.getStudentId().contains(keyword))
                    .collect(Collectors.toList());
        }

        totalCount = allUsers.size();
        totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages < 1) totalPages = 1;
        if (currentPage > totalPages) currentPage = totalPages;

        int fromIndex = (currentPage - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, totalCount);

        userData.clear();
        if (fromIndex < toIndex)
        {
            userData.addAll(allUsers.subList(fromIndex, toIndex));
        }

        updateUI();
    }

    /**
     * 更新界面
     */
    private void updateUI()
    {
        countLabel.setText("共 " + totalCount + " 位用户");
        pageInfoLabel.setText("第 " + currentPage + " / " + totalPages + " 页");
    }

    // ============================================================
    // 操作处理
    // ============================================================

    /**
     * 切换用户状态（启用/禁用）
     */
    private void handleToggleStatus(User user)
    {
        if (currentAdmin == null) return;

        String newStatus = "active".equals(user.getStatus()) ? "disabled" : "active";
        String action = newStatus.equals("active") ? "启用" : "禁用";

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("确认操作");
        confirm.setHeaderText(action + "用户");
        confirm.setContentText("确定要" + action + "用户 " + user.getUsername() + " 吗？");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK)
        {
            boolean success;
            if (newStatus.equals("active"))
            {
                success = userService.enableUser(currentAdmin, user.getUserId());
            }
            else
            {
                success = userService.disableUser(currentAdmin, user.getUserId());
            }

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

    /**
     * 重置用户密码
     */
    private void handleResetPassword(User user)
    {
        if (currentAdmin == null) return;

        TextInputDialog dialog = new TextInputDialog("123456");
        dialog.setTitle("重置密码");
        dialog.setHeaderText("重置用户 " + user.getUsername() + " 的密码");
        dialog.setContentText("请输入新密码（默认 123456）：");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(newPassword -> {
            if (newPassword.trim().isEmpty())
            {
                showAlert("密码不能为空");
                return;
            }
            if (newPassword.trim().length() < 6)
            {
                showAlert("密码长度至少为6位");
                return;
            }

            boolean success = userService.resetPassword(
                    currentAdmin,
                    user.getUserId(),
                    newPassword.trim()
            );

            if (success)
            {
                Alert info = new Alert(Alert.AlertType.INFORMATION);
                info.setTitle("成功");
                info.setHeaderText(null);
                info.setContentText("密码重置成功！");
                info.showAndWait();
            }
            else
            {
                showAlert("重置失败，请稍后重试");
            }
        });
    }

    /**
     * 新增管理员
     */
    @FXML
    private void handleAddAdmin()
    {

        // 简化，这里显示一个提示框引导到注册页面
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("新增管理员");
        alert.setHeaderText(null);
        alert.setContentText("请使用普通注册功能，然后在数据库中手动将 role 设置为 'admin'，\n或通过 SQL 命令添加管理员。");
        alert.showAndWait();
    }

    // ============================================================
    // 搜索和分页事件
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
        searchField.clear();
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