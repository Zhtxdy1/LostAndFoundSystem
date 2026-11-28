package com.example.lostandfoundsystem.model;

public class TodayStats
{
    private long todayLostCount;
    private long todayFoundCount;
    private long todayClaimSuccessCount;

    public TodayStats()
    {
    }

    public TodayStats(long todayLostCount, long todayFoundCount, long todayClaimSuccessCount)
    {
        this.todayLostCount = todayLostCount;
        this.todayFoundCount = todayFoundCount;
        this.todayClaimSuccessCount = todayClaimSuccessCount;
    }

    // Getters and Setters
    public long getTodayLostCount() { return todayLostCount; }
    public void setTodayLostCount(long todayLostCount) { this.todayLostCount = todayLostCount; }
    public long getTodayFoundCount() { return todayFoundCount; }
    public void setTodayFoundCount(long todayFoundCount) { this.todayFoundCount = todayFoundCount; }
    public long getTodayClaimSuccessCount() { return todayClaimSuccessCount; }
    public void setTodayClaimSuccessCount(long todayClaimSuccessCount) { this.todayClaimSuccessCount = todayClaimSuccessCount; }
}