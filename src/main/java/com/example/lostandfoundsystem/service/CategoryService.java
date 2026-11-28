package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.dao.CategoryDao;
import com.example.lostandfoundsystem.dao.FoundItemDao;
import com.example.lostandfoundsystem.dao.LostItemDao;
import com.example.lostandfoundsystem.model.Category;
import com.example.lostandfoundsystem.model.User;

import java.util.List;

/**
 * 物品分类管理服务
 * 提供分类的增删改查、初始化默认分类、删除前引用检查等功能
 */
public class CategoryService
{
    private final CategoryDao categoryDao = new CategoryDao();
    private final LostItemDao lostItemDao = new LostItemDao();
    private final FoundItemDao foundItemDao = new FoundItemDao();
    private final LogService logService = new LogService();

    /**
     * 新增分类
     * @param admin 操作的管理员
     * @param categoryName 分类名称
     * @return 成功返回 true，失败返回 false
     */
    public boolean addCategory(User admin, String categoryName)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        // 检查分类名称是否为空
        if (categoryName == null || categoryName.trim().isEmpty())
        {
            return false;
        }

        // 检查分类是否已存在
        Category existing = categoryDao.findByName(categoryName.trim());
        if (existing != null)
        {
            return false;
        }

        Category category = new Category(categoryName.trim());
        int result = categoryDao.insert(category);

