/*
 * UserServiceImpl.java — 用户业务逻辑实现
 *
 * 对应论文：代码清单 4-7（第 4.3.4 节）
 *
 * 核心机制演示（论文第 4.3.4 节）：
 *   1. @Service — 声明此类为 Spring 管理的 Bean
 *   2. @Autowired — 依赖注入，Spring 自动提供 UserRepository 和 BCryptPasswordEncoder 实例
 *   3. @Transactional — 声明式事务，替代手动 try-catch-rollback
 *
 * 对比（论文第 5 章对比分析的核心素材）：
 *   — C/CGI register.c：~100 行，其中 ~30 行是 HTTP 基础设施代码
 *   — Java SE UserService：~40 行，不含 HTTP 处理但需手动管理 JSON 文件
 *   — Spring Boot UserServiceImpl：~40 行，全部是纯业务逻辑，无基础设施代码
 *     （HTTP 处理由 Controller 注解完成，数据访问由 JPA 代理完成）
 */

package com.example.demo.service.impl;

import com.example.demo.Result;
import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    /**
     * 用户注册
     *
     * 对应论文第 3.1.1 节规定的流程 + 代码清单 4-7
     * 对比：C 语言版本 register.c 的相同逻辑需要 ~70 行，
     *       其中 ~20 行用于 HTTP 解析和 CSV 文件操作。
     *       Spring Boot 版本中，这些"基础设施代码"被框架完全吸收。
     */
    @Override
    @Transactional  // 声明式事务 — C/CGI 需要 ~30 行手动实现（论文第 4.3.8 节对比）
    public Result register(String username, String password,
                           String confirmPassword, String email) {
        /* 验证 1：用户名格式 */
        if (username == null || !username.matches("^[a-zA-Z0-9_]{4,20}$")) {
            return Result.error("用户名需为4-20位字母、数字或下划线");
        }

        /* 验证 2：密码格式 */
        if (password == null || !password.matches("^(?=.*[a-zA-Z])(?=.*\\d).{6,20}$")) {
            return Result.error("密码需为6-20位，且包含至少一个字母和一个数字");
        }

        /* 验证 3：两次密码一致性 */
        if (!password.equals(confirmPassword)) {
            return Result.error("两次输入的密码不一致");
        }

        /*
         * 验证 4：用户名唯一性
         * JPA 自动生成 SQL：SELECT COUNT(*) FROM users WHERE username = ?
         */
        if (userRepository.existsByUsername(username)) {
            return Result.error("该用户名已被注册，请更换");
        }

        /*
         * 创建用户 + BCrypt 加密
         *
         * 对比（论文第 2.3.2 节）：
         *   C/CGI & Java SE：hash_password(password, salt, hash_out)
         *     — 需要手动生成盐值、手动拼接、手动执行 SHA-256
         *   Spring Boot：passwordEncoder.encode(password)
         *     — BCrypt 自动生成盐值内嵌到哈希结果中，一行代码完成
         */
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));  // BCrypt 一行完成
        user.setEmail(email != null ? email : "");
        user.setCreatedAt(LocalDateTime.now());

        userRepository.save(user);  // JPA 自动生成 INSERT SQL
        return Result.success("注册成功");
    }

    /**
     * 用户登录
     *
     * 对应论文第 3.1.2 节 + 代码清单 4-7
     */
    @Override
    public Result login(String username, String password, HttpSession session) {
        /*
         * 查询用户
         * JPA 自动生成 SQL：SELECT * FROM users WHERE username = ?
         */
        var userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) {
            return Result.error("用户名或密码错误");
            // 安全最佳实践：不区分"用户不存在"和"密码错误"
        }

        User user = userOpt.get();

        /*
         * BCrypt 密码验证
         * passwordEncoder.matches() 自动从存储的哈希值中提取盐值，
         * 使用相同 salt 对输入密码重新计算 BCrypt 哈希并比对。
         */
        if (!passwordEncoder.matches(password, user.getPassword())) {
            return Result.error("用户名或密码错误");
        }

        /*
         * 登录成功 — 设置 Session
         *
         * 对比（论文第 2.1.2 节）：
         *   C/CGI：手动生成 session_id → 手动 Set-Cookie 响应头
         *   Java SE：SessionManager.createSession() + 手动 Cookie 头
         *   Spring Boot：session.setAttribute() — 一行代码，
         *     Spring 自动完成 ID 生成、Cookie 设置、数据序列化
         */
        session.setAttribute("userId", user.getId());
        session.setAttribute("username", user.getUsername());
        return Result.success("登录成功");
    }
}
