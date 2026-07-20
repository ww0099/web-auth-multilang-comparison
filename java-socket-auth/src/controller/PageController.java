/*
 * PageController.java — 页面展示控制器
 *
 * 对应论文：第 4.2.2 节 controller 层
 *
 * 说明：处理首页 / 和个人中心 /profile 等页面展示请求。
 *       与 AuthController 分离体现了"关注分离"原则 —
 *       负责"展示页面"的控制器独立于负责"处理认证"的控制器。
 */

package controller;

import http.HttpRequest;
import http.HttpResponse;
import model.User;
import util.JsonUtil;
import util.SessionManager;

public class PageController {

    /**
     * 首页
     */
    public void showHomePage(HttpRequest req, HttpResponse res) {
        SessionManager.Session session = getCurrentSession(req);
        boolean loggedIn = session != null;
        String username = loggedIn ? session.getUsername() : "";

        String body = "<!DOCTYPE html>\n" +
        "<html lang=\"zh-CN\">\n" +
        "<head>\n" +
        "  <meta charset=\"UTF-8\">\n" +
        "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
        "  <title>用户认证系统</title>\n" +
        "  <style>\n" +
        "    * { margin: 0; padding: 0; box-sizing: border-box; }\n" +
        "    body { font-family: Arial, sans-serif; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); min-height: 100vh; display: flex; justify-content: center; align-items: center; }\n" +
        "    .container { background: #fff; padding: 3rem; border-radius: 12px; box-shadow: 0 10px 40px rgba(0,0,0,0.2); text-align: center; max-width: 500px; }\n" +
        "    h1 { color: #333; margin-bottom: 1rem; font-size: 1.8rem; }\n" +
        "    p { color: #666; margin-bottom: 2rem; line-height: 1.6; }\n" +
        "    .nav { display: flex; gap: 1rem; justify-content: center; flex-wrap: wrap; }\n" +
        "    .btn { display: inline-block; padding: 0.75rem 2rem; border-radius: 6px; text-decoration: none; font-weight: bold; transition: all 0.2s; }\n" +
        "    .btn-primary { background: #667eea; color: #fff; }\n" +
        "    .btn-primary:hover { background: #5a6fd6; }\n" +
        "    .btn-outline { border: 2px solid #667eea; color: #667eea; }\n" +
        "    .btn-outline:hover { background: #667eea; color: #fff; }\n" +
        "    .welcome { color: #27ae60; font-size: 1.1rem; margin-bottom: 1.5rem; }\n" +
        "  </style>\n" +
        "</head>\n" +
        "<body>\n" +
        "  <div class=\"container\">\n" +
        "    <h1>🔐 用户认证系统</h1>\n" +
        "    <p>多语言视角下的 Web 应用实现与对比<br>—— 以用户认证模块为例</p>\n" +
        (loggedIn ?
         "    <p class=\"welcome\">欢迎回来，" + username + "！</p>\n" +
         "    <div class=\"nav\">\n" +
         "      <a class=\"btn btn-primary\" href=\"/profile\">个人中心</a>\n" +
         "      <a class=\"btn btn-outline\" href=\"/logout\">退出登录</a>\n" +
         "    </div>\n" :
         "    <div class=\"nav\">\n" +
         "      <a class=\"btn btn-primary\" href=\"/login\">登录</a>\n" +
         "      <a class=\"btn btn-outline\" href=\"/register\">注册</a>\n" +
         "    </div>\n") +
        "  </div>\n" +
        "</body>\n" +
        "</html>";

        res.setBody(body);
    }