        if (result > 0)
        {
            logService.logCustom(admin, "ADD_CATEGORY",
                    "管理员 " + admin.getUsername() + " 新增了物品分类：" + categoryName);
            return true;
        }
        return false;
    }

    /**
     * 修改分类名称
     * @param admin 操作的管理员
     * @param categoryId 分类ID
     * @param newName 新分类名称
     * @return 成功返回 true，失败返回 false
     */
    public boolean updateCategory(User admin, Integer categoryId, String newName)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        if (categoryId == null)
        {
            return false;
        }

        if (newName == null || newName.trim().isEmpty())
        {
            return false;
        }

        Category existing = categoryDao.findById(categoryId);
        if (existing == null)
        {
            return false;
        }

        // 检查新名称是否已被其他分类使用
        Category nameCheck = categoryDao.findByName(newName.trim());
        if (nameCheck != null && !nameCheck.getCategoryId().equals(categoryId))
        {
            return false;
        }

        existing.setCategoryName(newName.trim());
        int result = categoryDao.update(existing);

        if (result > 0)
        {
            logService.logCustom(admin, "UPDATE_CATEGORY",
                    "管理员 " + admin.getUsername() + " 将分类 '" +
                            existing.getCategoryName() + "' 修改为 '" + newName + "'");
            return true;
        }
        return false;
    }

    /**
     * 删除分类
     * 如果分类已被寻物或招领引用，则不允许删除
     * @param admin 操作的管理员
     * @param categoryId 分类ID
     * @return 成功返回 true，失败返回 false（被引用或不存在）
     */
    public boolean deleteCategory(User admin, Integer categoryId)
    {
        if (admin == null || !"admin".equals(admin.getRole()))
        {
            return false;
        }

        if (categoryId == null)
        {
            return false;
        }

        Category category = categoryDao.findById(categoryId);
        if (category == null)
        {
            return false;
        }

        // 检查是否被寻物引用
        int lostCount = lostItemDao.countByCategoryId(categoryId);
        if (lostCount > 0)
        {
            return false;
        }

        // 检查是否被招领引用
        int foundCount = foundItemDao.countByCategoryId(categoryId);
        if (foundCount > 0)
        {
            return false;
        }

        int result = categoryDao.delete(categoryId);

        if (result > 0)
        {
            logService.logCustom(admin, "DELETE_CATEGORY",
                    "管理员 " + admin.getUsername() + " 删除了物品分类：" +
                            category.getCategoryName() + "(ID:" + categoryId + ")");
            return true;
        }
        return false;
    }

    /**
     * 初始化默认分类
     * 仅在分类表为空时才会插入
     * @param admin 操作的管理员（记录日志）
     * @return 成功插入的数量
     */
    public int initDefaultCategories(User admin)
    {
        int count = categoryDao.insertDefaultCategories();

        if (count > 0 && admin != null)
        {
            logService.logCustom(admin, "INIT_CATEGORIES",
                    "管理员 " + admin.getUsername() + " 初始化了 " + count + " 条默认分类");
        }
        return count;
    }

    /**
     * 获取所有分类列表（按ID升序）
     */
    public List<Category> findAll()
    {
        return categoryDao.findAll();
    }

    /**
     * 根据分类ID查询
     */
    public Category findById(Integer categoryId)
    {
        return categoryDao.findById(categoryId);
    }

    /**
     * 根据分类名称查询
     */
    public Category findByName(String categoryName)
    {
        return categoryDao.findByName(categoryName);
    }

    /**
     * 统计分类总数
     */
    public int count()
    {
        return categoryDao.count();
    }

    /**
     * 检查分类是否被引用（被寻物或招领使用）
     * @param categoryId 分类ID
     * @return true 表示被引用，不可删除
     */
    public boolean isCategoryReferenced(Integer categoryId)
    {
        if (categoryId == null)
        {
            return false;
        }

        int lostCount = lostItemDao.countByCategoryId(categoryId);
        if (lostCount > 0)
        {
            return true;
        }

        int foundCount = foundItemDao.countByCategoryId(categoryId);
        return foundCount > 0;
    }

    // ========== 测试方法 ==========
    public static void main(String[] args)
    {
        CategoryService service = new CategoryService();
        UserService userService = new UserService();

        // 获取管理员用户（学号 20240002）
        User admin = userService.findByStudentId("20240002");
        if (admin == null)
        {
            System.out.println("❌ 未找到管理员用户（学号: 20240002），请先创建");
            System.out.println("提示：运行 UserService 测试时会创建该用户");
            return;
        }

        System.out.println("=== 测试查询所有分类 ===");
        List<Category> all = service.findAll();
        System.out.println("当前分类数: " + all.size());
        for (Category c : all)
        {
            System.out.println("  - " + c.getCategoryId() + ": " + c.getCategoryName());
        }

        // 如果分类为空，先初始化
        if (all.isEmpty())
        {
            System.out.println("\n=== 初始化默认分类 ===");
            int initCount = service.initDefaultCategories(admin);
            System.out.println("初始化了 " + initCount + " 条默认分类");

            // 重新查询
            all = service.findAll();
            System.out.println("当前分类数: " + all.size());
        }

        // 1. 测试新增分类
        System.out.println("\n=== 测试新增分类 ===");
        boolean addResult = service.addCategory(admin, "耳机");
        System.out.println("新增分类 '耳机': " + (addResult ? "✅ 成功" : "❌ 失败（可能已存在）"));

        boolean addResult2 = service.addCategory(admin, "水杯");
        System.out.println("新增分类 '水杯': " + (addResult2 ? "✅ 成功" : "❌ 失败（可能已存在）"));

        // 2. 测试查询所有分类
        System.out.println("\n=== 测试查询所有分类 ===");
        List<Category> afterAdd = service.findAll();
        System.out.println("当前分类数: " + afterAdd.size());
        for (Category c : afterAdd)
        {
            System.out.println("  - " + c.getCategoryId() + ": " + c.getCategoryName());
        }

        // 3. 测试修改分类
        System.out.println("\n=== 测试修改分类 ===");
        if (!afterAdd.isEmpty())
        {
            // 找到测试添加的分类进行修改
            Category target = null;
            for (Category c : afterAdd)
            {
                if ("耳机".equals(c.getCategoryName()) || "水杯".equals(c.getCategoryName()))
                {
                    target = c;
                    break;
                }
            }

            if (target != null)
            {
                String oldName = target.getCategoryName();
                String newName = oldName + "(已修改)";
                boolean updateResult = service.updateCategory(admin, target.getCategoryId(), newName);
                System.out.println("修改分类 '" + oldName + "' -> '" + newName + "': " +
                        (updateResult ? "✅ 成功" : "❌ 失败"));

                // 验证修改结果
                Category updated = service.findById(target.getCategoryId());
                if (updated != null)
                {
                    System.out.println("修改后分类名称: " + updated.getCategoryName());
                }
            }
            else
            {
                System.out.println("⚠️ 未找到可修改的测试分类");
            }
        }

        // 4. 测试根据名称查询
        System.out.println("\n=== 测试根据名称查询 ===");
        Category foundByName = service.findByName("手机");
        if (foundByName != null)
        {
            System.out.println("查询 '手机' 结果: " + foundByName.getCategoryId() + " - " + foundByName.getCategoryName());
        }
        else
        {
            System.out.println("未找到分类 '手机'");
        }

        // 5. 测试删除分类（删除之前新增的测试分类）
        System.out.println("\n=== 测试删除分类 ===");
        // 查找新增的测试分类
        List<Category> current = service.findAll();
        for (Category c : current)
        {
            String name = c.getCategoryName();
            if (name != null && (name.contains("耳机") || name.contains("水杯") ||
                    name.endsWith("(已修改)")))
            {
                boolean deleteResult = service.deleteCategory(admin, c.getCategoryId());
                System.out.println("删除分类 '" + name + "': " +
                        (deleteResult ? "✅ 成功" : "❌ 失败（可能被引用）"));
            }
        }

        // 最终统计
        System.out.println("\n=== 最终分类列表 ===");
        List<Category> finalList = service.findAll();
        System.out.println("当前分类数: " + finalList.size());
        for (Category c : finalList)
        {
            System.out.println("  - " + c.getCategoryId() + ": " + c.getCategoryName());
        }

        System.out.println("\n测试完成！");
    }
}