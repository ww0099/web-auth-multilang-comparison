/*
 * AuthController.java — 认证控制器
 *
 * 对应论文：代码清单 4-8（第 4.3.5 节）
 *
 * 说明：这是 Spring Boot 版本"声明式编程"的集中体现。
 *       每个方法上的注解（@GetMapping/@PostMapping）自动完成：
 *         → URL 路径映射
 *         → HTTP 方法匹配
 *         → 请求参数自动绑定（@ModelAttribute）
 *         → 方法返回值自动解析（String → 视图名 → Thymeleaf 模板）
 *
 * 对比（论文第 4.3.5 节）：
 *   — C/CGI：register.c 中手动 getenv+stdin 解析 HTTP，~15 行样板代码
 *   — Java SE：AuthController 手动区分 HTTP 方法，手动 Map 取值
 *   — Spring Boot：方法上的注解声明意图，框架负责执行细节
 *   — Flask：@app.route 装饰器 + request.form 字典
 */

package com.example.demo.controller;

import com.example.demo.Result;
import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterRequest;
import com.example.demo.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.Collections;

@Controller
public class AuthController {

    @Autowired
    private UserService userService;

    /* ============================
     * 首页
     * ============================ */
    @GetMapping("/")
    public String home(HttpSession session, Model model) {
        String username = (String) session.getAttribute("username");
        if (username != null) {
            model.addAttribute("username", username);
        }
        return "home";
    }

    /* ============================
     * 注册：GET → 显示表单 / POST → 处理注册
     * ============================ */
    @GetMapping("/register")
    public String showRegisterForm() {
        return "register";  // 视图名 → ViewResolver → templates/register.html
    }

    @PostMapping("/register")
    public String handleRegister(@ModelAttribute RegisterRequest request,
                                 Model model) {
        Result result = userService.register(
            request.getUsername(),
            request.getPassword(),
            request.getConfirmPassword(),
            request.getEmail()
        );

        if (!result.isSuccess()) {
            model.addAttribute("error", result.getMessage());
            return "register";  // 返回注册页并显示错误
        }
        return "redirect:/login?registered";  // 注册成功 → 重定向到登录页
    }

    /* ============================
     * 登录：GET → 显示表单 / POST → 处理登录
     * ============================ */
    @GetMapping("/login")
    public String showLoginForm() {
        return "login";
    }

    @PostMapping("/login")
    public String handleLogin(@ModelAttribute LoginRequest request,
                              HttpSession session, Model model) {
        Result result = userService.login(
            request.getUsername(),
            request.getPassword(),
            session
        );

        if (!result.isSuccess()) {
            model.addAttribute("error", result.getMessage());
            return "login";  // 登录失败 → 返回登录页并显示错误
        }
        // 设置 Spring Security SecurityContext，使 /profile 的 .authenticated() 检查通过
        UsernamePasswordAuthenticationToken auth =
            new UsernamePasswordAuthenticationToken(request.getUsername(), null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);
        return "redirect:/profile";  // 登录成功 → 重定向到个人中心
    }

    /* ============================
     * 个人中心（需登录，由 SecurityConfig 保护）
     * ============================ */
    @GetMapping("/profile")
    public String showProfile(HttpSession session, Model model) {
        String username = (String) session.getAttribute("username");
        if (username == null) {
            return "redirect:/login";  // 未登录 → 强制跳转登录页
        }
        model.addAttribute("username", username);
        return "profile";
    }

    /* ============================
     * 退出登录
     * ============================ */
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();  // 一行代码销毁 Session
        SecurityContextHolder.clearContext();  // 同步清除 Spring Security 上下文
        return "redirect:/";
    }
}
