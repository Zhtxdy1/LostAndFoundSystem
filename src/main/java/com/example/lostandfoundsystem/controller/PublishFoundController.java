package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.CategoryService;
import com.example.lostandfoundsystem.service.FoundItemService;
import com.example.lostandfoundsystem.service.MatchService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.ResourceBundle;

/**
 * 发布招领控制器
 */
public class PublishFoundController implements Initializable
{
    // ===== 表单字段 =====
    @FXML
    private TextField itemNameField;

    @FXML
    private ComboBox<Category> categoryCombo;

    @FXML
    private DatePicker foundDatePicker;

    @FXML
    private TextField foundLocationField;

    @FXML
    private TextField storageLocationField;

    @FXML
    private TextField imagePathField;

    @FXML
    private ImageView previewImage;

    @FXML
    private HBox previewContainer;

    @FXML
    private TextArea descriptionArea;

    @FXML
    private TextField contactField;

    @FXML
    private Label messageLabel;

    @FXML
    private Button submitBtn;

    // ===== 服务 =====
    private final CategoryService categoryService = new CategoryService();
    private final FoundItemService foundItemService = new FoundItemService();

    // ===== 当前用户（由 MainController 注入） =====
    private User currentUser;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        initCategoryCombo();
        foundDatePicker.setValue(LocalDate.now());
    }

    /**
     * 设置当前用户（由 MainController 调用）
     */
    public void setCurrentUser(User user)
    {
        this.currentUser = user;
        if (user != null && user.getPhone() != null)
        {
            contactField.setText(user.getPhone());
        }
    }

    /**
     * 初始化分类下拉框
     */
    private void initCategoryCombo()
    {
        List<Category> categories = categoryService.findAll();
        categoryCombo.getItems().addAll(categories);
        categoryCombo.setConverter(new javafx.util.StringConverter<Category>()
        {
            @Override
            public String toString(Category c)
            {
                return c != null ? c.getCategoryName() : "";
            }

            @Override
            public Category fromString(String s)
            {
                return null;
            }
        });
    }

    /**
     * 设置主控制器引用（用于页面跳转）
     */
    public void setMainController(MainController mainController)
    {
        this.mainController = mainController;
    }

    // ============================================================
    // 事件处理
    // ============================================================

    /**
     * 选择图片
     */
    @FXML
    private void handleChooseImage()
    {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("选择物品图片");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("图片文件", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"),
                new FileChooser.ExtensionFilter("所有文件", "*.*")
        );

        File selectedFile = fileChooser.showOpenDialog(imagePathField.getScene().getWindow());
        if (selectedFile != null)
        {
            String path = selectedFile.getAbsolutePath();
            imagePathField.setText(path);

            try
            {
                Image image = new Image("file:" + path, 100, 100, true, true);
                previewImage.setImage(image);
                previewContainer.setVisible(true);
                previewContainer.setManaged(true);
            }
            catch (Exception e)
            {
                previewContainer.setVisible(false);
                previewContainer.setManaged(false);
            }
        }
    }

    /**
     * 清除图片
     */
    @FXML
    private void handleClearImage()
    {
        imagePathField.clear();
        previewImage.setImage(null);
        previewContainer.setVisible(false);
        previewContainer.setManaged(false);
    }

    // ===== 编辑模式 =====
    private boolean isEditMode = false;
    private Integer editItemId = null;
    private MainController mainController;

    /**
     * 提交发布
     */
    @FXML
    private void handleSubmit()
    {
        if (currentUser == null)
        {
            showMessage("请先登录", "error");
            return;
        }

        // ---- 表单校验 ----
        String itemName = itemNameField.getText().trim();
        if (itemName.isEmpty())
        {
            showMessage("请输入物品名称", "error");
            return;
        }

        Category selectedCategory = categoryCombo.getSelectionModel().getSelectedItem();
        if (selectedCategory == null || selectedCategory.getCategoryId() == 0)
        {
            showMessage("请选择物品分类", "error");
            return;
        }

        LocalDate foundDate = foundDatePicker.getValue();
        if (foundDate == null)
        {
            showMessage("请选择捡拾日期", "error");
            return;
        }
        if (foundDate.isAfter(LocalDate.now()))
        {
            showMessage("捡拾日期不能超过今天", "error");
            return;
        }

        String foundLocation = foundLocationField.getText().trim();
        if (foundLocation.isEmpty())
        {
            showMessage("请输入捡拾地点", "error");
            return;
        }

        String storageLocation = storageLocationField.getText().trim();
        if (storageLocation.isEmpty())
        {
            showMessage("请输入暂存位置", "error");
            return;
        }

        String description = descriptionArea.getText().trim();
        if (description.isEmpty())
        {
            showMessage("请输入物品描述", "error");
            return;
        }

        // 图片必须上传
        String imagePath = imagePathField.getText().trim();
        if (imagePath.isEmpty())
        {
            showMessage("请上传物品图片（必须）", "error");
            return;
        }

        String contactInfo = contactField.getText().trim();
        if (contactInfo.isEmpty())
        {
            showMessage("请输入联系方式", "error");
            return;
        }

        // ---- 构建 FoundItem 对象 ----
        FoundItem foundItem = new FoundItem();
        foundItem.setItemName(itemName);
        foundItem.setCategoryId(selectedCategory.getCategoryId());
        foundItem.setFoundTime(LocalDateTime.of(foundDate, LocalTime.now()));
        foundItem.setFoundLocation(foundLocation);
        foundItem.setStorageLocation(storageLocation);
        foundItem.setDescription(description);
        foundItem.setImagePath(imagePath);
        foundItem.setContactInfo(contactInfo);

        // ---- 调用服务 ----
        if (isEditMode)
        {
            // 更新操作
            foundItem.setFoundId(editItemId);
            foundItem.setUserId(currentUser.getUserId());
            foundItem.setStatus(FoundItem.STATUS_PENDING);
            boolean success = foundItemService.updateFound(currentUser, foundItem);
            if (success)
            {
                showMessage("✅ 修改成功！已重新提交审核。", "success");
                if (mainController != null)
                {
                    mainController.loadMyFound();
                }
            }
            else
            {
                showMessage("❌ 修改失败，请稍后重试", "error");
            }
        }
        else
        {
            // 新增操作
            boolean success = foundItemService.publishFound(currentUser, foundItem);
            if (success)
            {
                showMessage("✅ 发布成功！您的招领启事已提交，等待管理员审核。", "success");
                clearForm();
                showMatchResults(foundItem);
            }
            else
            {
                showMessage("❌ 发布失败，请稍后重试", "error");
            }
        }
    }

    /**
     * 重置表单
     */
    @FXML
    private void handleReset()
    {
        clearForm();
        showMessage("已重置", "info");
    }

    /**
     * 设置编辑数据（用于修改招领）
     */
    public void setEditItem(FoundItem item)
    {
        if (item == null) return;

        isEditMode = true;
        editItemId = item.getFoundId();

        itemNameField.setText(item.getItemName());
        for (Category c : categoryCombo.getItems())
        {
            if (c.getCategoryId().equals(item.getCategoryId()))
            {
                categoryCombo.getSelectionModel().select(c);
                break;
            }
        }
        if (item.getFoundTime() != null)
        {
            foundDatePicker.setValue(item.getFoundTime().toLocalDate());
        }
        foundLocationField.setText(item.getFoundLocation());
        storageLocationField.setText(item.getStorageLocation());
        descriptionArea.setText(item.getDescription());
        if (item.getImagePath() != null && !item.getImagePath().isEmpty())
        {
            imagePathField.setText(item.getImagePath());
            try
            {
                Image image = new Image("file:" + item.getImagePath(), 100, 100, true, true);
                previewImage.setImage(image);
                previewContainer.setVisible(true);
                previewContainer.setManaged(true);
            }
            catch (Exception e)
            {
                // 忽略
            }
        }
        contactField.setText(item.getContactInfo());

        submitBtn.setText("💾 保存修改");
    }

    // ============================================================
    // 辅助方法
    // ============================================================

    /**
     * 清空表单
     */
    private void clearForm()
    {
        itemNameField.clear();
        categoryCombo.getSelectionModel().clearSelection();
        foundDatePicker.setValue(LocalDate.now());
        foundLocationField.clear();
        storageLocationField.clear();
        descriptionArea.clear();
        if (currentUser != null && currentUser.getPhone() != null)
        {
            contactField.setText(currentUser.getPhone());
        }
        else
        {
            contactField.clear();
        }
        handleClearImage();
        messageLabel.setVisible(false);
        messageLabel.setManaged(false);
    }

    /**
     * 显示消息
     */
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

    /**
     * 显示智能匹配结果弹窗
     */
    private void showMatchResults(FoundItem foundItem)
    {
        MatchService matchService = new MatchService();
        List<MatchService.MatchResult> results = matchService.matchFoundWithLost(foundItem);
        if (results.isEmpty()) return;

        // 创建弹窗
        Stage popupStage = new Stage();
        popupStage.initModality(Modality.WINDOW_MODAL);
        popupStage.initOwner(itemNameField.getScene().getWindow());
        popupStage.setTitle("🔍 智能匹配推荐");

        try
        {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/match_popup.fxml")
            );
            Parent root = loader.load();

            MatchPopupController controller = loader.getController();
            controller.setMatchResults(results, "lost");

            Scene scene = new Scene(root);
            scene.getStylesheets().add(
                    getClass().getResource("/css/style.css").toExternalForm()
            );
            popupStage.setScene(scene);
            popupStage.setWidth(700);
            popupStage.setHeight(500);
            popupStage.setResizable(false);
            popupStage.show();
        }
        catch (IOException e)
        {
            e.printStackTrace();
        }
    }
}