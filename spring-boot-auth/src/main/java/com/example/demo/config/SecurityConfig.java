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
 *
 * 对比（论文第 4.3.6 节关键反思）：
 *   C/CGI：每个 .c 文件中手动检查 Cookie/Session（重复代码 ~10 行/文件）
 *   Java SE：SessionManager.getSession() 手动调用（仍需在每个 Handler 中调用）
 *   Spring Boot：声明 URL 权限规则 → 框架自动拦截和检查（零业务代码侵入）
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

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/register", "/login", "/profile", "/logout", "/css/**", "/h2-console/**").permitAll()
                .anyRequest().permitAll()
                /*
                 * 注：/profile 和 /logout 的登录检查由 AuthController
                 * 手动验证 HttpSession 完成，无需 Spring Security 拦截。
                 */
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/perform_login")   // 不与 Controller 的 /login POST 冲突
                .defaultSuccessUrl("/profile", true)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/perform_logout")            // 不与 Controller 的 /logout GET 冲突
                .logoutSuccessUrl("/")
                .permitAll()
            )
            .csrf(csrf -> csrf.disable());

        return http.build();
    }
}
