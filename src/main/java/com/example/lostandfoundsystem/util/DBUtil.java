package com.example.lostandfoundsystem.util;

import java.sql.*;

/**
 * 数据库连接工具类
 * 提供获取数据库连接和释放资源的方法
 */
public class DBUtil
{

    // 1. 数据库连接参数（从 config.properties 或环境变量读取，源码中不再保存密码）
    private static final String URL = AppConfig.getDbUrl();
    private static final String USER = AppConfig.getDbUser();
    private static final String PASSWORD = AppConfig.getDbPassword();

    // 2. 静态代码块：加载 MySQL JDBC 驱动（MySQL 8.x 推荐使用 com.mysql.cj.jdbc.Driver）
    static
    {
        try
        {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e)
        {
            e.printStackTrace();
            throw new RuntimeException("MySQL JDBC 驱动加载失败！");
        }
    }

    /**
     * 获取数据库连接对象
     * @return Connection 对象
     * @throws SQLException 连接失败时抛出
     */
    public static Connection getConnection() throws SQLException
    {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /**
     * 释放资源（关闭 ResultSet、Statement、Connection）
     * @param rs   ResultSet 对象
     * @param stmt Statement 对象（包括 PreparedStatement）
     * @param conn Connection 对象
     */
    public static void close(ResultSet rs, Statement stmt, Connection conn)
    {

        if (rs != null)
        {
            try
            {
                rs.close();
            } catch (SQLException e)
            {
                e.printStackTrace();
            }
        }
        if (stmt != null)
        {
            try
            {
                stmt.close();
            } catch (SQLException e)
            {
                e.printStackTrace();
            }
        }
        if (conn != null)
        {
            try
            {
                conn.close();
            } catch (SQLException e)
            {
                e.printStackTrace();
            }
        }
    }

    /**
     * 重载：关闭 Statement 和 Connection（不需要 ResultSet 时使用）
     */
    public static void close(Statement stmt, Connection conn)
    {
        close(null, stmt, conn);
    }

    // 3. 测试方法：验证数据库连接是否成功
    public static void main(String[] args)
    {
        try (Connection conn = DBUtil.getConnection())
        {
            System.out.println("✅ 数据库连接成功！");
            System.out.println("数据库版本: " + conn.getMetaData().getDatabaseProductVersion());
        } catch (SQLException e)
        {
            System.err.println("❌ 数据库连接失败！错误信息：");
            e.printStackTrace();
        }
    }
}