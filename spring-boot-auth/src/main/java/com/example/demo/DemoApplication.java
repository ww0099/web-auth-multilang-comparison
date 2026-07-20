/*
 * DemoApplication.java — Spring Boot 应用入口
 *
 * 对应论文：第 4.3.2 节 项目分层架构
 *
 * @SpringBootApplication 是一个组合注解，包含：
 *   - @SpringBootConfiguration：标识为配置类
 *   - @EnableAutoConfiguration：触发 Spring Boot 自动配置机制
 *   - @ComponentScan：扫描当前包及子包的 @Component/@Service/@Controller
 *
 * 对比说明（论文第 4.3.8 节）：
 *   这一行注解背后，Spring Boot 自动完成了：
 *     → 启动内嵌 Tomcat
 *     → 初始化 Spring IoC 容器
 *     → 扫描所有 Bean
 *     → 配置 JPA + H2
 *     → 配置 Spring Security 过滤器链
 *     → 配置 Thymeleaf 视图解析器
 *
 *   在 C/CGI 版本中，上述每一步都需要开发者手动实现。
 */

package com.example.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}
