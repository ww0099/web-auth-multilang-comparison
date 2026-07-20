/*
 * User.java — JPA 实体类
 *
 * 对应论文：代码清单 4-5（第 4.3.3 节）
 *
 * 说明：@Entity 注解将 Java 类映射为数据库表，
 *       @Id + @GeneratedValue 自动生成主键，
 *       @Column 定义字段约束（唯一、非空、长度）。
 *
 * 对比（论文第 4.3.3 节）：
 *   — C/CGI：struct User 定义在头文件中，数据存储在 CSV
 *   — Java SE：POJO + JSON 文件存储
 *   — Spring Boot：@Entity → JPA → H2 数据库，ORM 自动完成对象-关系映射
 *      开发者不再需要手动编写 SQL 和文件读写代码
 */

package com.example.demo.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String username;           // 用户名，唯一约束

    @Column(nullable = false, length = 100)
    private String password;           // 存储 BCrypt 哈希值（永不明文）

    @Column(length = 100)
    private String email;              // 邮箱（可选）

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;   // 注册时间

    /* =====================
     * 无参构造器（JPA 要求）
     * ===================== */
    public User() {}

    /* =====================
     * Getter / Setter
     * ===================== */
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
