package com.example.lostandfoundsystem.model;

public class MonthTrend
{
    private String month;    // 格式: 2026-01
    private long count;

    public MonthTrend()
    {
    }

    public MonthTrend(String month, long count)
    {
        this.month = month;
        this.count = count;
    }

    // Getters and Setters
    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }
    public long getCount() { return count; }
    public void setCount(long count) { this.count = count; }
}