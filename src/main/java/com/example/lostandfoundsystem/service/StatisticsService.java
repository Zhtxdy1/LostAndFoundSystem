package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.dao.*;
import com.example.lostandfoundsystem.model.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据统计服务
 * 提供系统运营数据的统计和分析功能
 */
public class StatisticsService
{
    private final ClaimApplicationDao claimDao = new ClaimApplicationDao();
    private final LostItemDao lostItemDao = new LostItemDao();
    private final FoundItemDao foundItemDao = new FoundItemDao();

    // ========== 热门地点关键词列表 ==========
    private static final String[] LOCATION_KEYWORDS = {
            "图书馆", "食堂", "教学楼", "宿舍",
            "体育馆", "实验楼", "办公楼", "操场", "超市"
    };

    // ========== 1. 认领成功率 ==========

    /**
     * 获取认领成功率
     * @return 百分比值，如 72.5 表示 72.5%
     */
    public double getSuccessRate()
    {
        int total = claimDao.count();
        if (total == 0)
        {
            return 0.0;
        }
        int approved = claimDao.countByStatus(ClaimApplication.STATUS_APPROVED);
        return (double) approved / total * 100;
    }

    // ========== 2. 各类别失物占比 ==========

    public List<CategoryStat> getLostCategoryStats()
    {
        List<Object[]> raw = lostItemDao.countGroupByCategory();
        long total = lostItemDao.count();
        return buildCategoryStats(raw, total);
    }

    // ========== 3. 各类别招领占比 ==========

    public List<CategoryStat> getFoundCategoryStats()
    {
        List<Object[]> raw = foundItemDao.countGroupByCategory();
        long total = foundItemDao.count();
        return buildCategoryStats(raw, total);
    }

    // ========== 4. 高频丢失物品 Top 10 ==========

    public List<RankingItem> getTopLostItems(int limit)
    {
        List<Object[]> raw = lostItemDao.countGroupByItemName(limit);
        List<RankingItem> result = new ArrayList<>();
        for (Object[] row : raw)
        {
            result.add(new RankingItem(
                    (String) row[0],
                    (long) row[1]
            ));
        }
        return result;
    }

    // ========== 5. 热门地点 Top 5 ==========

