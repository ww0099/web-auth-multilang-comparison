/*
 * JsonUtil.java — JSON 文件读写工具
 *
 * 对应论文：第 3.2.2 节 数据存储方式 + 第 4.2.2 节
 *
 * 说明：Java SE 版本使用 JSON 文件存储用户数据（不使用外部 JSON 库，
 *       手动序列化/反序列化，体现"无框架"时代的数据管理方式）。
 *       相比 C/CGI 版本的 CSV 存储，JSON 具有更好的结构化表达能力。
 *
 * 对比：Spring Boot 使用 JPA + H2 数据库，Flask 使用 SQLAlchemy + SQLite —
 *       数据持久化从"手动文件操作"到"ORM 自动映射"的演进。
 */

package util;

import model.User;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class JsonUtil {
    private static final String DATA_FILE = "src/data/users.json";

    /**
     * 加载所有用户
     */
    public static List<User> loadUsers() {
        List<User> users = new ArrayList<>();
        Path path = Paths.get(DATA_FILE);
        if (!Files.exists(path)) return users;

        try {
            String content = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            users = parseUsersJson(content);
        } catch (IOException e) {
            System.err.println("读取用户数据失败: " + e.getMessage());
        }
        return users;
    }

    /**
     * 保存新用户（追加写入，每次都重写整个 JSON 数组）
     */
    public static void saveUser(User user) {
        List<User> users = loadUsers();
        users.add(user);
        String json = toUsersJson(users);
        try {
            Path path = Paths.get(DATA_FILE);
            Files.createDirectories(path.getParent());
            Files.write(path, json.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            System.err.println("保存用户数据失败: " + e.getMessage());
        }
    }

    /**
     * 简易 JSON 解析（仅支持 users 数组）
     */
    private static List<User> parseUsersJson(String json) {
        List<User> users = new ArrayList<>();
        // 去除空白并定位数组
        json = json.trim();
        if (!json.startsWith("[") || !json.endsWith("]")) return users;
        json = json.substring(1, json.length() - 1).trim();

        // 按 "}," 分割对象
        String[] objects = json.split("\\},\\s*\\{");
        for (String objStr : objects) {
            objStr = objStr.trim()
                .replace("{", "").replace("}", "").replace("\"", "");
            User user = new User();
            String[] pairs = objStr.split(",");
            for (String pair : pairs) {
                String[] kv = pair.split(":", 2);
                if (kv.length != 2) continue;
                String key = kv[0].trim();
                String value = kv[1].trim();
                switch (key) {
                    case "id": user.setId(Integer.parseInt(value)); break;
                    case "username": user.setUsername(value); break;
                    case "passwordHash": user.setPasswordHash(value); break;
                    case "salt": user.setSalt(value); break;
                    case "email": user.setEmail(value); break;
                    case "createdAt": user.setCreatedAt(value); break;
                }
            }
            users.add(user);
        }
        return users;
    }

    /**
     * 序列化为简易 JSON
     */
    private static String toUsersJson(List<User> users) {
        StringBuilder sb = new StringBuilder("[\n");
        for (int i = 0; i < users.size(); i++) {
            User u = users.get(i);
            sb.append("  {\n");
            sb.append("    \"id\": ").append(u.getId()).append(",\n");
            sb.append("    \"username\": \"").append(escape(u.getUsername())).append("\",\n");
            sb.append("    \"passwordHash\": \"").append(escape(u.getPasswordHash())).append("\",\n");
            sb.append("    \"salt\": \"").append(escape(u.getSalt())).append("\",\n");
            sb.append("    \"email\": \"").append(escape(u.getEmail())).append("\",\n");
            sb.append("    \"createdAt\": \"").append(escape(u.getCreatedAt())).append("\"\n");
            sb.append("  }");
            if (i < users.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("]\n");
        return sb.toString();
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
