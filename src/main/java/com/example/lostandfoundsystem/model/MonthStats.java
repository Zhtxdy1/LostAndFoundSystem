package com.example.lostandfoundsystem.model;

public class MonthStats
{
    private long monthLostCount;
    private long monthFoundCount;
    private long monthClaimSuccessCount;

    public MonthStats()
    {
    }

    public MonthStats(long monthLostCount, long monthFoundCount, long monthClaimSuccessCount)
    {
        this.monthLostCount = monthLostCount;
        this.monthFoundCount = monthFoundCount;
        this.monthClaimSuccessCount = monthClaimSuccessCount;
    }

    // Getters and Setters
    public long getMonthLostCount() { return monthLostCount; }
    public void setMonthLostCount(long monthLostCount) { this.monthLostCount = monthLostCount; }
    public long getMonthFoundCount() { return monthFoundCount; }
    public void setMonthFoundCount(long monthFoundCount) { this.monthFoundCount = monthFoundCount; }
    public long getMonthClaimSuccessCount() { return monthClaimSuccessCount; }
    public void setMonthClaimSuccessCount(long monthClaimSuccessCount) { this.monthClaimSuccessCount = monthClaimSuccessCount; }
}