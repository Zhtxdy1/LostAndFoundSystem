package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.service.MatchService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

public class MatchPopupController implements Initializable
{
    @FXML
    private ListView<MatchService.MatchResult> resultListView;

    @FXML
    private Label resultCountLabel;

    private List<MatchService.MatchResult> results;
    private String matchType; // "lost" 或 "found"

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        resultListView.setCellFactory(param -> new MatchResultCell());
    }

    public void setMatchResults(List<MatchService.MatchResult> results, String type)
    {
        this.results = results;
        this.matchType = type;

        ObservableList<MatchService.MatchResult> data = FXCollections.observableArrayList(results);
        resultListView.setItems(data);
        resultCountLabel.setText("共 " + results.size() + " 条匹配");
    }

    @FXML
    private void handleClose()
    {
        Stage stage = (Stage) resultListView.getScene().getWindow();
        stage.close();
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
            detailStage.initOwner(resultListView.getScene().getWindow());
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