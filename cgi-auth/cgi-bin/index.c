/*
 * index.c — 首页 CGI 程序
 *
 * 对应论文：第 3.1 节 功能基线
 * URL: GET /
 * 功能：显示系统首页，根据登录状态展示不同内容
 */

#include "auth.h"
#include <string.h>

/* 从 Cookie 中提取会话 ID */
static void get_cookie_value(const char *cookie_header, const char *name,
                             char *value, size_t size) {
    if (cookie_header == NULL) return;

    /* 在 Cookie 字符串中查找 "session_id=" */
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
    /* 检查登录状态 */
    char *cookie = getenv("HTTP_COOKIE");
    char session_id[SESSION_ID_LEN] = {0};
    get_cookie_value(cookie, "session_id", session_id, sizeof(session_id));

    int logged_in = 0;
    char username[MAX_USERNAME_LEN] = {0};
    Session *s = NULL;
    if (strlen(session_id) > 0) {
        s = get_session(session_id);
        if (s != NULL) {
            logged_in = 1;
            strncpy(username, s->username, MAX_USERNAME_LEN - 1);
        }
    }

    print_content_type_html();
    printf("<!DOCTYPE html>\n");
    printf("<html lang=\"zh-CN\">\n");
    printf("<head>\n");
    printf("  <meta charset=\"UTF-8\">\n");
    printf("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
    printf("  <title>用户认证系统</title>\n");
    printf("  <style>\n");
    printf("    * { margin: 0; padding: 0; box-sizing: border-box; }\n");
    printf("    body { font-family: Arial, sans-serif; background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%); min-height: 100vh; display: flex; justify-content: center; align-items: center; }\n");
    printf("    .container { background: #fff; padding: 3rem; border-radius: 12px; box-shadow: 0 10px 40px rgba(0,0,0,0.2); text-align: center; max-width: 500px; }\n");
    printf("    h1 { color: #333; margin-bottom: 1rem; font-size: 1.8rem; }\n");
    printf("    p { color: #666; margin-bottom: 2rem; line-height: 1.6; }\n");
    printf("    .nav { display: flex; gap: 1rem; justify-content: center; flex-wrap: wrap; }\n");
    printf("    .btn { display: inline-block; padding: 0.75rem 2rem; border-radius: 6px; text-decoration: none; font-weight: bold; transition: all 0.2s; }\n");
    printf("    .btn-primary { background: #667eea; color: #fff; }\n");
    printf("    .btn-primary:hover { background: #5a6fd6; }\n");
    printf("    .btn-outline { border: 2px solid #667eea; color: #667eea; }\n");
    printf("    .btn-outline:hover { background: #667eea; color: #fff; }\n");
    printf("    .welcome { color: #27ae60; font-size: 1.1rem; margin-bottom: 1.5rem; }\n");
    printf("  </style>\n");
    printf("</head>\n");
    printf("<body>\n");
    printf("  <div class=\"container\">\n");
    printf("    <h1>🔐 用户认证系统</h1>\n");
    printf("    <p>多语言视角下的 Web 应用实现与对比<br>—— 以用户认证模块为例</p>\n");

    if (logged_in) {
        printf("    <p class=\"welcome\">欢迎回来，%s！</p>\n", username);
        printf("    <div class=\"nav\">\n");
        printf("      <a class=\"btn btn-primary\" href=\"/cgi-bin/profile.cgi\">个人中心</a>\n");
        printf("      <a class=\"btn btn-outline\" href=\"/cgi-bin/logout.cgi\">退出登录</a>\n");
        printf("    </div>\n");
    } else {
        printf("    <div class=\"nav\">\n");
        printf("      <a class=\"btn btn-primary\" href=\"/cgi-bin/login.cgi\">登录</a>\n");
        printf("      <a class=\"btn btn-outline\" href=\"/cgi-bin/register.cgi\">注册</a>\n");
        printf("    </div>\n");
    }

    printf("  </div>\n");
    printf("</body>\n");
    printf("</html>\n");

    return 0;
}
