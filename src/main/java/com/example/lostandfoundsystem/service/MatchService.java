package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.dao.FoundItemDao;
import com.example.lostandfoundsystem.dao.LostItemDao;
import com.example.lostandfoundsystem.model.FoundItem;
import com.example.lostandfoundsystem.model.LostItem;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 智能匹配服务
 * 四维度加权匹配：类别(30%) + 地点(30%) + 时间(15%) + 关键词特征(25%)
 * 匹配阈值：综合得分 >= 60 分
 */
public class MatchService
{
    // ========== 匹配阈值与权重常量 ==========
    private static final double MATCH_THRESHOLD = 60.0;        // 及格线 60 分
    private static final double WEIGHT_CATEGORY = 0.30;        // 类别权重 30%
    private static final double WEIGHT_LOCATION = 0.30;        // 地点权重 30%
    private static final double WEIGHT_TIME = 0.15;            // 时间权重 15%
    private static final double WEIGHT_KEYWORD = 0.25;         // 关键词权重 25%

    // 时间分段得分
    private static final int TIME_DAYS_LEVEL1 = 1;             // 1天内 100分
    private static final int TIME_DAYS_LEVEL2 = 5;             // 2-5天 70分
    private static final int TIME_DAYS_LEVEL3 = 14;            // 6-14天 40分

    // ========== 依赖的 DAO ==========
    private final LostItemDao lostItemDao = new LostItemDao();
    private final FoundItemDao foundItemDao = new FoundItemDao();

    // ========== 内部类：匹配结果 ==========
    public static class MatchResult
    {
        private Integer targetId;          // 匹配到的目标ID（lost_id 或 found_id）
        private String targetType;         // "lost" 或 "found"
        private String itemName;           // 物品名称
        private String categoryName;       // 分类名称
        private String location;           // 地点
        private LocalDateTime time;        // 时间
        private String imagePath;          // 图片路径
        private Integer userId;            // 发布者ID
        private String username;           // 发布者姓名

        private double categoryScore;      // 各维度得分
        private double locationScore;
        private double timeScore;
        private double keywordScore;
        private double totalScore;         // 综合得分

        // 构造方法、Getter/Setter
        public MatchResult()
        {
        }

        public MatchResult(Integer targetId, String targetType, String itemName,
                           String categoryName, String location, LocalDateTime time,
                           String imagePath, Integer userId, String username,
                           double categoryScore, double locationScore,
                           double timeScore, double keywordScore, double totalScore)
        {
            this.targetId = targetId;
            this.targetType = targetType;
            this.itemName = itemName;
            this.categoryName = categoryName;
            this.location = location;
            this.time = time;
            this.imagePath = imagePath;
            this.userId = userId;
            this.username = username;
            this.categoryScore = categoryScore;
            this.locationScore = locationScore;
            this.timeScore = timeScore;
            this.keywordScore = keywordScore;
            this.totalScore = totalScore;
        }

        public Integer getTargetId()
        {
            return targetId;
        }

        public void setTargetId(Integer targetId)
        {
            this.targetId = targetId;
        }

        public String getTargetType()
        {
            return targetType;
        }

        public void setTargetType(String targetType)
        {
            this.targetType = targetType;
        }

        public String getItemName()
        {
            return itemName;
        }

        public void setItemName(String itemName)
        {
            this.itemName = itemName;
        }

        public String getCategoryName()
        {
            return categoryName;
        }

        public void setCategoryName(String categoryName)
        {
            this.categoryName = categoryName;
        }

        public String getLocation()
        {
            return location;
        }

        public void setLocation(String location)
        {
            this.location = location;
        }

        public LocalDateTime getTime()
        {
            return time;
        }

        public void setTime(LocalDateTime time)
        {
            this.time = time;
        }

        public String getImagePath()
        {
            return imagePath;
        }

        public void setImagePath(String imagePath)
        {
            this.imagePath = imagePath;
        }

        public Integer getUserId()
        {
            return userId;
        }

        public void setUserId(Integer userId)
        {
            this.userId = userId;
        }

        public String getUsername()
        {
            return username;
        }

        public void setUsername(String username)
        {
            this.username = username;
        }

        public double getCategoryScore()
        {
            return categoryScore;
        }

        public void setCategoryScore(double categoryScore)
        {
            this.categoryScore = categoryScore;
        }

        public double getLocationScore()
        {
            return locationScore;
        }

        public void setLocationScore(double locationScore)
        {
            this.locationScore = locationScore;
        }

        public double getTimeScore()
        {
            return timeScore;
        }

