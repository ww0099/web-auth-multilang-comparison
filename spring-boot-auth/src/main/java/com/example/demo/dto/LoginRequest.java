/*
 * LoginRequest.java — 登录请求 DTO
 *
 * 对应论文：第 3.1.2 节
 */

package com.example.demo.dto;

public class LoginRequest {
    private String username;
    private String password;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
