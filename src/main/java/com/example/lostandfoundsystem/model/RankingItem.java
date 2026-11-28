package com.example.lostandfoundsystem.model;

public class RankingItem
{
    private String name;
    private long count;

    public RankingItem()
    {
    }

    public RankingItem(String name, long count)
    {
        this.name = name;
        this.count = count;
    }

    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public long getCount() { return count; }
    public void setCount(long count) { this.count = count; }
}