package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.service.MatchService;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * 匹配结果列表的自定义单元格
 * 可复用于匹配弹窗和大厅详情面板
 */
public class MatchResultCell extends ListCell<MatchService.MatchResult>
{
    private final HBox root = new HBox(12);
    private final VBox contentBox = new VBox(4);
    private final Label titleLabel = new Label();
    private final Label infoLabel = new Label();
    private final Label scoreLabel = new Label();
    private final Button detailBtn = new Button("查看详情");
    private final Region spacer = new Region();

    public MatchResultCell()
    {
        root.setAlignment(Pos.CENTER_LEFT);
        root.setStyle("-fx-padding: 10 12 10 12; -fx-border-color: #e0e0e0; -fx-border-width: 0 0 1 0;");
        root.setPrefWidth(0);

        titleLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: 600; -fx-text-fill: #263238;");
        infoLabel.setStyle("-fx-font-size: 13px; -fx-text-fill: #78909C;");
        scoreLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1976D2;");
        detailBtn.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white; -fx-font-size: 12px; -fx-background-radius: 4; -fx-padding: 4 14 4 14; -fx-cursor: hand;");
        detailBtn.setOnAction(e -> {
            MatchService.MatchResult item = getItem();
            if (item != null) showDetail(item);
        });

        contentBox.getChildren().addAll(titleLabel, infoLabel);
        HBox.setHgrow(contentBox, Priority.ALWAYS);
        root.getChildren().addAll(contentBox, spacer, scoreLabel, detailBtn);
    }

    @Override
    protected void updateItem(MatchService.MatchResult item, boolean empty)
    {
        super.updateItem(item, empty);
        if (empty || item == null)
        {
            setGraphic(null);
            return;
        }

        titleLabel.setText(item.getItemName());
        infoLabel.setText(item.getCategoryName() + " | " + item.getLocation());
        scoreLabel.setText(item.getMatchPercent());
        setGraphic(root);
    }

    /**
     * 查看匹配详情
     */
    private void showDetail(MatchService.MatchResult result)
    {
        try
        {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/match_detail_popup.fxml")
            );
            VBox root = loader.load();

            MatchDetailPopupController controller = loader.getController();
            controller.setMatchResult(result);

            Stage detailStage = new Stage();
            detailStage.initModality(Modality.WINDOW_MODAL);
            detailStage.initOwner(getListView().getScene().getWindow());
            detailStage.setTitle("匹配详情");

            Scene scene = new Scene(root);
            scene.getStylesheets().add(
                    getClass().getResource("/css/style.css").toExternalForm()
            );
            detailStage.setScene(scene);
            detailStage.setWidth(500);
            detailStage.setHeight(400);
            detailStage.setResizable(false);
            detailStage.show();
        }
        catch (IOException e)
        {
            e.printStackTrace();
            showAlert("加载详情失败：" + e.getMessage());
        }
    }

    private void showAlert(String message)
    {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("错误");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}