/*
 * Result.java — 统一响应结果封装
 *
 * 对应论文：第 4.3.4 节 UserService 返回类型
 *
 * 说明：简单的"成功/失败 + 消息"封装，用于 Service 层向 Controller 层传递结果。
 *       与 C/CGI（通过 printf 直接输出 HTML）、Java SE（通过 String 返回错误或 null）
 *       相比，提供了更明确的语义表达。
 */

package com.example.demo;

public class Result {
    private boolean success;
    private String message;

    private Result(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public static Result success(String message) {
        return new Result(true, message);
    }

    public static Result error(String message) {
        return new Result(false, message);
    }

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
}