        public void setTimeScore(double timeScore)
        {
            this.timeScore = timeScore;
        }

        public double getKeywordScore()
        {
            return keywordScore;
        }

        public void setKeywordScore(double keywordScore)
        {
            this.keywordScore = keywordScore;
        }

        public double getTotalScore()
        {
            return totalScore;
        }

        public void setTotalScore(double totalScore)
        {
            this.totalScore = totalScore;
        }

        /**
         * 格式化得分显示（保留一位小数）
         */
        public String getScoreDisplay()
        {
            return String.format("%.1f", totalScore);
        }

        /**
         * 获取匹配度百分比（用于界面显示）
         */
        public String getMatchPercent()
        {
            return String.format("%.0f%%", totalScore);
        }

        @Override
        public String toString()
        {
            return "MatchResult{" +
                    "targetId=" + targetId +
                    ", targetType='" + targetType + '\'' +
                    ", itemName='" + itemName + '\'' +
                    ", categoryName='" + categoryName + '\'' +
                    ", location='" + location + '\'' +
                    ", totalScore=" + totalScore +
                    '}';
        }
    }

    // ========== 核心匹配方法 ==========

    /**
     * 根据一条寻物启事，匹配所有符合条件的招领启事
     * @param lostItem 寻物启事对象
     * @return 匹配结果列表（按综合得分降序，仅包含 >= 阈值的）
     */
    public List<MatchResult> matchLostWithFound(LostItem lostItem)
    {
        if (lostItem == null)
        {
            return new ArrayList<>();
        }

        // 查询所有已通过或已认领的招领（排除已过期的）
        List<FoundItem> foundItems = foundItemDao.findByFilters(
                null, null, null, null, null,
                FoundItem.STATUS_APPROVED
        );
        // 也包含 claimed 状态
        List<FoundItem> claimedItems = foundItemDao.findByFilters(
                null, null, null, null, null,
                FoundItem.STATUS_CLAIMED
        );
        foundItems.addAll(claimedItems);

        if (foundItems.isEmpty())
        {
            return new ArrayList<>();
        }

        List<MatchResult> results = new ArrayList<>();
        for (FoundItem found : foundItems)
        {
            // 类别不同直接跳过
            if (!lostItem.getCategoryId().equals(found.getCategoryId()))
            {
                continue;
            }

            MatchResult result = calculateMatch(lostItem, found);
            if (result != null && result.getTotalScore() >= MATCH_THRESHOLD)
            {
                results.add(result);
            }
        }

        // 按综合得分降序排列
        results.sort((a, b) -> Double.compare(b.getTotalScore(), a.getTotalScore()));
        return results;
    }

    /**
     * 根据一条招领启事，匹配所有符合条件的寻物启事
     * @param foundItem 招领启事对象
     * @return 匹配结果列表（按综合得分降序，仅包含 >= 阈值的）
     */
    public List<MatchResult> matchFoundWithLost(FoundItem foundItem)
    {
        if (foundItem == null)
        {
            return new ArrayList<>();
        }

        // 查询所有已通过的寻物
        List<LostItem> lostItems = lostItemDao.findByFilters(
                null, null, null, null, null,
                LostItem.STATUS_APPROVED
        );

        if (lostItems.isEmpty())
        {
            return new ArrayList<>();
        }

        List<MatchResult> results = new ArrayList<>();
        for (LostItem lost : lostItems)
        {
            // 类别不同直接跳过
            if (!foundItem.getCategoryId().equals(lost.getCategoryId()))
            {
                continue;
            }

            MatchResult result = calculateMatch(lost, foundItem);
            if (result != null && result.getTotalScore() >= MATCH_THRESHOLD)
            {
                results.add(result);
            }
        }

        // 按综合得分降序排列
        results.sort((a, b) -> Double.compare(b.getTotalScore(), a.getTotalScore()));
        return results;
    }

    /**
     * 获取某条寻物的 Top N 匹配招领（用于详情页右侧显示）
     * @param lostId 寻物ID
     * @param limit 返回条数（默认5）
     * @return 匹配结果列表
     */
    public List<MatchResult> getTopMatchesForLost(Integer lostId, int limit)
    {
        LostItem lost = lostItemDao.findById(lostId);
        if (lost == null)
        {
            return new ArrayList<>();
        }

        List<MatchResult> results = matchLostWithFound(lost);
        return results.stream().limit(limit).collect(Collectors.toList());
    }