    public List<LocationStat> getTopLocations(int limit)
    {
        // 收集所有地点的原始字符串
        List<String> allLocations = new ArrayList<>();
        allLocations.addAll(getAllLostLocations());
        allLocations.addAll(getAllFoundLocations());

        // 提取关键词并统计
        Map<String, Long> keywordCount = new HashMap<>();
        for (String location : allLocations)
        {
            if (location == null || location.trim().isEmpty())
            {
                continue;
            }
            String keyword = extractLocationKeyword(location);
            if (keyword != null)
            {
                keywordCount.put(keyword, keywordCount.getOrDefault(keyword, 0L) + 1);
            }
        }

        // 排序取前 N
        List<Map.Entry<String, Long>> sorted = new ArrayList<>(keywordCount.entrySet());
        sorted.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));

        List<LocationStat> result = new ArrayList<>();
        int count = 0;
        for (Map.Entry<String, Long> entry : sorted)
        {
            if (count >= limit)
                break;
            result.add(new LocationStat(entry.getKey(), entry.getValue()));
            count++;
        }
        return result;
    }

    // ========== 6. 今日数据 ==========

    public TodayStats getTodayStats()
    {
        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        long lostCount = lostItemDao.countByDateRange(todayStart, todayEnd);
        long foundCount = foundItemDao.countByDateRange(todayStart, todayEnd);
        long claimSuccessCount = claimDao.countByDateRangeAndStatus(
                todayStart, todayEnd, ClaimApplication.STATUS_APPROVED
        );

        return new TodayStats(lostCount, foundCount, claimSuccessCount);
    }

    // ========== 7. 本月数据 ==========

    public MonthStats getMonthStats()
    {
        LocalDateTime monthStart = LocalDateTime.of(
                LocalDate.now().getYear(),
                LocalDate.now().getMonth(),
                1,
                0, 0, 0
        );
        LocalDateTime monthEnd = monthStart.plusMonths(1).minusSeconds(1);

        long lostCount = lostItemDao.countByDateRange(monthStart, monthEnd);
        long foundCount = foundItemDao.countByDateRange(monthStart, monthEnd);
        long claimSuccessCount = claimDao.countByDateRangeAndStatus(
                monthStart, monthEnd, ClaimApplication.STATUS_APPROVED
        );

        return new MonthStats(lostCount, foundCount, claimSuccessCount);
    }

    // ========== 8. 丢物趋势（最近12个月） ==========

    public List<MonthTrend> getLostTrend(int months)
    {
        List<Object[]> raw = lostItemDao.countGroupByMonth(months);
        List<MonthTrend> result = new ArrayList<>();
        for (Object[] row : raw)
        {
            result.add(new MonthTrend(
                    (String) row[0],
                    (long) row[1]
            ));
        }
        return result;
    }

    // ========== 9. 失物 vs 招领 对比（最近12个月） ==========

    public List<ComparisonData> getComparisonData(int months)
    {
        // 获取失物按月数据
        List<Object[]> lostRaw = lostItemDao.countGroupByMonth(months);
        Map<String, Long> lostMap = new HashMap<>();
        for (Object[] row : lostRaw)
        {
            lostMap.put((String) row[0], (long) row[1]);
        }

        // 获取招领按月数据
        List<Object[]> foundRaw = foundItemDao.countGroupByMonth(months);
        Map<String, Long> foundMap = new HashMap<>();
        for (Object[] row : foundRaw)
        {
            foundMap.put((String) row[0], (long) row[1]);
        }

        // 合并所有月份
        Set<String> allMonths = new HashSet<>();
        allMonths.addAll(lostMap.keySet());
        allMonths.addAll(foundMap.keySet());

        List<String> sortedMonths = new ArrayList<>(allMonths);
        sortedMonths.sort(Comparator.naturalOrder());

        List<ComparisonData> result = new ArrayList<>();
        for (String month : sortedMonths)
        {
            result.add(new ComparisonData(
                    month,
                    lostMap.getOrDefault(month, 0L),
                    foundMap.getOrDefault(month, 0L)
            ));
        }
        return result;
    }

    // ========== 私有辅助方法 ==========

    private List<CategoryStat> buildCategoryStats(List<Object[]> raw, long total)
    {
        List<CategoryStat> result = new ArrayList<>();
        for (Object[] row : raw)
        {
            String name = (String) row[0];
            long count = (long) row[1];
            double percentage = total > 0 ? (double) count / total * 100 : 0.0;
            result.add(new CategoryStat(name, count, percentage));
        }
        return result;
    }

    private List<String> getAllLostLocations()
    {
        // 由于 LostItemDao 没有单独查询所有地点的方法，使用 findAll 提取
        // 注意：这个方法会查询所有失物，数据量大时可能有性能问题，但课程设计可接受
        return lostItemDao.findAll().stream()
                .map(item -> item.getLostLocation())
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private List<String> getAllFoundLocations()
    {
        return foundItemDao.findAll().stream()
                .map(item -> item.getFoundLocation())
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private String extractLocationKeyword(String location)
    {
        for (String keyword : LOCATION_KEYWORDS)
        {
            if (location.contains(keyword))
            {
                return keyword;
            }
        }
        return null; // 不匹配任何关键词
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        StatisticsService service = new StatisticsService();

        System.out.println("=== 数据统计测试 ===");

        // 1. 认领成功率
        System.out.println("\n1. 认领成功率: " + String.format("%.2f%%", service.getSuccessRate()));

        // 2. 各类别失物占比
        System.out.println("\n2. 各类别失物占比:");
        for (CategoryStat stat : service.getLostCategoryStats())
        {
            System.out.println("   " + stat.getCategoryName() + ": " +
                    stat.getCount() + " 件 (" +
                    String.format("%.1f%%", stat.getPercentage()) + ")");
        }

        // 3. 各类别招领占比
        System.out.println("\n3. 各类别招领占比:");
        for (CategoryStat stat : service.getFoundCategoryStats())
        {
            System.out.println("   " + stat.getCategoryName() + ": " +
                    stat.getCount() + " 件 (" +
                    String.format("%.1f%%", stat.getPercentage()) + ")");
        }

        // 4. 高频丢失物品 Top 10
        System.out.println("\n4. 高频丢失物品 Top 10:");
        List<RankingItem> topItems = service.getTopLostItems(10);
        if (topItems.isEmpty())
        {
            System.out.println("   暂无数据");
        }
        else
        {
            int rank = 1;
            for (RankingItem item : topItems)
            {
                System.out.println("   " + rank++ + ". " + item.getName() + " (" + item.getCount() + " 次)");
            }
        }

        // 5. 热门地点 Top 5
        System.out.println("\n5. 热门地点 Top 5:");
        List<LocationStat> topLocations = service.getTopLocations(5);
        for (LocationStat stat : topLocations)
        {
            System.out.println("   " + stat.getLocationKeyword() + ": " + stat.getCount() + " 次");
        }

        // 6. 今日数据
        TodayStats today = service.getTodayStats();
        System.out.println("\n6. 今日数据:");
        System.out.println("   今日寻物: " + today.getTodayLostCount());
        System.out.println("   今日招领: " + today.getTodayFoundCount());
        System.out.println("   今日成功认领: " + today.getTodayClaimSuccessCount());

        // 7. 本月数据
        MonthStats month = service.getMonthStats();
        System.out.println("\n7. 本月数据:");
        System.out.println("   本月寻物: " + month.getMonthLostCount());
        System.out.println("   本月招领: " + month.getMonthFoundCount());
        System.out.println("   本月成功认领: " + month.getMonthClaimSuccessCount());

        // 8. 丢物趋势（最近12个月）
        System.out.println("\n8. 丢物趋势（最近12个月）:");
        List<MonthTrend> trends = service.getLostTrend(12);
        for (MonthTrend trend : trends)
        {
            System.out.println("   " + trend.getMonth() + ": " + trend.getCount() + " 件");
        }

        // 9. 失物 vs 招领 对比
        System.out.println("\n9. 失物 vs 招领 对比（最近12个月）:");
        List<ComparisonData> comparison = service.getComparisonData(12);
        for (ComparisonData data : comparison)
        {
            System.out.println("   " + data.getMonth() +
                    " | 失物: " + data.getLostCount() +
                    " | 招领: " + data.getFoundCount());
        }

        System.out.println("\n测试完成！");
    }
}