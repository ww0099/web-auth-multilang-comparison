/*
 * logout.c — 退出登录 CGI 程序
 *
 * 对应论文：第 3.1.3 节 退出登录功能规范
 * URL: GET /logout
 * 功能：销毁服务器端 Session → 清除客户端 Cookie → 重定向到首页
 *
 * 退出流程（论文第 3.1.3 节）：
 *   (1) 从 Cookie 提取 session_id
 *   (2) 在服务器端删除 Session 数据
 *   (3) 通过 Set-Cookie 让浏览器删除 Cookie（Max-Age=0）
 *   (4) 302 重定向到首页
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
    char *cookie_header = getenv("HTTP_COOKIE");
    char session_id[SESSION_ID_LEN] = {0};
    get_cookie_value(cookie_header, "session_id", session_id, sizeof(session_id));

    if (strlen(session_id) > 0) {
        /* 销毁服务器端 Session */
        delete_session(session_id);
    }

    /*
     * 清除客户端 Cookie
     *
     * 对比说明（论文第 2.1.2 节）：
     * C/CGI 需要手动输出 Set-Cookie 头并设置 Max-Age=0 来删除 Cookie。
     *
     * Spring Boot: session.invalidate() — 一句话完成
     * Flask: session.clear() — 一行代码完成
     *
     * 这里体现了"框架抽象层级"的差异：C 语言直接操作 HTTP 协议头，
     * 而框架将这些底层细节封装在方法调用背后。
     */
    printf("Content-Type: text/html; charset=utf-8\r\n");
    printf("Set-Cookie: session_id=; Path=/; HttpOnly; Max-Age=0\r\n");
    printf("Status: 302 Found\r\n");
    printf("Location: /cgi-bin/index.cgi\r\n\r\n");
    printf("<!DOCTYPE html><html><body><p>已退出，正在跳转...</p></body></html>\n");

    return 0;
}
