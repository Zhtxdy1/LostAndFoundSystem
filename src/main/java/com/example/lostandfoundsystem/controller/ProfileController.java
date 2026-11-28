package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.UserService;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * 个人信息控制器
 */
public class ProfileController implements Initializable
{
    // ===== 基本信息 =====
    @FXML
    private TextField usernameField;

    @FXML
    private TextField studentIdField;

    @FXML
    private TextField departmentField;

    @FXML
    private TextField phoneField;

    @FXML
    private TextField emailField;

    @FXML
    private TextField roleField;

    @FXML
    private TextField statusField;

    @FXML
    private Label profileMessageLabel;

    // ===== 修改密码 =====
    @FXML
    private PasswordField oldPasswordField;

    @FXML
    private PasswordField newPasswordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Label passwordMessageLabel;

    // ===== 服务 =====
    private final UserService userService = new UserService();

    // ===== 当前用户 =====
    private User currentUser;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        // 初始化由 setCurrentUser 触发
    }

    /**
     * 设置当前用户
     */
    public void setCurrentUser(User user)
    {
        this.currentUser = user;
        if (user != null)
        {
            loadUserData();
        }
    }

    /**
     * 加载用户数据到表单
     */
    private void loadUserData()
    {
        // 使用最新数据（从数据库重新查询，确保数据最新）
        User latest = userService.findById(currentUser.getUserId());
        if (latest == null)
        {
            latest = currentUser;
        }

        usernameField.setText(latest.getUsername());
        studentIdField.setText(latest.getStudentId());
        departmentField.setText(latest.getDepartment() != null ? latest.getDepartment() : "");
        phoneField.setText(latest.getPhone());
        emailField.setText(latest.getEmail() != null ? latest.getEmail() : "");
        roleField.setText("admin".equals(latest.getRole()) ? "管理员" : "普通用户");
        statusField.setText("active".equals(latest.getStatus()) ? "正常" : "已禁用");

        // 更新 currentUser 引用
        this.currentUser = latest;
    }

    /**
     * 保存个人信息
     */
    @FXML
    private void handleSaveProfile()
    {
        if (currentUser == null)
        {
            showProfileMessage("请先登录", "error");
            return;
        }

        // 获取表单数据
        String username = usernameField.getText().trim();
        String department = departmentField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();

        // 校验
        if (username.isEmpty())
        {
            showProfileMessage("姓名不能为空", "error");
            return;
        }
        if (phone.isEmpty())
        {
            showProfileMessage("联系电话不能为空", "error");
            return;
        }

        // 构建更新对象
        User updateUser = new User();
        updateUser.setUserId(currentUser.getUserId());
        updateUser.setUsername(username);
        updateUser.setDepartment(department.isEmpty() ? null : department);
        updateUser.setPhone(phone);
        updateUser.setEmail(email.isEmpty() ? null : email);

        // 调用服务
        boolean success = userService.updateProfile(updateUser);
        if (success)
        {
            showProfileMessage("✅ 个人信息修改成功！", "success");
            // 更新当前用户信息
            currentUser = userService.findById(currentUser.getUserId());
        }
        else
        {
            showProfileMessage("❌ 修改失败，请稍后重试", "error");
        }
    }

    /**
     * 修改密码
     */
    @FXML
    private void handleChangePassword()
    {
        if (currentUser == null)
        {
            showPasswordMessage("请先登录", "error");
            return;
        }

        String oldPassword = oldPasswordField.getText();
        String newPassword = newPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        // 校验
        if (oldPassword.isEmpty())
        {
            showPasswordMessage("请输入当前密码", "error");
            return;
        }
        if (newPassword.isEmpty())
        {
            showPasswordMessage("请设置新密码", "error");
            return;
        }
        if (newPassword.length() < 6)
        {
            showPasswordMessage("新密码长度至少为6位", "error");
            return;
        }
        if (!newPassword.equals(confirmPassword))
        {
            showPasswordMessage("两次输入的密码不一致", "error");
            return;
        }

        // 调用服务
        boolean success = userService.changePassword(
                currentUser.getUserId(),
                oldPassword,
                newPassword
        );

        if (success)
        {
            showPasswordMessage("✅ 密码修改成功！", "success");
            // 清空密码框
            oldPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();
        }
        else
        {
            showPasswordMessage("❌ 修改失败，当前密码可能不正确", "error");
        }
    }

    // ============================================================
    // 辅助方法
    // ============================================================

    private void showProfileMessage(String text, String type)
    {
        profileMessageLabel.setText(text);
        profileMessageLabel.setVisible(true);
        profileMessageLabel.setManaged(true);
        profileMessageLabel.getStyleClass().clear();

        if ("error".equals(type))
        {
            profileMessageLabel.setStyle("-fx-text-fill: #f44336; -fx-font-size: 14px;");
        }
        else if ("success".equals(type))
        {
            profileMessageLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 14px; -fx-font-weight: bold;");
        }
        else
        {
            profileMessageLabel.setStyle("-fx-text-fill: #78909C; -fx-font-size: 14px;");
        }
    }

    private void showPasswordMessage(String text, String type)
    {
        passwordMessageLabel.setText(text);
        passwordMessageLabel.setVisible(true);
        passwordMessageLabel.setManaged(true);
        passwordMessageLabel.getStyleClass().clear();

        if ("error".equals(type))
        {
            passwordMessageLabel.setStyle("-fx-text-fill: #f44336; -fx-font-size: 14px;");
        }
        else if ("success".equals(type))
        {
            passwordMessageLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 14px; -fx-font-weight: bold;");
        }
        else
        {
            passwordMessageLabel.setStyle("-fx-text-fill: #78909C; -fx-font-size: 14px;");
        }
    }
}