/*
 * AuthController.java — 认证控制器
 *
 * 对应论文：第 4.2.2 节 controller 层
 *
 * 说明：处理 /login、/register、/logout 等认证相关请求。
 *       每个方法接收 HttpRequest + HttpResponse，
 *       手动读取请求参数、调用 Service、设置响应。
 *
 * 对比：
 *   — Spring Boot AuthController（代码清单 4-8）：
 *     使用 @PostMapping 自动路由，@ModelAttribute 自动参数绑定
 *   — Flask auth.py（代码清单 4-12）：
 *     使用 @auth_bp.route 装饰器，request.form 字典自动解析
 */

package controller;

import http.HttpRequest;
import http.HttpResponse;
import service.UserService;
import util.SessionManager;

public class AuthController {

    private final UserService userService = new UserService();

    /**
     * 处理登录（GET 和 POST）
     *
     * 论文第 4.2.3 节关键反思一：
     * 方法内部需要手动区分 HTTP 方法，同时处理"展示表单"和"处理提交"两件事。
     * Spring Boot 通过 @GetMapping + @PostMapping 将两者分离到不同方法。
     */
    public void handleLogin(HttpRequest req, HttpResponse res) {
        if ("GET".equals(req.getMethod())) {
            showLoginPage(req, res);
        } else if ("POST".equals(req.getMethod())) {
            processLogin(req, res);
        }
    }

    private void showLoginPage(HttpRequest req, HttpResponse res) {
        String registered = req.getQueryParam("registered");
        String successMsg = (registered != null) ?
            "<div class=\"success\">注册成功！请使用新账号登录。</div>" : "";

        res.setBody(renderLoginHtml(null, successMsg));
    }

    private void processLogin(HttpRequest req, HttpResponse res) {
        String username = req.getFormParams().get("username");
        String password = req.getFormParams().get("password");

        SessionManager.Session session = userService.login(username, password);
        if (session == null) {
            res.setBody(renderLoginHtml("用户名或密码错误", ""));
            return;
        }

        /* 登录成功：设置 Cookie → 302 重定向到 /profile */
        res.setCookie("session_id", session.getSessionId(), "/", 30 * 60);
        res.sendRedirect("/profile");
    }

    /**
     * 处理注册（GET 和 POST）
     */
    public void handleRegister(HttpRequest req, HttpResponse res) {
        if ("GET".equals(req.getMethod())) {
            res.setBody(renderRegisterHtml(null));
        } else if ("POST".equals(req.getMethod())) {
            String username = req.getFormParams().get("username");
            String password = req.getFormParams().get("password");
            String confirm = req.getFormParams().get("confirm_password");
            String email = req.getFormParams().get("email");

            String error = userService.register(username, password, confirm, email);
            if (error != null) {
                res.setBody(renderRegisterHtml(error));
            } else {
                res.sendRedirect("/login?registered");
            }
        }
    }

    /**
     * 处理退出登录
     */
    public void handleLogout(HttpRequest req, HttpResponse res) {
        String sessionId = req.getCookie("session_id");
        SessionManager.deleteSession(sessionId);
        res.setCookie("session_id", "", "/", -1);  // 删除客户端 Cookie
        res.sendRedirect("/");
    }

    /* ============================
     * HTML 渲染（简单字符串拼接，无模板引擎）
     * ============================ */

    private String renderLoginHtml(String error, String success) {
        return "<!DOCTYPE html>\n" +
        "<html lang=\"zh-CN\">\n" +
        "<head>\n" +
        "  <meta charset=\"UTF-8\">\n" +
        "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
        "  <title>用户登录</title>\n" +
        "  <style>\n" +
        "    * { margin: 0; padding: 0; box-sizing: border-box; }\n" +
        "    body { font-family: Arial, sans-serif; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); min-height: 100vh; display: flex; justify-content: center; align-items: center; }\n" +
        "    .card { background: #fff; padding: 2.5rem; border-radius: 12px; box-shadow: 0 10px 40px rgba(0,0,0,0.2); width: 100%; max-width: 400px; }\n" +
        "    h1 { text-align: center; color: #333; margin-bottom: 1.5rem; }\n" +
        "    .error { background: #ffeaea; color: #e74c3c; padding: 0.75rem; border-radius: 6px; margin-bottom: 1rem; text-align: center; font-size: 0.9rem; }\n" +
        "    .success { background: #eaffea; color: #27ae60; padding: 0.75rem; border-radius: 6px; margin-bottom: 1rem; text-align: center; font-size: 0.9rem; }\n" +
        "    .form-group { margin-bottom: 1rem; }\n" +
        "    label { display: block; color: #555; margin-bottom: 0.3rem; font-size: 0.9rem; }\n" +
        "    input { width: 100%; padding: 0.7rem; border: 1px solid #ddd; border-radius: 6px; font-size: 1rem; transition: border 0.2s; }\n" +
        "    input:focus { outline: none; border-color: #667eea; }\n" +
        "    .btn { width: 100%; padding: 0.75rem; background: #667eea; color: #fff; border: none; border-radius: 6px; font-size: 1rem; cursor: pointer; font-weight: bold; }\n" +
        "    .btn:hover { background: #5a6fd6; }\n" +
        "    .footer { text-align: center; margin-top: 1rem; color: #666; font-size: 0.9rem; }\n" +
        "    .footer a { color: #667eea; text-decoration: none; }\n" +
        "  </style>\n" +
        "</head>\n" +
        "<body>\n" +
        "  <div class=\"card\">\n" +
        "    <h1>🔑 用户登录</h1>\n" +
        (error != null ? "    <div class=\"error\">" + error + "</div>\n" : "") +
        (success.isEmpty() ? "" : "    " + success + "\n") +
        "    <form method=\"POST\" action=\"/login\">\n" +
        "      <div class=\"form-group\">\n" +
        "        <label for=\"username\">用户名</label>\n" +
        "        <input type=\"text\" id=\"username\" name=\"username\" required placeholder=\"请输入用户名\">\n" +
        "      </div>\n" +
        "      <div class=\"form-group\">\n" +
        "        <label for=\"password\">密码</label>\n" +
        "        <input type=\"password\" id=\"password\" name=\"password\" required placeholder=\"请输入密码\">\n" +
        "      </div>\n" +
        "      <button type=\"submit\" class=\"btn\">登 录</button>\n" +
        "    </form>\n" +
        "    <p class=\"footer\">还没有账号？<a href=\"/register\">去注册</a></p>\n" +
        "  </div>\n" +
        "</body>\n" +
        "</html>";
    }

