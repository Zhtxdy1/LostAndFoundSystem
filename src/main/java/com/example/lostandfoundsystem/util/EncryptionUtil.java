package com.example.lostandfoundsystem.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 密码加密工具类
 * 使用 SHA-256 算法对密码进行加密
 */
public class EncryptionUtil
{
    /**
     * 对密码进行 SHA-256 加密
     * @param password 明文密码
     * @return 加密后的哈希字符串
     */
    public static String encrypt(String password)
    {
        try
        {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = md.digest(password.getBytes());

            // 将字节数组转换为十六进制字符串
            StringBuilder hexString = new StringBuilder();
            for (byte b : hashBytes)
            {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1)
                {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        }
        catch (NoSuchAlgorithmException e)
        {
            e.printStackTrace();
            // 降级方案：如果 SHA-256 不可用，使用简单的散列（仅用于课程设计应急）
            return String.valueOf(password.hashCode());
        }
    }

    /**
     * 验证密码是否匹配
     * @param rawPassword  明文密码
     * @param encryptedPassword 加密后的密码（从数据库取出）
     * @return true 匹配, false 不匹配
     */
    public static boolean verify(String rawPassword, String encryptedPassword)
    {
        return encrypt(rawPassword).equals(encryptedPassword);
    }

    // 测试方法
    public static void main(String[] args)
    {
        String raw = "123456";
        String encrypted = encrypt(raw);
        System.out.println("明文: " + raw);
        System.out.println("加密后: " + encrypted);
        System.out.println("验证结果: " + verify(raw, encrypted));
    }
}