    /**
     * 获取某条寻物的 Top 5 匹配招领（重载，默认5条）
     */
    public List<MatchResult> getTopMatchesForLost(Integer lostId)
    {
        return getTopMatchesForLost(lostId, 5);
    }

    // ========== 核心计算逻辑 ==========

    /**
     * 计算寻物与招领之间的匹配得分
     * @param lost 寻物
     * @param found 招领
     * @return MatchResult，如果类别不同则返回 null
     */
    private MatchResult calculateMatch(LostItem lost, FoundItem found)
    {
        // 1. 类别得分（权重 30%）
        double categoryScore = (lost.getCategoryId().equals(found.getCategoryId())) ? 100.0 : 0.0;
        if (categoryScore == 0)
        {
            return null; // 类别不同，直接淘汰
        }

        // 2. 地点得分（权重 30%）
        double locationScore = calculateLocationScore(lost.getLostLocation(), found.getFoundLocation());

        // 3. 时间得分（权重 15%）
        double timeScore = calculateTimeScore(lost.getLostTime(), found.getFoundTime());

        // 4. 关键词特征得分（权重 25%）
        double keywordScore = calculateKeywordScore(lost.getItemName(), found.getItemName());

        // 5. 计算综合得分
        double totalScore = WEIGHT_CATEGORY * categoryScore +
                WEIGHT_LOCATION * locationScore +
                WEIGHT_TIME * timeScore +
                WEIGHT_KEYWORD * keywordScore;

        // 构造 MatchResult
        MatchResult result = new MatchResult();
        result.setTargetId(found.getFoundId());
        result.setTargetType("found");
        result.setItemName(found.getItemName());
        result.setCategoryName(found.getCategoryName() != null ? found.getCategoryName() : "未知分类");
        result.setLocation(found.getFoundLocation());
        result.setTime(found.getFoundTime());
        result.setImagePath(found.getImagePath());
        result.setUserId(found.getUserId());
        result.setUsername(found.getUsername() != null ? found.getUsername() : "匿名用户");
        result.setCategoryScore(categoryScore);
        result.setLocationScore(locationScore);
        result.setTimeScore(timeScore);
        result.setKeywordScore(keywordScore);
        result.setTotalScore(totalScore);

        return result;
    }

    /**
     * 计算地点得分（字符串包含）
     * @param location1 地点1
     * @param location2 地点2
     * @return 0-100 分
     */
    private double calculateLocationScore(String location1, String location2)
    {
        if (location1 == null || location1.trim().isEmpty() ||
                location2 == null || location2.trim().isEmpty())
        {
            return 0.0;
        }

        String loc1 = location1.trim();
        String loc2 = location2.trim();

        // 完全包含：100分
        if (loc1.contains(loc2) || loc2.contains(loc1))
        {
            return 100.0;
        }

        // 部分包含：检查是否有共同的关键词（按空格/中文逗号分割）
        Set<String> keywords1 = extractKeywords(loc1);
        Set<String> keywords2 = extractKeywords(loc2);
        if (keywords1.isEmpty() || keywords2.isEmpty())
        {
            return 0.0;
        }

        Set<String> intersection = new HashSet<>(keywords1);
        intersection.retainAll(keywords2);
        Set<String> union = new HashSet<>(keywords1);
        union.addAll(keywords2);

        double ratio = (double) intersection.size() / union.size();
        if (ratio >= 0.5)
        {
            return 50.0; // 部分匹配且有一定重合度
        }
        else if (ratio > 0)
        {
            return 30.0; // 有少量重合
        }
        return 0.0;
    }

    /**
     * 计算时间得分
     * @param lostTime 丢失时间
     * @param foundTime 捡拾时间
     * @return 0-100 分
     */
    private double calculateTimeScore(LocalDateTime lostTime, LocalDateTime foundTime)
    {
        if (lostTime == null || foundTime == null)
        {
            return 0.0;
        }

        long daysDiff = Math.abs(ChronoUnit.DAYS.between(lostTime, foundTime));

        if (daysDiff <= TIME_DAYS_LEVEL1)
        {
            return 100.0;
        }
        else if (daysDiff <= TIME_DAYS_LEVEL2)
        {
            return 50.0;
        }
        else if (daysDiff <= TIME_DAYS_LEVEL3)
        {
            return 20.0;
        }
        else
        {
            return 0.0;
        }
    }

