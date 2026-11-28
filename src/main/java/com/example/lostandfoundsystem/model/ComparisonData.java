package com.example.lostandfoundsystem.model;

public class ComparisonData
{
    private String month;       // 格式: 2026-01
    private long lostCount;
    private long foundCount;

    public ComparisonData()
    {
    }

    public ComparisonData(String month, long lostCount, long foundCount)
    {
        this.month = month;
        this.lostCount = lostCount;
        this.foundCount = foundCount;
    }

    // Getters and Setters
    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }
    public long getLostCount() { return lostCount; }
    public void setLostCount(long lostCount) { this.lostCount = lostCount; }
    public long getFoundCount() { return foundCount; }
    public void setFoundCount(long foundCount) { this.foundCount = foundCount; }
}