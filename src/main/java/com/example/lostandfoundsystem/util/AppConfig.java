package com.example.lostandfoundsystem.util;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * 应用配置读取工具。
 *
 * <p>配置优先级：环境变量 &gt; classpath 下的 config.properties &gt; 内置默认值。
 * 数据库密码等敏感信息不应写在源码中，请通过本地 config.properties 或环境变量提供。</p>
 */
public final class AppConfig
{
    private static final String CONFIG_FILE = "config.properties";
    private static final Properties PROPS = loadProperties();

    private AppConfig()
    {
    }

    private static Properties loadProperties()
    {
        Properties props = new Properties();
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(CONFIG_FILE))
        {
            if (in != null)
            {
                props.load(in);
            }
        }
        catch (IOException e)
        {
            System.err.println("警告：读取 config.properties 失败，" + e.getMessage());
        }
        return props;
    }

    /**
     * 按优先级读取配置项。
     *
     * @param key          config.properties 中的键
     * @param envKey       对应的环境变量名
     * @param defaultValue 都未提供时使用的默认值
     * @return 配置项的值
     */
    private static String get(String key, String envKey, String defaultValue)
    {
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.trim().isEmpty())
        {
            return envValue.trim();
        }
        String propValue = PROPS.getProperty(key);
        if (propValue != null && !propValue.trim().isEmpty())
        {
            return propValue.trim();
        }
        return defaultValue;
    }

    public static String getDbUrl()
    {
        return get(
                "db.url",
                "LOSTFOUND_DB_URL",
                "jdbc:mysql://localhost:3306/lost_and_found_db?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&allowPublicKeyRetrieval=true"
        );
    }

    public static String getDbUser()
    {
        return get("db.user", "LOSTFOUND_DB_USER", "root");
    }

    public static String getDbPassword()
    {
        return get("db.password", "LOSTFOUND_DB_PASSWORD", "");
    }

    public static String getDbName()
    {
        return get("db.name", "LOSTFOUND_DB_NAME", "lost_and_found_db");
    }

    public static String getMysqldumpPath()
    {
        return get("mysqldump.path", "LOSTFOUND_MYSQLDUMP_PATH", "mysqldump");
    }
}
