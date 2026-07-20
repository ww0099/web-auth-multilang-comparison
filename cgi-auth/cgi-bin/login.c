/*
 * login.c — 用户登录 CGI 程序
 *
 * 对应论文：第 3.1.2 节 登录功能规范 + 第 4.1.2 节
 * URL: GET /login → 显示登录表单
 *      POST /login → 处理登录验证
 *
 * 登录流程（论文第 3.1.2 节规定的 5 步）：
 *   (1) 展示登录表单（GET）
 *   (2) 接收用户名密码（POST）
 *   (3) 查询用户，不存在则返回模糊错误信息（安全最佳实践）
 *   (4) 验证密码（SHA-256+盐值比对）
 *   (5) 创建会话 → 设置 Cookie → 重定向到个人中心
 */

#include "auth.h"
#include <string.h>

/* 从环境变量读取 Cookie 并提取指定值 */
static void get_cookie_value(const char *cookie_header, const char *name,
                             char *value, size_t size) {
    if (cookie_header == NULL) return;
    char prefix[64];
    snprintf(prefix, sizeof(prefix), "%s=", name);
    const char *start = strstr(cookie_header, prefix);
    if (start == NULL) return;
    start += strlen(prefix);
    const char *end = strchr(start, ';');
    size_t len = end ? (size_t)(end - start) : strlen(start);
    if (len >= size) len = size - 1;
    strncpy(value, start, len);
    value[len] = '\0';
}

