/*
 * RegisterRequest.java — 注册请求 DTO（Data Transfer Object）
 *
 * 对应论文：第 3.1.1 节 + 第 4.3.5 节
 *
 * 说明：Spring MVC 通过 @ModelAttribute 将 HTTP 请求参数
 *       自动绑定到此对象的字段上（通过 setter 方法）。
 *       这是 Spring Boot"数据绑定"能力的体现 —
 *       C/CGI 需要手动解析 POST body 字符串，
 *       Java SE 需要手动从 Map<String,String> 中取值。
 */

package com.example.demo.dto;

public class RegisterRequest {
    private String username;
    private String password;
    private String confirmPassword;
    private String email;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
