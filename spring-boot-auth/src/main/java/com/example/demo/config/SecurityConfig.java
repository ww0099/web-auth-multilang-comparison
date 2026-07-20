/*
 * SecurityConfig.java — Spring Security 安全配置
 *
 * 对应论文：代码清单 4-9（第 4.3.6 节）
 *
 * 关键机制（论文第 4.3.6 节详细说明）：
 *   Spring Security 是基于"过滤器链（Filter Chain）"的安全框架。
 *   每个 HTTP 请求在到达 Controller 之前，都会经过一系列安全过滤器的检查。
 *
 *   本配置采用"声明式安全"范式：
 *     — .permitAll()：允许匿名访问
 *     — .authenticated()：需要已登录
 *     — .formLogin()：配置表单登录行为
 *     — .logout()：配置退出登录行为
 *
 * 对比（论文第 4.3.6 节关键反思）：
 *   C/CGI：每个 .c 文件中手动检查 Cookie/Session（重复代码 ~10 行/文件）
 *   Java SE：SessionManager.getSession() 手动调用（仍需在每个 Handler 中调用）
 *   Spring Boot：声明 URL 权限规则 → 框架自动拦截和检查（零业务代码侵入）
 *
 *   但是：声明式安全也有代价 —
 *     当行为与预期不符时（如 Spring Security 默认保护 /login 导致重定向循环），
 *     开发者需要在框架的 50 万行源码中定位问题，而非在自己写的 500 行代码中排查。
 *     这就是论文第 4.3.8 节讨论的"调试成本转移"问题。
 */

package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    /**
     * BCrypt 密码编码器 Bean
     *
     * 注入到 Spring IoC 容器后，任何需要密码加密的地方
     * 都可以通过 @Autowired 获取这个 Bean。
     */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 安全过滤器链配置
     *
     * 论文第 4.3.6 节：这是 Spring Security 的"声明式安全"核心 —
     * 开发者只需要声明"哪些 URL 需要什么权限"，
     * 框架自动在每个请求到达 Controller 前执行权限检查。
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            /* === 授权规则 === */
            .authorizeHttpRequests(auth -> auth
                /* 这些 URL 允许所有人访问 */
                .requestMatchers("/", "/register", "/login", "/css/**").permitAll()
                /* 这些 URL 需要认证后访问 */
                .requestMatchers("/profile", "/logout").authenticated()
                /* 其他所有请求也需要认证 */
                .anyRequest().authenticated()
            )
            /* === 表单登录配置 === */
            .formLogin(form -> form
                .loginPage("/login")               // 自定义登录页 URL
                .loginProcessingUrl("/login")       // 登录表单 POST 目标 URL
                .defaultSuccessUrl("/profile", true) // 登录成功后重定向
                .permitAll()
            )
            /* === 退出登录配置 === */
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/")
                .permitAll()
            )
            /*
             * 禁用 CSRF 保护
             *
             * 论文第 4.3.6 节说明：对于传统的表单 POST 应用，
             * 在开发实验阶段可以暂时禁用 CSRF 以简化调试。
             * 生产环境必须启用。
             */
            .csrf(csrf -> csrf.disable());

        return http.build();
    }
}