/* 输出登录表单 HTML 页面 */
static void show_login_form(const char *error, const char *registered) {
    print_content_type_html();
    printf("<!DOCTYPE html>\n");
    printf("<html lang=\"zh-CN\">\n");
    printf("<head>\n");
    printf("  <meta charset=\"UTF-8\">\n");
    printf("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
    printf("  <title>用户登录</title>\n");
    printf("  <style>\n");
    printf("    * { margin: 0; padding: 0; box-sizing: border-box; }\n");
    printf("    body { font-family: Arial, sans-serif; background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%); min-height: 100vh; display: flex; justify-content: center; align-items: center; }\n");
    printf("    .card { background: #fff; padding: 2.5rem; border-radius: 12px; box-shadow: 0 10px 40px rgba(0,0,0,0.2); width: 100%%; max-width: 400px; }\n");
    printf("    h1 { text-align: center; color: #333; margin-bottom: 1.5rem; }\n");
    printf("    .error { background: #ffeaea; color: #e74c3c; padding: 0.75rem; border-radius: 6px; margin-bottom: 1rem; text-align: center; font-size: 0.9rem; }\n");
    printf("    .success { background: #eaffea; color: #27ae60; padding: 0.75rem; border-radius: 6px; margin-bottom: 1rem; text-align: center; font-size: 0.9rem; }\n");
    printf("    .form-group { margin-bottom: 1rem; }\n");
    printf("    label { display: block; color: #555; margin-bottom: 0.3rem; font-size: 0.9rem; }\n");
    printf("    input { width: 100%%; padding: 0.7rem; border: 1px solid #ddd; border-radius: 6px; font-size: 1rem; transition: border 0.2s; }\n");
    printf("    input:focus { outline: none; border-color: #667eea; }\n");
    printf("    .btn { width: 100%%; padding: 0.75rem; background: #667eea; color: #fff; border: none; border-radius: 6px; font-size: 1rem; cursor: pointer; font-weight: bold; transition: background 0.2s; }\n");
    printf("    .btn:hover { background: #5a6fd6; }\n");
    printf("    .footer { text-align: center; margin-top: 1rem; color: #666; font-size: 0.9rem; }\n");
    printf("    .footer a { color: #667eea; text-decoration: none; }\n");
    printf("  </style>\n");
    printf("</head>\n");
    printf("<body>\n");
    printf("  <div class=\"card\">\n");
    printf("    <h1>🔑 用户登录</h1>\n");
    if (error != NULL && strlen(error) > 0) {
        printf("    <div class=\"error\">%s</div>\n", error);
    }
    if (registered != NULL && strlen(registered) > 0) {
        printf("    <div class=\"success\">注册成功！请使用新账号登录。</div>\n");
    }
    printf("    <form method=\"POST\" action=\"/cgi-bin/login.cgi\">\n");
    printf("      <div class=\"form-group\">\n");
    printf("        <label for=\"username\">用户名</label>\n");
    printf("        <input type=\"text\" id=\"username\" name=\"username\" required placeholder=\"请输入用户名\">\n");
    printf("      </div>\n");
    printf("      <div class=\"form-group\">\n");
    printf("        <label for=\"password\">密码</label>\n");
    printf("        <input type=\"password\" id=\"password\" name=\"password\" required placeholder=\"请输入密码\">\n");
    printf("      </div>\n");
    printf("      <button type=\"submit\" class=\"btn\">登 录</button>\n");
    printf("    </form>\n");
    printf("    <p class=\"footer\">还没有账号？<a href=\"/cgi-bin/register.cgi\">去注册</a></p>\n");
    printf("  </div>\n");
    printf("</body>\n");
    printf("</html>\n");
}

CGI_MAIN {
    char *method = getenv("REQUEST_METHOD");
    if (method == NULL) {
        print_error_page("服务器错误", "无法获取请求信息",
                         "/cgi-bin/index.cgi", "返回首页");
        return 0;
    }

    /* 检查是否来自注册成功后的重定向 */
    char *query_string = getenv("QUERY_STRING");

    if (strcmp(method, "GET") == 0) {
        int registered = (query_string != NULL && strstr(query_string, "registered") != NULL);
        show_login_form(NULL, registered ? "1" : NULL);
    }
    else if (strcmp(method, "POST") == 0) {
        /*
         * 手动解析 POST body（与 register.c 相同的过程）
         *
         * 对比说明：在 C/CGI 中，每增加一个接口就要重复这段 ~15 行的
         * body 读取和解析代码。这是过程式范式在 HTTP 层面的"样板代码"问题，
         * 也是第 5.2.3 节"显式 vs 隐式约定"对比的核心素材。
         */
        char *content_length_str = getenv("CONTENT_LENGTH");
        if (content_length_str == NULL) {
            show_login_form("请求数据为空", NULL);
            return 0;
        }
        int content_length = atoi(content_length_str);
        if (content_length <= 0 || content_length > 4096) {
            show_login_form("请求数据异常", NULL);
            return 0;
        }

        char body[2048] = {0};
        for (int i = 0; i < content_length && i < 2047; i++)
            body[i] = (char)getchar();

        char decoded[2048] = {0};
        url_decode(body, decoded);

        char username[64] = {0}, password[64] = {0};
        char dummy_confirm[64] = {0}, dummy_email[128] = {0};
        parse_post_body(decoded, username, password, dummy_confirm, dummy_email);

        /* 加载用户数据 */
        User users[MAX_USERS];
        int user_count = 0;
        load_users(users, &user_count);

        /*
         * 安全最佳实践（论文第 3.1.2 节 + OWASP 推荐）：
         * 无论用户名是否存在，都返回相同的错误信息。
         * 这防止了攻击者通过错误信息的差异枚举系统中的有效用户名。
         */
        User *user = find_user_by_username(users, user_count, username);
        if (user == NULL) {
            show_login_form("用户名或密码错误", NULL);
            return 0;
        }

        /* 验证密码 */
        if (!verify_password(password, user->salt, user->password_hash)) {
            show_login_form("用户名或密码错误", NULL);
            return 0;
        }

        /*
         * 登录成功 — 创建 Session
         *
         * 对比说明（论文第 2.1.2 节）：
         * C/CGI 需要手动生成 session_id、手动拼接 Set-Cookie 头、
         * 手动管理 session 存储（内存静态数组）。
         *
         * Spring Boot: session.setAttribute("user", user)
         * Flask: session['user_id'] = user.id
         * → 框架自动完成 ID 生成、Cookie 设置、数据序列化。
         */
        Session *session = create_session(user->id, user->username);
        if (session == NULL) {
            show_login_form("服务器繁忙，请稍后重试", NULL);
            return 0;
        }

        /* 手动输出 Set-Cookie 头 + 302 重定向 */
        printf("Content-Type: text/html; charset=utf-8\r\n");
        print_set_cookie("session_id", session->session_id, "/", SESSION_TIMEOUT);
        printf("Status: 302 Found\r\n");
        printf("Location: /cgi-bin/profile.cgi\r\n\r\n");
        printf("<!DOCTYPE html><html><body><p>登录成功，正在跳转...</p></body></html>\n");
    }
    else {
        print_error_page("方法不允许", "仅支持 GET 和 POST 请求",
                         "/cgi-bin/index.cgi", "返回首页");
    }

    return 0;
}