    /**
     * 计算关键词特征得分（基于关键词重合度）
     * @param itemName1 物品名称1
     * @param itemName2 物品名称2
     * @return 0-100 分
     */
    private double calculateKeywordScore(String itemName1, String itemName2)
    {
        if (itemName1 == null || itemName1.trim().isEmpty() ||
                itemName2 == null || itemName2.trim().isEmpty())
        {
            return 0.0;
        }

        Set<String> keywords1 = extractKeywords(itemName1);
        Set<String> keywords2 = extractKeywords(itemName2);

        if (keywords1.isEmpty() && keywords2.isEmpty())
        {
            return 50.0; // 都没有关键词，给中性分
        }
        if (keywords1.isEmpty() || keywords2.isEmpty())
        {
            return 0.0;
        }

        Set<String> intersection = new HashSet<>(keywords1);
        intersection.retainAll(keywords2);
        Set<String> union = new HashSet<>(keywords1);
        union.addAll(keywords2);

        double ratio = (double) intersection.size() / union.size();
        return Math.round(ratio * 100.0);
    }

    /**
     * 提取关键词：按空格、中文逗号、英文逗号、顿号分割
     * 过滤掉单字符，忽略大小写
     */
    private Set<String> extractKeywords(String text)
    {
        if (text == null || text.trim().isEmpty())
        {
            return new HashSet<>();
        }

        String[] parts = text.split("[\\s,，、]+");
        return Arrays.stream(parts)
                .filter(s -> s.length() >= 2)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        MatchService service = new MatchService();

        // 获取测试数据
        LostItemDao lostDao = new LostItemDao();
        FoundItemDao foundDao = new FoundItemDao();

        // 找一条已通过的寻物
        List<LostItem> lostList = lostDao.findByFilters(
                null, null, null, null, null,
                LostItem.STATUS_APPROVED
        );

        if (lostList.isEmpty())
        {
            System.out.println("❌ 没有找到已通过的寻物启事，请先创建测试数据");
            return;
        }

        LostItem testLost = lostList.get(0);
        System.out.println("=== 测试寻物 ===");
        System.out.println("ID: " + testLost.getLostId());
        System.out.println("物品: " + testLost.getItemName());
        System.out.println("分类: " + testLost.getCategoryId());
        System.out.println("丢失地点: " + testLost.getLostLocation());
        System.out.println("丢失时间: " + testLost.getLostTime());
        System.out.println();

        // 执行匹配
        System.out.println("=== 匹配结果（寻物 → 招领）===");
        List<MatchResult> results = service.matchLostWithFound(testLost);

        if (results.isEmpty())
        {
            System.out.println("暂无符合条件的匹配招领（得分 < 60 分）");
        }
        else
        {
            System.out.println("共找到 " + results.size() + " 条匹配招领：");
            for (int i = 0; i < results.size(); i++)
            {
                MatchResult r = results.get(i);
                System.out.println("  " + (i + 1) + ". " + r.getItemName() +
                        " | 地点: " + r.getLocation() +
                        " | 发布者: " + r.getUsername() +
                        " | 匹配度: " + r.getMatchPercent());
                System.out.println("     类别:" + String.format("%.0f", r.getCategoryScore()) +
                        " 地点:" + String.format("%.0f", r.getLocationScore()) +
                        " 时间:" + String.format("%.0f", r.getTimeScore()) +
                        " 特征:" + String.format("%.0f", r.getKeywordScore()) +
                        " 综合:" + String.format("%.1f", r.getTotalScore()));
            }
        }

        // 测试反向匹配：招领 → 寻物
        System.out.println();
        System.out.println("=== 测试反向匹配（招领 → 寻物）===");

        // 找一条已通过的招领
        List<FoundItem> foundList = foundDao.findByFilters(
                null, null, null, null, null,
                FoundItem.STATUS_APPROVED
        );

        if (!foundList.isEmpty())
        {
            FoundItem testFound = foundList.get(0);
            System.out.println("测试招领: " + testFound.getItemName());

            List<MatchResult> reverseResults = service.matchFoundWithLost(testFound);
            if (reverseResults.isEmpty())
            {
                System.out.println("暂无符合条件的匹配寻物");
            }
            else
            {
                System.out.println("共找到 " + reverseResults.size() + " 条匹配寻物");
                for (MatchResult r : reverseResults)
                {
                    System.out.println("  - " + r.getItemName() +
                            " | 匹配度: " + r.getMatchPercent());
                }
            }
        }

        // 测试 Top 5
        System.out.println();
        System.out.println("=== 测试 Top 5 匹配 ===");
        List<MatchResult> top5 = service.getTopMatchesForLost(testLost.getLostId());
        System.out.println("Top 5 匹配数: " + top5.size());

        System.out.println("\n测试完成！");
    }
}