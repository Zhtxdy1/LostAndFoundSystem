package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.User;
import com.example.lostandfoundsystem.service.CategoryService;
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

/**
 * 分类管理控制器
 */
public class CategoryManageController implements Initializable
{
    // ===== 新增分类 =====
    @FXML
    private TextField newCategoryField;

    @FXML
    private Label messageLabel;

    // ===== 表格 =====
    @FXML
    private TableView<Category> categoryTableView;

    @FXML
    private TableColumn<Category, Integer> idColumn;

    @FXML
    private TableColumn<Category, String> nameColumn;

    @FXML
    private TableColumn<Category, Void> actionColumn;

    // ===== 服务 =====
    private final CategoryService categoryService = new CategoryService();

    // ===== 数据 =====
    private ObservableList<Category> categoryData = FXCollections.observableArrayList();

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
        idColumn.setCellValueFactory(new PropertyValueFactory<>("categoryId"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("categoryName"));

        // 操作列
        actionColumn.setCellFactory(param -> new TableCell<Category, Void>()
        {
            private final HBox container = new HBox(8);
            private final Button editBtn = new Button("修改");
            private final Button deleteBtn = new Button("删除");

            {
                container.setAlignment(javafx.geometry.Pos.CENTER);

                editBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 14 4 14; -fx-cursor: hand; -fx-background-radius: 4;");
                deleteBtn.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-font-size: 12px; -fx-padding: 4 14 4 14; -fx-cursor: hand; -fx-background-radius: 4;");

                editBtn.setOnAction(e -> {
                    Category item = getTableView().getItems().get(getIndex());
                    handleEdit(item);
                });
                deleteBtn.setOnAction(e -> {
                    Category item = getTableView().getItems().get(getIndex());
                    handleDelete(item);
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

        categoryTableView.setItems(categoryData);
    }

    /**
     * 加载数据
     */
    private void loadData()
    {
        if (currentAdmin == null) return;

        List<Category> categories = categoryService.findAll();
        categoryData.setAll(categories);
    }

    /**
     * 新增分类
     */
    @FXML
    private void handleAddCategory()
    {
        if (currentAdmin == null)
        {
            showMessage("请先登录", "error");
            return;
        }

        String name = newCategoryField.getText().trim();
        if (name.isEmpty())
        {
            showMessage("请输入分类名称", "error");
            return;
        }

        boolean success = categoryService.addCategory(currentAdmin, name);
        if (success)
        {
            showMessage("✅ 分类添加成功", "success");
            newCategoryField.clear();
            loadData();
        }
        else
        {
            showMessage("❌ 添加失败，分类名称可能已存在", "error");
        }
    }

    /**
     * 修改分类
     */
    private void handleEdit(Category category)
    {
        if (currentAdmin == null) return;

        TextInputDialog dialog = new TextInputDialog(category.getCategoryName());
        dialog.setTitle("修改分类");
        dialog.setHeaderText("修改分类名称");
        dialog.setContentText("请输入新的分类名称：");

        Optional<String> result = dialog.showAndWait();
        result.ifPresent(newName -> {
            if (newName.trim().isEmpty())
            {
                showMessage("分类名称不能为空", "error");
                return;
            }

            boolean success = categoryService.updateCategory(currentAdmin, category.getCategoryId(), newName.trim());
            if (success)
            {
                showMessage("✅ 分类修改成功", "success");
                loadData();
            }
            else
            {
                showMessage("❌ 修改失败，分类名称可能已被其他分类使用", "error");
            }
        });
    }

    /**
     * 删除分类
     */
    private void handleDelete(Category category)
    {
        if (currentAdmin == null) return;

        // 检查是否被引用
        boolean referenced = categoryService.isCategoryReferenced(category.getCategoryId());
        if (referenced)
        {
            showMessage("❌ 该分类已被物品引用，无法删除", "error");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("删除确认");
        confirm.setHeaderText("确定要删除该分类吗？");
        confirm.setContentText("分类：" + category.getCategoryName());

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK)
        {
            boolean success = categoryService.deleteCategory(currentAdmin, category.getCategoryId());
            if (success)
            {
                showMessage("✅ 分类删除成功", "success");
                loadData();
            }
            else
            {
                showMessage("❌ 删除失败，请稍后重试", "error");
            }
        }
    }

    /**
     * 显示消息
     */
    private void showMessage(String text, String type)
    {
        messageLabel.setText(text);
        messageLabel.setVisible(true);
        messageLabel.setManaged(true);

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
}