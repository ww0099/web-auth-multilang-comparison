/*
 * UserService.java — 用户业务接口
 *
 * 对应论文：第 4.3.2 节 分层架构
 *
 * 说明：定义接口而非直接写实现类，体现了"面向接口编程"原则。
 *       这也是 Spring IoC 容器能够实现依赖注入的前提 —
 *       Controller 依赖 UserService 接口，具体被注入哪个实现
 *       由 Spring 容器根据 @Service 注解自动决定。
 *
 * 对比（论文第 4.3.4 节）：
 *   — C/CGI：函数声明在 auth.h 中（无接口/实现分离）
 *   — Java SE：UserService 直接是具体类（无接口抽象）
 *   — Spring Boot：接口 + 实现分离，支持策略替换
 */

package com.example.demo.service;

import com.example.demo.Result;
import jakarta.servlet.http.HttpSession;

public interface UserService {

    /**
     * 用户注册
     * @return Result — 成功或失败及消息
     */
    Result register(String username, String password,
                    String confirmPassword, String email);

    /**
     * 用户登录
     * @param session HttpSession — Spring 自动注入当前请求的会话
     * @return Result
     */
    Result login(String username, String password, HttpSession session);
}
