package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.LostItem;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.ExcelService;
import com.example.lostandfoundsystem.service.LostItemService;
import com.example.lostandfoundsystem.service.FoundItemService;
import com.example.lostandfoundsystem.service.LogService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.util.List;

/**
 * 数据导出控制器
 */
public class ExportController
{
    @FXML
    private Label exportMessageLabel;

    private final ExcelService excelService = new ExcelService();
    private final LostItemService lostItemService = new LostItemService();
    private final FoundItemService foundItemService = new FoundItemService();
    private final LogService logService = new LogService();

    private User currentAdmin;

    public void setCurrentUser(User user)
    {
        this.currentAdmin = user;
    }

    @FXML
    private void handleExportLost()
    {
        if (currentAdmin == null) return;

        List<LostItem> items = lostItemService.findAll();
        if (items.isEmpty())
        {
            showMessage("暂无寻物数据可导出", "error");
            return;
        }

        String path = excelService.exportLostItems(items);
        if (path != null)
        {
            logService.logExportExcel(currentAdmin, path);
            showMessage("✅ 导出成功！文件：" + path, "success");
        }
        else
        {
            showMessage("❌ 导出失败，请检查 exports 目录权限", "error");
        }
    }

    @FXML
    private void handleExportFound()
    {
        if (currentAdmin == null) return;

        List<FoundItem> items = foundItemService.findAll();
        if (items.isEmpty())
        {
            showMessage("暂无招领数据可导出", "error");
            return;
        }

        String path = excelService.exportFoundItems(items);
        if (path != null)
        {
            logService.logExportExcel(currentAdmin, path);
            showMessage("✅ 导出成功！文件：" + path, "success");
        }
        else
        {
            showMessage("❌ 导出失败，请检查 exports 目录权限", "error");
        }
    }

    private void showMessage(String text, String type)
    {
        exportMessageLabel.setText(text);
        exportMessageLabel.setVisible(true);
        exportMessageLabel.setManaged(true);

        if ("error".equals(type))
        {
            exportMessageLabel.setStyle("-fx-text-fill: #f44336; -fx-font-size: 14px;");
        }
        else if ("success".equals(type))
        {
            exportMessageLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-size: 14px; -fx-font-weight: bold;");
        }
        else
        {
            exportMessageLabel.setStyle("-fx-text-fill: #78909C; -fx-font-size: 14px;");
        }
    }
}