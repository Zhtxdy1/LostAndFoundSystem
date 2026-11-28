package com.example.lostandfoundsystem.service;

import com.example.lostandfoundsystem.util.AppConfig;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 数据库备份服务
 */
public class BackupService
{
    private static final String DB_NAME = AppConfig.getDbName();
    private static final String DB_USER = AppConfig.getDbUser();
    private static final String DB_PASSWORD = AppConfig.getDbPassword();
    private static final String MYSQLDUMP_PATH = AppConfig.getMysqldumpPath();
    private static final String BACKUP_DIR = "backup";

    public BackupService()
    {
        File dir = new File(BACKUP_DIR);
        if (!dir.exists())
        {
            dir.mkdirs();
        }
    }

    public String backup()
    {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String fileName = DB_NAME + "_" + timestamp + ".sql";
        File outputFile = new File(BACKUP_DIR, fileName);

        // 使用 ProcessBuilder，通过环境变量传递密码，避免出现在命令行参数中
        ProcessBuilder pb = new ProcessBuilder(
                MYSQLDUMP_PATH,
                "-u" + DB_USER,
                DB_NAME
        );
        pb.environment().put("MYSQL_PWD", DB_PASSWORD);

        // 把标准输出重定向到备份文件
        pb.redirectOutput(outputFile);
        // 把错误输出合并到标准错误（也可以重定向到文件方便排查）
        pb.redirectErrorStream(true);

        try
        {
            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode == 0)
            {
                System.out.println("✅ 备份成功: " + outputFile.getAbsolutePath());
                return outputFile.getAbsolutePath();
            }
            else
            {
                // 如果 exitCode 不为 0，读取错误信息
                System.err.println("❌ 备份失败，退出码: " + exitCode);
                return null;
            }
        }
        catch (IOException | InterruptedException e)
        {
            e.printStackTrace();
            return null;
        }
    }

    public String getBackupDir()
    {
        return BACKUP_DIR;
    }

    public static void main(String[] args)
    {
        BackupService service = new BackupService();
        String result = service.backup();
        if (result == null)
        {
            System.out.println("备份失败，请检查数据库连接信息或 mysqldump 是否可用。");
        }
    }
}