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
 * 登录控制器
 */
public class LoginController
{
    @FXML
    private TextField studentIdField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label errorLabel;

    private final UserService userService = new UserService();

    /**
     * 处理登录
     */
    @FXML
    private void handleLogin()
    {
        String studentId = studentIdField.getText().trim();
        String password = passwordField.getText();

        // 简单校验
        if (studentId.isEmpty())
        {
            showError("请输入学号/工号");
            return;
        }
        if (password.isEmpty())
        {
            showError("请输入密码");
            return;
        }

        // 调用登录服务
        User user = userService.login(studentId, password);
        if (user != null)
        {
            // 登录成功，跳转到主界面
            try
            {
                gotoMain(user);
            }
            catch (IOException e)
            {
                e.printStackTrace();
                showError("加载主界面失败：" + e.getMessage());
            }
        }
        else
        {
            showError("学号或密码错误，请重新输入");
        }
    }

    /**
     * 跳转到主界面
     */
    private void gotoMain(User user) throws IOException
    {
        // 加载主界面 FXML
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/main.fxml")
        );
        Parent root = loader.load();

        // 传递当前用户给主控制器
        MainController mainController = loader.getController();
        mainController.setCurrentUser(user);
        mainController.initData();

        // 切换场景
        Stage stage = (Stage) studentIdField.getScene().getWindow();
        Scene scene = new Scene(root);
        // 加载 CSS
        scene.getStylesheets().add(
                getClass().getResource("/css/style.css").toExternalForm()
        );
        stage.setScene(scene);
        stage.setScene(new Scene(root));
        stage.setTitle("校园失物招领管理系统");
        stage.setMinWidth(1080);
        stage.setMinHeight(600);
        stage.setMaximized(true);
        stage.show();
    }

    /**
     * 跳转到注册界面
     */
    @FXML
    private void handleGoToRegister() throws IOException
    {
        Parent root = FXMLLoader.load(
                getClass().getResource("/fxml/register.fxml")
        );
        Stage stage = (Stage) studentIdField.getScene().getWindow();
        Scene scene = new Scene(root);
        scene.getStylesheets().add(
                getClass().getResource("/css/style.css").toExternalForm()
        );
        stage.setScene(scene);
        stage.setScene(new Scene(root));
        stage.setTitle("用户注册");
        stage.setMaximized(false);
        stage.setWidth(960);
        stage.setHeight(540);
        stage.setResizable(true);
        stage.show();
    }

    /**
     * 显示错误信息
     */
    private void showError(String message)
    {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}