    /**
     * 个人中心（需登录）
     *
     * 对应论文第 3.1.3 节：访问控制 + 用户信息展示
     */
    public void showProfilePage(HttpRequest req, HttpResponse res) {
        SessionManager.Session session = getCurrentSession(req);
        if (session == null) {
            res.sendRedirect("/login?redirect=/profile");
            return;
        }

        /* 从 JSON 文件加载完整用户信息 */
        String email = "未填写";
        String createdAt = "";
        for (User u : JsonUtil.loadUsers()) {
            if (u.getUsername().equals(session.getUsername())) {
                email = u.getEmail().isEmpty() ? "未填写" : u.getEmail();
                createdAt = u.getCreatedAt();
                break;
            }
        }

        String body = "<!DOCTYPE html>\n" +
        "<html lang=\"zh-CN\">\n" +
        "<head>\n" +
        "  <meta charset=\"UTF-8\">\n" +
        "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
        "  <title>个人中心</title>\n" +
        "  <style>\n" +
        "    * { margin: 0; padding: 0; box-sizing: border-box; }\n" +
        "    body { font-family: Arial, sans-serif; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); min-height: 100vh; display: flex; justify-content: center; align-items: center; }\n" +
        "    .card { background: #fff; padding: 2.5rem; border-radius: 12px; box-shadow: 0 10px 40px rgba(0,0,0,0.2); width: 100%; max-width: 450px; }\n" +
        "    h1 { text-align: center; color: #333; margin-bottom: 1.5rem; }\n" +
        "    .avatar { width: 80px; height: 80px; background: #667eea; border-radius: 50%; margin: 0 auto 1.5rem; display: flex; align-items: center; justify-content: center; font-size: 2rem; color: #fff; }\n" +
        "    .info { margin-bottom: 1.5rem; }\n" +
        "    .info-item { display: flex; padding: 0.75rem 0; border-bottom: 1px solid #eee; }\n" +
        "    .info-item:last-child { border-bottom: none; }\n" +
        "    .info-label { color: #999; width: 80px; flex-shrink: 0; font-size: 0.9rem; }\n" +
        "    .info-value { color: #333; font-weight: 500; }\n" +
        "    .btn { display: block; width: 100%; padding: 0.75rem; text-align: center; border-radius: 6px; text-decoration: none; font-weight: bold; font-size: 1rem; transition: all 0.2s; margin-bottom: 0.75rem; }\n" +
        "    .btn-logout { background: #e74c3c; color: #fff; }\n" +
        "    .btn-logout:hover { background: #c0392b; }\n" +
        "    .btn-home { background: transparent; color: #667eea; border: 2px solid #667eea; }\n" +
        "    .btn-home:hover { background: #667eea; color: #fff; }\n" +
        "  </style>\n" +
        "</head>\n" +
        "<body>\n" +
        "  <div class=\"card\">\n" +
        "    <div class=\"avatar\">👤</div>\n" +
        "    <h1>个人中心</h1>\n" +
        "    <div class=\"info\">\n" +
        "      <div class=\"info-item\">\n" +
        "        <span class=\"info-label\">用户名</span>\n" +
        "        <span class=\"info-value\">" + session.getUsername() + "</span>\n" +
        "      </div>\n" +
        "      <div class=\"info-item\">\n" +
        "        <span class=\"info-label\">注册时间</span>\n" +
        "        <span class=\"info-value\">" + createdAt + "</span>\n" +
        "      </div>\n" +
        "      <div class=\"info-item\">\n" +
        "        <span class=\"info-label\">邮箱</span>\n" +
        "        <span class=\"info-value\">" + email + "</span>\n" +
        "      </div>\n" +
        "    </div>\n" +
        "    <a href=\"/logout\" class=\"btn btn-logout\">退出登录</a>\n" +
        "    <a href=\"/\" class=\"btn btn-home\">返回首页</a>\n" +
        "  </div>\n" +
        "</body>\n" +
        "</html>";

        res.setBody(body);
    }

    /**
     * 从请求中获取当前 Session
     */
    private SessionManager.Session getCurrentSession(HttpRequest req) {
        String sessionId = req.getCookie("session_id");
        if (sessionId == null) return null;
        return SessionManager.getSession(sessionId);
    }
}
