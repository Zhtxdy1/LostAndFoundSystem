package com.example.lostandfoundsystem.dao;

import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 物品分类数据访问层
 * 负责 categories 表的所有 CRUD 操作
 */
public class CategoryDao
{
    /**
     * 插入新分类
     * @param category 分类对象（不含 categoryId）
     * @return 受影响的行数（1 表示成功，0 表示失败）
     */
    public int insert(Category category)
    {
        String sql = "INSERT INTO categories (category_name) VALUES (?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, category.getCategoryName());
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            // 如果分类名重复（违反唯一约束），会捕获异常
            System.err.println("插入分类失败，可能分类名已存在：" + e.getMessage());
            return 0;
        }
    }

    /**
     * 根据分类ID查询
     * @param categoryId 分类ID
     * @return Category 对象，不存在则返回 null
     */
    public Category findById(Integer categoryId)
    {
        String sql = "SELECT category_id, category_name FROM categories WHERE category_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, categoryId);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractCategoryFromResultSet(rs);
                }
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 根据分类名称查询
     * @param categoryName 分类名称
     * @return Category 对象，不存在则返回 null
     */
    public Category findByName(String categoryName)
    {
        String sql = "SELECT category_id, category_name FROM categories WHERE category_name = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, categoryName);
            try (ResultSet rs = pstmt.executeQuery())
            {
                if (rs.next())
                {
                    return extractCategoryFromResultSet(rs);
                }
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 查询所有分类（按分类ID升序）
     * @return 分类列表
     */
    public List<Category> findAll()
    {
        List<Category> categoryList = new ArrayList<>();
        String sql = "SELECT category_id, category_name FROM categories ORDER BY category_id ASC";
        try (Connection conn = DBUtil.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql))
        {
            while (rs.next())
            {
                categoryList.add(extractCategoryFromResultSet(rs));
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return categoryList;
    }

    /**
     * 更新分类名称
     * @param category 分类对象（必须包含 categoryId 和新的 categoryName）
     * @return 受影响的行数
     */
    public int update(Category category)
    {
        String sql = "UPDATE categories SET category_name = ? WHERE category_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setString(1, category.getCategoryName());
            pstmt.setInt(2, category.getCategoryId());
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            System.err.println("更新分类失败：" + e.getMessage());
            return 0;
        }
    }

    /**
     * 删除分类（物理删除）
     * 注意：如果该分类已被寻物或招领引用，会因外键约束导致删除失败
     * @param categoryId 分类ID
     * @return 受影响的行数
     */
    public int delete(Integer categoryId)
    {
        String sql = "DELETE FROM categories WHERE category_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql))
        {
            pstmt.setInt(1, categoryId);
            return pstmt.executeUpdate();
        }
        catch (SQLException e)
        {
            System.err.println("删除分类失败（可能该分类已被物品引用）：" + e.getMessage());
            return 0;
        }
    }

    /**
     * 初始化默认分类（仅在表为空时插入）
     * 分类列表：身份证、学生证、校园卡、银行卡、手机、笔记本电脑、包、钥匙、书籍、其他
     * @return 成功插入的数量
     */
    public int insertDefaultCategories()
    {
        // 先检查是否已有数据
        if (count() > 0)
        {
            System.out.println("categories 表已有数据，跳过初始化");
            return 0;
        }

        String[] defaultNames =
                {
                "身份证", "学生证", "校园卡", "银行卡",
                "手机", "笔记本电脑", "包", "钥匙",
                "书籍", "其他"
                };

        int successCount = 0;
        for (String name : defaultNames)
        {
            Category c = new Category(name);
            int result = insert(c);
            if (result > 0)
            {
                successCount++;
            }
        }
        return successCount;
    }

    /**
     * 统计分类总数
     * @return 分类数量
     */
    public int count()
    {
        String sql = "SELECT COUNT(*) FROM categories";
        try (Connection conn = DBUtil.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql))
        {
            if (rs.next())
            {
                return rs.getInt(1);
            }
        }
        catch (SQLException e)
        {
            e.printStackTrace();
        }
        return 0;
    }

    /**
     * 从 ResultSet 中提取 Category 对象（内部辅助方法）
     */
    private Category extractCategoryFromResultSet(ResultSet rs) throws SQLException
    {
        Integer categoryId = rs.getInt("category_id");
        String categoryName = rs.getString("category_name");
        return new Category(categoryId, categoryName);
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        CategoryDao categoryDao = new CategoryDao();

        // 1. 测试初始化默认分类
        System.out.println("=== 初始化默认分类 ===");
        int initCount = categoryDao.insertDefaultCategories();
        System.out.println("成功插入 " + initCount + " 条默认分类");

        // 2. 测试查询所有分类
        System.out.println("\n=== 查询所有分类 ===");
        List<Category> allCategories = categoryDao.findAll();
        for (Category c : allCategories)
        {
            System.out.println("  - " + c.getCategoryId() + ": " + c.getCategoryName());
        }

        // 3. 测试根据ID查询
        System.out.println("\n=== 测试根据ID查询 ===");
        if (!allCategories.isEmpty())
        {
            Category first = allCategories.get(0);
            Category found = categoryDao.findById(first.getCategoryId());
            System.out.println("查询ID=" + first.getCategoryId() + " 结果: " + found);
        }

        // 4. 测试根据名称查询
        System.out.println("\n=== 测试根据名称查询 ===");
        Category foundByName = categoryDao.findByName("手机");
        if (foundByName != null)
        {
            System.out.println("查询'手机' 结果: " + foundByName);
        }
        else
        {
            System.out.println("未找到'手机'分类");
        }

        // 5. 测试插入新分类（如果"其他"已存在，会报错但不影响整体）
        System.out.println("\n=== 测试插入新分类 ===");
        Category newCategory = new Category("耳机");
        int insertResult = categoryDao.insert(newCategory);
        System.out.println("插入'耳机' 结果: " + (insertResult > 0 ? "✅ 成功" : "❌ 失败（可能已存在）"));

        // 6. 再次查看所有分类（验证插入结果）
        System.out.println("\n=== 最终分类列表 ===");
        allCategories = categoryDao.findAll();
        for (Category c : allCategories)
        {
            System.out.println("  - " + c.getCategoryId() + ": " + c.getCategoryName());
        }

        System.out.println("\n测试完成！");
    }
}