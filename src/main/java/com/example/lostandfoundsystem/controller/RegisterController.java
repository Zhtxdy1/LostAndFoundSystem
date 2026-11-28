package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.UserService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * 注册控制器
 */
public class RegisterController
{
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
    private PasswordField passwordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Label messageLabel;

    private final UserService userService = new UserService();

    /**
     * 处理注册
     */
    @FXML
    private void handleRegister()
    {
        String username = usernameField.getText().trim();
        String studentId = studentIdField.getText().trim();
        String department = departmentField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        // --- 表单校验 ---

        if (username.isEmpty())
        {
            showMessage("请输入姓名", "error");
            return;
        }
        if (studentId.isEmpty())
        {
            showMessage("请输入学号/工号", "error");
            return;
        }
        if (phone.isEmpty())
        {
            showMessage("请输入联系电话", "error");
            return;
        }
        if (password.isEmpty())
        {
            showMessage("请设置密码", "error");
            return;
        }
        if (password.length() < 6)
        {
            showMessage("密码长度至少为6位", "error");
            return;
        }
        if (!password.equals(confirmPassword))
        {
            showMessage("两次输入的密码不一致", "error");
            return;
        }

        // --- 创建用户对象 ---

        User newUser = new User();
        newUser.setUsername(username);
        newUser.setStudentId(studentId);
        newUser.setDepartment(department.isEmpty() ? null : department);
        newUser.setPhone(phone);
        newUser.setEmail(email.isEmpty() ? null : email);
        newUser.setPassword(password);  // Service 层会加密
        // role 和 status 由 Service 层设置默认值

        // --- 调用注册服务 ---

        boolean success = userService.register(newUser);
        if (success)
        {
            showMessage("✅ 注册成功！即将跳转登录页...", "success");
            // 延时跳转
            new Thread(() ->
            {
                try
                {
                    Thread.sleep(1500);
                    javafx.application.Platform.runLater(() ->
                    {
                        try
                        {
                            gotoLogin();
                        }
                        catch (IOException e)
                        {
                            e.printStackTrace();
                        }
                    });
                }
                catch (InterruptedException e)
                {
                    e.printStackTrace();
                }
            }).start();
        }
        else
        {
            showMessage("❌ 注册失败，学号/工号可能已被注册", "error");
        }
    }

    /**
     * 返回登录界面
     */
    @FXML
    private void handleGoToLogin() throws IOException
    {
        gotoLogin();
    }

    private void gotoLogin() throws IOException
    {
        Parent root = FXMLLoader.load(
                getClass().getResource("/fxml/login.fxml")
        );

        Stage stage = (Stage) usernameField.getScene().getWindow();
        Scene scene = new Scene(root);
        scene.getStylesheets().add(
                getClass().getResource("/css/style.css").toExternalForm()
        );
        stage.setScene(scene);
        stage.setScene(new Scene(root));
        stage.setTitle("校园失物招领系统 - 登录");
        stage.setMaximized(false);
        stage.setWidth(960);
        stage.setHeight(540);
        stage.setResizable(true);
        stage.show();
    }

    /**
     * 显示消息（错误或成功）
     */
    private void showMessage(String text, String type)
    {
        messageLabel.setText(text);
        if ("error".equals(type))
        {
            messageLabel.getStyleClass().removeAll("success-label");
            messageLabel.getStyleClass().add("error-label");
        }
        else
        {
            messageLabel.getStyleClass().removeAll("error-label");
            messageLabel.getStyleClass().add("success-label");
        }
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);
    }
}