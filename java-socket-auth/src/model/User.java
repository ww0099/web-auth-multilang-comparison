/*
 * User.java — 用户 POJO（Plain Old Java Object）
 *
 * 对应论文：第 4.2.2 节 项目结构 + 第 3.2.1 节 用户实体属性定义
 *
 * 说明：Java SE 版本使用纯 POJO 定义数据模型，无任何框架注解。
 *       字段为 private，通过 getter/setter 访问（封装原则）。
 *       与 Spring Boot 版本的 @Entity User 类对比：
 *       — Java SE：手动管理字段、手动序列化
 *       — Spring Boot：JPA 自动映射到数据库表
 */

package model;

public class User {
    private int id;
    private String username;
    private String passwordHash;  // SHA-256 哈希值 + 盐值
    private String salt;          // 每用户独立 64 位盐值
    private String email;
    private String createdAt;     // YYYY-MM-DD HH:MM:SS

    public User() {}

    public User(int id, String username, String passwordHash, String salt,
                String email, String createdAt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.email = email;
        this.createdAt = createdAt;
    }

    // Getters
    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getSalt() { return salt; }
    public String getEmail() { return email; }
    public String getCreatedAt() { return createdAt; }

    // Setters
    public void setId(int id) { this.id = id; }
    public void setUsername(String username) { this.username = username; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public void setSalt(String salt) { this.salt = salt; }
    public void setEmail(String email) { this.email = email; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return "User{id=" + id + ", username='" + username + "'" +
               ", email='" + email + "', createdAt='" + createdAt + "'}";
    }
}
