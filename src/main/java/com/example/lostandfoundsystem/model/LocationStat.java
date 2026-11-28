package com.example.lostandfoundsystem.model;

public class LocationStat
{
    private String locationKeyword;
    private long count;

    public LocationStat()
    {
    }

    public LocationStat(String locationKeyword, long count)
    {
        this.locationKeyword = locationKeyword;
        this.count = count;
    }

    // Getters and Setters
    public String getLocationKeyword() { return locationKeyword; }
    public void setLocationKeyword(String locationKeyword) { this.locationKeyword = locationKeyword; }
    public long getCount() { return count; }
    public void setCount(long count) { this.count = count; }
}