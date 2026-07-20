/*
 * profile.c — 个人中心 CGI 程序
 *
 * 对应论文：第 3.1.3 节 个人中心展示功能规范
 * URL: GET /profile
 * 功能：展示已登录用户的个人信息（用户名、注册时间、邮箱）
 *       未登录用户被重定向至登录页
 *
 * 访问控制逻辑（论文第 3.1.3 节）：
 *   - 检查 Cookie 中的 session_id
 *   - 验证 session 有效性
 *   - 有效 → 展示用户信息卡片
 *   - 无效/过期 → 302 重定向到 /login?redirect=/profile
 */

#include "auth.h"
#include <string.h>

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

CGI_MAIN {
    /* 提取会话 Cookie */
    char *cookie_header = getenv("HTTP_COOKIE");
    char session_id[SESSION_ID_LEN] = {0};
    get_cookie_value(cookie_header, "session_id", session_id, sizeof(session_id));

    if (strlen(session_id) == 0) {
        /* 无会话 Cookie — 重定向到登录页 */
        printf("Status: 302 Found\r\n");
        printf("Location: /cgi-bin/login.cgi?redirect=/cgi-bin/profile.cgi\r\n\r\n");
        return 0;
    }

    Session *session = get_session(session_id);
    if (session == NULL) {
        /* 会话无效或已过期 — 删除 Cookie 并重定向 */
        printf("Content-Type: text/html; charset=utf-8\r\n");
        print_set_cookie("session_id", "", "/", -1);
        printf("Status: 302 Found\r\n");
        printf("Location: /cgi-bin/login.cgi?redirect=/cgi-bin/profile.cgi\r\n\r\n");
        return 0;
    }

    /* 加载用户数据以获取完整信息 */
    User users[MAX_USERS];
    int user_count = 0;
    load_users(users, &user_count);
    User *user = find_user_by_username(users, user_count, session->username);

    print_content_type_html();
    printf("<!DOCTYPE html>\n");
    printf("<html lang=\"zh-CN\">\n");
    printf("<head>\n");
    printf("  <meta charset=\"UTF-8\">\n");
    printf("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
    printf("  <title>个人中心</title>\n");
    printf("  <style>\n");
    printf("    * { margin: 0; padding: 0; box-sizing: border-box; }\n");
    printf("    body { font-family: Arial, sans-serif; background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%); min-height: 100vh; display: flex; justify-content: center; align-items: center; }\n");
    printf("    .card { background: #fff; padding: 2.5rem; border-radius: 12px; box-shadow: 0 10px 40px rgba(0,0,0,0.2); width: 100%%; max-width: 450px; }\n");
    printf("    h1 { text-align: center; color: #333; margin-bottom: 1.5rem; }\n");
    printf("    .avatar { width: 80px; height: 80px; background: #667eea; border-radius: 50%%; margin: 0 auto 1.5rem; display: flex; align-items: center; justify-content: center; font-size: 2rem; color: #fff; }\n");
    printf("    .info { margin-bottom: 1.5rem; }\n");
    printf("    .info-item { display: flex; padding: 0.75rem 0; border-bottom: 1px solid #eee; }\n");
    printf("    .info-item:last-child { border-bottom: none; }\n");
    printf("    .info-label { color: #999; width: 80px; flex-shrink: 0; font-size: 0.9rem; }\n");
    printf("    .info-value { color: #333; font-weight: 500; }\n");
    printf("    .btn { display: block; width: 100%%; padding: 0.75rem; text-align: center; border-radius: 6px; text-decoration: none; font-weight: bold; font-size: 1rem; transition: all 0.2s; margin-bottom: 0.75rem; }\n");
    printf("    .btn-logout { background: #e74c3c; color: #fff; }\n");
    printf("    .btn-logout:hover { background: #c0392b; }\n");
    printf("    .btn-home { background: transparent; color: #667eea; border: 2px solid #667eea; }\n");
    printf("    .btn-home:hover { background: #667eea; color: #fff; }\n");
    printf("  </style>\n");
    printf("</head>\n");
    printf("<body>\n");
    printf("  <div class=\"card\">\n");
    printf("    <div class=\"avatar\">👤</div>\n");
    printf("    <h1>个人中心</h1>\n");
    printf("    <div class=\"info\">\n");
    printf("      <div class=\"info-item\">\n");
    printf("        <span class=\"info-label\">用户名</span>\n");
    printf("        <span class=\"info-value\">%s</span>\n", session->username);
    printf("      </div>\n");
    if (user != NULL) {
        printf("      <div class=\"info-item\">\n");
        printf("        <span class=\"info-label\">注册时间</span>\n");
        printf("        <span class=\"info-value\">%s</span>\n", user->created_at);
        printf("      </div>\n");
        printf("      <div class=\"info-item\">\n");
        printf("        <span class=\"info-label\">邮箱</span>\n");
        printf("        <span class=\"info-value\">%s</span>\n",
               strlen(user->email) > 0 ? user->email : "未填写");
        printf("      </div>\n");
    }
    printf("    </div>\n");
    printf("    <a href=\"/cgi-bin/logout.cgi\" class=\"btn btn-logout\">退出登录</a>\n");
    printf("    <a href=\"/cgi-bin/index.cgi\" class=\"btn btn-home\">返回首页</a>\n");
    printf("  </div>\n");
    printf("</body>\n");
    printf("</html>\n");

    return 0;
}
