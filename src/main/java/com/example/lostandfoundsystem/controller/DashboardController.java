package com.example.lostandfoundsystem.controller;

import com.example.lostandfoundsystem.model.*;
import com.example.lostandfoundsystem.service.StatisticsService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.*;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * 仪表盘控制器
 */
public class DashboardController implements Initializable
{
    // ===== 统计卡片 =====
    @FXML
    private Label todayLostLabel, todayFoundLabel, todayClaimLabel, successRateLabel;
    @FXML
    private Label monthLostLabel, monthFoundLabel, monthClaimLabel;

    // ===== 饼图 =====
    @FXML
    private PieChart lostCategoryChart, foundCategoryChart;

    // ===== 折线图 & 柱状图 =====
    @FXML
    private LineChart<String, Number> trendChart;
    @FXML
    private BarChart<String, Number> comparisonChart;

    // ===== 列表 =====
    @FXML
    private ListView<RankingItem> topItemsListView;
    @FXML
    private ListView<LocationStat> topLocationsListView;

    // ===== 服务 =====
    private final StatisticsService statisticsService = new StatisticsService();

    // ===== 当前用户 =====
    private User currentUser;

    @Override
    public void initialize(URL location, ResourceBundle resources)
    {
        // 初始化列表视图的显示方式
        initListViews();
    }

    /**
     * 设置当前用户
     */
    public void setCurrentUser(User user)
    {
        this.currentUser = user;
        if (user != null)
        {
            loadStatistics();
        }
    }

    /**
     * 加载所有统计数据
     */
    private void loadStatistics()
    {
        // 1. 今日数据
        TodayStats today = statisticsService.getTodayStats();
        todayLostLabel.setText(String.valueOf(today.getTodayLostCount()));
        todayFoundLabel.setText(String.valueOf(today.getTodayFoundCount()));
        todayClaimLabel.setText(String.valueOf(today.getTodayClaimSuccessCount()));

        // 2. 本月数据
        MonthStats month = statisticsService.getMonthStats();
        monthLostLabel.setText(String.valueOf(month.getMonthLostCount()));
        monthFoundLabel.setText(String.valueOf(month.getMonthFoundCount()));
        monthClaimLabel.setText(String.valueOf(month.getMonthClaimSuccessCount()));

        // 3. 认领成功率
        double rate = statisticsService.getSuccessRate();
        successRateLabel.setText(String.format("%.1f%%", rate));

        // 4. 各类别占比（饼图）
        loadCategoryPieChart(lostCategoryChart, statisticsService.getLostCategoryStats(), "失物分类");
        loadCategoryPieChart(foundCategoryChart, statisticsService.getFoundCategoryStats(), "招领分类");

        // 5. 丢物趋势（折线图）
        loadTrendChart();

        // 6. 失物 vs 招领 对比（柱状图）
        loadComparisonChart();

        // 7. 高频丢失物品 Top 10
        List<RankingItem> topItems = statisticsService.getTopLostItems(10);
        topItemsListView.getItems().setAll(topItems);

        // 8. 热门地点 Top 5
        List<LocationStat> topLocations = statisticsService.getTopLocations(5);
        topLocationsListView.getItems().setAll(topLocations);
    }

    /**
     * 初始化列表视图
     */
    private void initListViews()
    {
        // 高频物品列表
        topItemsListView.setCellFactory(param -> new ListCell<RankingItem>()
        {
            @Override
            protected void updateItem(RankingItem item, boolean empty)
            {
                super.updateItem(item, empty);
                if (empty || item == null)
                {
                    setText(null);
                    return;
                }
                setText(item.getName() + "（" + item.getCount() + "次）");
            }
        });

        // 热门地点列表
        topLocationsListView.setCellFactory(param -> new ListCell<LocationStat>()
        {
            @Override
            protected void updateItem(LocationStat item, boolean empty)
            {
                super.updateItem(item, empty);
                if (empty || item == null)
                {
                    setText(null);
                    return;
                }
                setText(item.getLocationKeyword() + "（" + item.getCount() + "次）");
            }
        });
    }

    /**
     * 加载饼图
     */
    private void loadCategoryPieChart(PieChart chart, List<CategoryStat> stats, String title)
    {
        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        for (CategoryStat stat : stats)
        {
            // 如果占比小于 1%，合并到"其他"（可选），这里直接显示
            pieData.add(new PieChart.Data(stat.getCategoryName() + " (" + String.format("%.1f%%", stat.getPercentage()) + ")", stat.getCount()));
        }
        chart.setData(pieData);
        chart.setTitle(title);
    }

    /**
     * 加载折线图（近12月丢物趋势）
     */
    private void loadTrendChart()
    {
        List<MonthTrend> trends = statisticsService.getLostTrend(12);
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("寻物数量");

        for (MonthTrend trend : trends)
        {
            series.getData().add(new XYChart.Data<>(trend.getMonth(), trend.getCount()));
        }

        trendChart.getData().clear();
        trendChart.getData().add(series);
        trendChart.setTitle("近12月丢物趋势");
        trendChart.setLegendVisible(true);
        trendChart.setAnimated(false);
    }

    /**
     * 加载柱状图（失物 vs 招领 对比）
     */
    private void loadComparisonChart()
    {
        List<ComparisonData> comparisons = statisticsService.getComparisonData(12);

        XYChart.Series<String, Number> lostSeries = new XYChart.Series<>();
        lostSeries.setName("寻物");

        XYChart.Series<String, Number> foundSeries = new XYChart.Series<>();
        foundSeries.setName("招领");

        for (ComparisonData data : comparisons)
        {
            lostSeries.getData().add(new XYChart.Data<>(data.getMonth(), data.getLostCount()));
            foundSeries.getData().add(new XYChart.Data<>(data.getMonth(), data.getFoundCount()));
        }

        comparisonChart.getData().clear();
        comparisonChart.getData().addAll(lostSeries, foundSeries);
        comparisonChart.setTitle("失物 vs 招领 月度对比");
        comparisonChart.setLegendVisible(true);
        comparisonChart.setAnimated(false);
    }
}