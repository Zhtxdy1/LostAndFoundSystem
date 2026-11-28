package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.service.MatchService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.stage.Stage;

import java.time.format.DateTimeFormatter;

/**
 * 匹配详情弹窗控制器
 */
public class MatchDetailPopupController
{
    @FXML
    private Label matchScoreLabel;

    @FXML
    private Label itemNameLabel;

    @FXML
    private Label categoryLabel;

    @FXML
    private Label locationLabel;

    @FXML
    private Label timeLabel;

    @FXML
    private Label publisherLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Label descriptionLabel;

    @FXML
    private Label categoryScoreLabel;

    @FXML
    private Label locationScoreLabel;

    @FXML
    private Label timeScoreLabel;

    @FXML
    private Label keywordScoreLabel;

    @FXML
    private Label contactLabel;

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * 设置匹配结果数据
     */
    public void setMatchResult(MatchService.MatchResult result)
    {
        if (result == null) return;

        matchScoreLabel.setText("匹配度: " + result.getMatchPercent());

        itemNameLabel.setText(result.getItemName());
        categoryLabel.setText(result.getCategoryName());
        locationLabel.setText(result.getLocation());

        if (result.getTime() != null)
        {
            timeLabel.setText(result.getTime().format(DATE_FORMATTER));
        }
        else
        {
            timeLabel.setText("未知");
        }

        publisherLabel.setText(result.getUsername() != null ? result.getUsername() : "匿名");
        statusLabel.setText(getStatusText(result));
        descriptionLabel.setText(""); // 详情中暂无描述，后续可扩展

        categoryScoreLabel.setText(String.format("%.0f分", result.getCategoryScore()));
        locationScoreLabel.setText(String.format("%.0f分", result.getLocationScore()));
        timeScoreLabel.setText(String.format("%.0f分", result.getTimeScore()));
        keywordScoreLabel.setText(String.format("%.0f分", result.getKeywordScore()));

        // 如果匹配的是招领且审核通过，显示联系方式（仅对申请人可见）
        if ("found".equals(result.getTargetType()))
        {
            // 联系方式已在 MatchResult 中，但不对外展示，这里不显示
            // 实际项目中，这里需要根据当前用户是否有权限决定
        }
    }

    private String getStatusText(MatchService.MatchResult result)
    {
        if ("found".equals(result.getTargetType()))
        {
            return "待认领";
        }
        else
        {
            return "待认领";
        }
    }

    @FXML
    private void handleClose()
    {
        Stage stage = (Stage) matchScoreLabel.getScene().getWindow();
        stage.close();
    }
}