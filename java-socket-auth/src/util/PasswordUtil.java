/*
 * PasswordUtil.java — 密码工具类：SHA-256 + 盐值
 *
 * 对应论文：第 2.3.2 节 密码存储与安全方案 + 第 4.2.2 节
 *
 * 说明：Java SE 版本与 C/CGI 版本一致，使用 SHA-256 + 每用户独立盐值。
 *       Spring Boot / Flask 版本升级为 BCrypt，体现框架提供的安全能力差异。
 */

package util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

public class PasswordUtil {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int SALT_BYTES = 8;  // 64 位

    /**
     * 生成随机盐值（十六进制字符串）
     */
    public static String generateSalt() {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        StringBuilder sb = new StringBuilder();
        for (byte b : salt) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * 对密码加盐后进行 SHA-256 哈希
     */
    public static String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String combined = salt + ":" + password;
            byte[] hash = md.digest(combined.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 算法不可用", e);
        }
    }

    /**
     * 验证密码是否匹配
     */
    public static boolean verifyPassword(String password, String salt,
                                         String storedHash) {
        String computedHash = hashPassword(password, salt);
        return computedHash.equals(storedHash);
    }
}