    private String renderRegisterHtml(String error) {
        return "<!DOCTYPE html>\n" +
        "<html lang=\"zh-CN\">\n" +
        "<head>\n" +
        "  <meta charset=\"UTF-8\">\n" +
        "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
        "  <title>用户注册</title>\n" +
        "  <style>\n" +
        "    * { margin: 0; padding: 0; box-sizing: border-box; }\n" +
        "    body { font-family: Arial, sans-serif; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); min-height: 100vh; display: flex; justify-content: center; align-items: center; }\n" +
        "    .card { background: #fff; padding: 2.5rem; border-radius: 12px; box-shadow: 0 10px 40px rgba(0,0,0,0.2); width: 100%; max-width: 420px; }\n" +
        "    h1 { text-align: center; color: #333; margin-bottom: 1.5rem; }\n" +
        "    .error { background: #ffeaea; color: #e74c3c; padding: 0.75rem; border-radius: 6px; margin-bottom: 1rem; text-align: center; font-size: 0.9rem; }\n" +
        "    .form-group { margin-bottom: 1rem; }\n" +
        "    label { display: block; color: #555; margin-bottom: 0.3rem; font-size: 0.9rem; }\n" +
        "    input { width: 100%; padding: 0.7rem; border: 1px solid #ddd; border-radius: 6px; font-size: 1rem; }\n" +
        "    input:focus { outline: none; border-color: #667eea; }\n" +
        "    .hint { font-size: 0.75rem; color: #999; margin-top: 0.15rem; }\n" +
        "    .btn { width: 100%; padding: 0.75rem; background: #667eea; color: #fff; border: none; border-radius: 6px; font-size: 1rem; cursor: pointer; font-weight: bold; }\n" +
        "    .btn:hover { background: #5a6fd6; }\n" +
        "    .footer { text-align: center; margin-top: 1rem; color: #666; font-size: 0.9rem; }\n" +
        "    .footer a { color: #667eea; text-decoration: none; }\n" +
        "  </style>\n" +
        "</head>\n" +
        "<body>\n" +
        "  <div class=\"card\">\n" +
        "    <h1>📝 用户注册</h1>\n" +
        (error != null ? "    <div class=\"error\">" + error + "</div>\n" : "") +
        "    <form method=\"POST\" action=\"/register\">\n" +
        "      <div class=\"form-group\">\n" +
        "        <label for=\"username\">用户名</label>\n" +
        "        <input type=\"text\" id=\"username\" name=\"username\" required minlength=\"4\" maxlength=\"20\" pattern=\"[a-zA-Z0-9_]{4,20}\" placeholder=\"4-20位字母、数字或下划线\">\n" +
        "        <p class=\"hint\">支持英文字母、数字、下划线</p>\n" +
        "      </div>\n" +
        "      <div class=\"form-group\">\n" +
        "        <label for=\"password\">密码</label>\n" +
        "        <input type=\"password\" id=\"password\" name=\"password\" required minlength=\"6\" maxlength=\"20\" placeholder=\"6-20位，需含字母和数字\">\n" +
        "        <p class=\"hint\">至少包含一个字母和一个数字</p>\n" +
        "      </div>\n" +
        "      <div class=\"form-group\">\n" +
        "        <label for=\"confirm_password\">确认密码</label>\n" +
        "        <input type=\"password\" id=\"confirm_password\" name=\"confirm_password\" required minlength=\"6\" maxlength=\"20\" placeholder=\"请再次输入密码\">\n" +
        "      </div>\n" +
        "      <div class=\"form-group\">\n" +
        "        <label for=\"email\">邮箱（选填）</label>\n" +
        "        <input type=\"email\" id=\"email\" name=\"email\" placeholder=\"example@mail.com\">\n" +
        "      </div>\n" +
        "      <button type=\"submit\" class=\"btn\">注 册</button>\n" +
        "    </form>\n" +
        "    <p class=\"footer\">已有账号？<a href=\"/login\">去登录</a></p>\n" +
        "  </div>\n" +
        "</body>\n" +
        "</html>";
    }
}
