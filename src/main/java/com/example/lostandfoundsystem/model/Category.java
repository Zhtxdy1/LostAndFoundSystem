package com.example.lostandfoundsystem.model;

/**
 * 物品分类实体类，对应数据库中的 categories 表
 */
public class Category
{
    private Integer categoryId;     // 分类ID（主键，自增）
    private String categoryName;    // 分类名称（唯一）

    // 无参构造
    public Category()
    {
    }

    // 有参构造（不含ID，用于插入）
    public Category(String categoryName)
    {
        this.categoryName = categoryName;
    }

    // 全参构造（含ID，用于查询结果封装）
    public Category(Integer categoryId, String categoryName)
    {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
    }

    // ---- Getter & Setter ----

    public Integer getCategoryId()
    {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId)
    {
        this.categoryId = categoryId;
    }

    public String getCategoryName()
    {
        return categoryName;
    }

    public void setCategoryName(String categoryName)
    {
        this.categoryName = categoryName;
    }

    @Override
    public String toString()
    {
        return "Category{" +
                "categoryId=" + categoryId +
                ", categoryName='" + categoryName + '\'' +
                '}';
    }
}