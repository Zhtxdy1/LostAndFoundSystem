package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.BackupService;
import com.example.lostandfoundsystem.service.LogService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * 数据备份控制器
 */
public class BackupController
{
    @FXML
    private Label backupMessageLabel;

    private final BackupService backupService = new BackupService();
    private final LogService logService = new LogService();

    private User currentAdmin;

    public void setCurrentUser(User user)
    {
        this.currentAdmin = user;
    }

    @FXML
    private void handleBackup()
    {
        if (currentAdmin == null) return;

        backupMessageLabel.setVisible(false);
        backupMessageLabel.setManaged(false);

        // 显示备份中状态（简单用文本提示）
        backupMessageLabel.setText("⏳ 正在备份，请稍候...");
        backupMessageLabel.setVisible(true);
        backupMessageLabel.setManaged(true);
        backupMessageLabel.setStyle("-fx-text-fill: #1976D2; -fx-font-size: 14px;");

        // 在后台线程执行备份
        new Thread(() -> {
            String path = backupService.backup();
            javafx.application.Platform.runLater(() -> {
                if (path != null)
                {
                    logService.logBackupDb(path);
                    showMessage("✅ 备份成功！文件：" + path, "success");
                }
                else
                {
                    showMessage("❌ 备份失败，请检查 mysqldump 配置及数据库连接", "error");
                }
            });
        }).start();
    }

    private void showMessage(String text, String type)
    {
        backupMessageLabel.setText(text);
        backupMessageLabel.setVisible(true);
        backupMessageLabel.setManaged(true);

        if ("error".equals(type))
        {
            backupMessageLabel.setStyle("-fx-text-fill: #f44336; -fx-font-size: 14px;");
        }
        else if ("success".equals(type))
        {
            backupMessageLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 14px; -fx-font-weight: bold;");
        }
        else
        {
            backupMessageLabel.setStyle("-fx-text-fill: #78909C; -fx-font-size: 14px;");
        }
    }
}