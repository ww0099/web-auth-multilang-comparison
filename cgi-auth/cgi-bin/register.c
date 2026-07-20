/*
 * register.c — 用户注册 CGI 程序
 *
 * 对应论文：代码清单 4-2（第 4.1.2 节） + 第 3.1.1 节注册功能规范
 * URL: GET /register → 显示注册表单
 *      POST /register → 处理注册逻辑
 *
 * 注册流程（论文第 3.1.1 节规定的 7 步）：
 *   (1) 展示注册表单（GET）
 *   (2) 接收 POST 表单数据
 *   (3) 服务器端格式验证（即使前端已验证，服务器必须再次验证）
 *   (4) 检查用户名唯一性
 *   (5) 密码两次输入一致性检查
 *   (6) 密码加盐哈希后存储
 *   (7) 返回成功页 → 引导去登录（不自动登录，避免干扰会话层对比）
 */

#include "auth.h"
#include <ctype.h>
#include <string.h>

/* 输出注册表单 HTML 页面（GET 请求） */
static void show_register_form(const char *error) {
    print_content_type_html();
    printf("<!DOCTYPE html>\n");
    printf("<html lang=\"zh-CN\">\n");
    printf("<head>\n");
    printf("  <meta charset=\"UTF-8\">\n");
    printf("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
    printf("  <title>用户注册</title>\n");
    printf("  <style>\n");
    printf("    * { margin: 0; padding: 0; box-sizing: border-box; }\n");
    printf("    body { font-family: Arial, sans-serif; background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%); min-height: 100vh; display: flex; justify-content: center; align-items: center; }\n");
    printf("    .card { background: #fff; padding: 2.5rem; border-radius: 12px; box-shadow: 0 10px 40px rgba(0,0,0,0.2); width: 100%%; max-width: 420px; }\n");
    printf("    h1 { text-align: center; color: #333; margin-bottom: 1.5rem; }\n");
    printf("    .error { background: #ffeaea; color: #e74c3c; padding: 0.75rem; border-radius: 6px; margin-bottom: 1rem; text-align: center; font-size: 0.9rem; }\n");
    printf("    .form-group { margin-bottom: 1rem; }\n");
    printf("    label { display: block; color: #555; margin-bottom: 0.3rem; font-size: 0.9rem; }\n");
    printf("    input { width: 100%%; padding: 0.7rem; border: 1px solid #ddd; border-radius: 6px; font-size: 1rem; transition: border 0.2s; }\n");
    printf("    input:focus { outline: none; border-color: #667eea; }\n");
    printf("    .hint { font-size: 0.75rem; color: #999; margin-top: 0.15rem; }\n");
    printf("    .btn { width: 100%%; padding: 0.75rem; background: #667eea; color: #fff; border: none; border-radius: 6px; font-size: 1rem; cursor: pointer; font-weight: bold; transition: background 0.2s; }\n");
    printf("    .btn:hover { background: #5a6fd6; }\n");
    printf("    .footer { text-align: center; margin-top: 1rem; color: #666; font-size: 0.9rem; }\n");
    printf("    .footer a { color: #667eea; text-decoration: none; }\n");
    printf("  </style>\n");
    printf("  <script>\n");
    printf("    // 前端实时密码强度检测（论文第 3.1.1 节规定）\n");
    printf("    function checkStrength(pw) {\n");
    printf("      var el = document.getElementById('pw-strength');\n");
    printf("      var hasLetter = /[a-zA-Z]/.test(pw);\n");
    printf("      var hasDigit = /[0-9]/.test(pw);\n");
    printf("      var len = pw.length;\n");
    printf("      if (hasLetter && hasDigit && len >= 8) {\n");
    printf("        el.innerHTML = '强'; el.style.color = '#27ae60';\n");
    printf("      } else if (hasLetter && hasDigit) {\n");
    printf("        el.innerHTML = '中'; el.style.color = '#f39c12';\n");
    printf("      } else {\n");
    printf("        el.innerHTML = '弱'; el.style.color = '#e74c3c';\n");
    printf("      }\n");
    printf("    }\n");
    printf("    function checkMatch() {\n");
    printf("      var pw = document.getElementById('password').value;\n");
    printf("      var cf = document.getElementById('confirm_password').value;\n");
    printf("      var el = document.getElementById('match-hint');\n");
    printf("      if (cf.length === 0) { el.innerHTML = ''; }\n");
    printf("      else if (pw === cf) { el.innerHTML = '✓ 密码一致'; el.style.color = '#27ae60'; }\n");
    printf("      else { el.innerHTML = '✗ 密码不一致'; el.style.color = '#e74c3c'; }\n");
    printf("    }\n");
    printf("  </script>\n");
    printf("</head>\n");
    printf("<body>\n");
    printf("  <div class=\"card\">\n");
    printf("    <h1>📝 用户注册</h1>\n");
    if (error != NULL && strlen(error) > 0) {
        printf("    <div class=\"error\">%s</div>\n", error);
    }
    printf("    <form method=\"POST\" action=\"/cgi-bin/register.cgi\">\n");
    printf("      <div class=\"form-group\">\n");
    printf("        <label for=\"username\">用户名</label>\n");
    printf("        <input type=\"text\" id=\"username\" name=\"username\" required minlength=\"4\" maxlength=\"20\" pattern=\"[a-zA-Z0-9_]{4,20}\" placeholder=\"4-20位字母、数字或下划线\">\n");
    printf("        <p class=\"hint\">支持英文字母、数字、下划线</p>\n");
    printf("      </div>\n");
    printf("      <div class=\"form-group\">\n");
    printf("        <label for=\"password\">密码</label>\n");
    printf("        <input type=\"password\" id=\"password\" name=\"password\" required minlength=\"6\" maxlength=\"20\" placeholder=\"6-20位，需含字母和数字\" onkeyup=\"checkStrength(this.value)\">\n");
    printf("        <p class=\"hint\">密码强度：<span id=\"pw-strength\"></span>（至少包含一个字母和一个数字）</p>\n");
    printf("      </div>\n");
    printf("      <div class=\"form-group\">\n");
    printf("        <label for=\"confirm_password\">确认密码</label>\n");
    printf("        <input type=\"password\" id=\"confirm_password\" name=\"confirm_password\" required minlength=\"6\" maxlength=\"20\" placeholder=\"请再次输入密码\" onkeyup=\"checkMatch()\">\n");
    printf("        <p class=\"hint\" id=\"match-hint\"></p>\n");
    printf("      </div>\n");
    printf("      <div class=\"form-group\">\n");
    printf("        <label for=\"email\">邮箱（选填）</label>\n");
    printf("        <input type=\"email\" id=\"email\" name=\"email\" placeholder=\"example@mail.com\">\n");
    printf("      </div>\n");
    printf("      <button type=\"submit\" class=\"btn\">注 册</button>\n");
    printf("    </form>\n");
    printf("    <p class=\"footer\">已有账号？<a href=\"/cgi-bin/login.cgi\">去登录</a></p>\n");
    printf("  </div>\n");
    printf("</body>\n");
    printf("</html>\n");
}

/* 检查用户名是否合法 */
static int is_valid_username(const char *username) {
    size_t len = strlen(username);
    if (len < 4 || len > 20) return 0;
    for (size_t i = 0; i < len; i++) {
        char c = username[i];
        if (!isalnum(c) && c != '_') return 0;
    }
    return 1;
}

/* 检查密码是否合法：6-20 位，至少一个字母和一个数字 */
static int is_valid_password(const char *password) {
    size_t len = strlen(password);
    if (len < 6 || len > 20) return 0;
    int has_letter = 0, has_digit = 0;
    for (size_t i = 0; i < len; i++) {
        if (isalpha(password[i])) has_letter = 1;
        if (isdigit(password[i])) has_digit = 1;
    }
    return has_letter && has_digit;
}

CGI_MAIN {
    /*
     * 第一步：从环境变量获取 HTTP 请求方法
     *
     * 对比说明（论文第 2.2.1 节）：
     * C/CGI 必须通过 getenv("REQUEST_METHOD") 获取 HTTP 方法，
     * 而 Spring Boot 只需 @GetMapping/@PostMapping 注解。
     * 这里暴露了 HTTP 协议的底层细节。
     */
    char *method = getenv("REQUEST_METHOD");
    if (method == NULL) {
        print_error_page("服务器错误", "无法获取请求信息",
                         "/cgi-bin/index.cgi", "返回首页");
        return 0;
    }

    if (strcmp(method, "GET") == 0) {
        /* GET 请求 — 显示注册表单 */
        show_register_form(NULL);
    }
    else if (strcmp(method, "POST") == 0) {
        /*
         * 第二步：从环境变量获取请求体长度
         *
         * 对比说明：C/CGI 需要手动读取 CONTENT_LENGTH 和从 stdin 读取 body，
         * Java SE 需手动解析 InputStream，Spring Boot @ModelAttribute 自动绑定，
         * Flask request.form 自动解析。
         */
        char *content_length_str = getenv("CONTENT_LENGTH");
        if (content_length_str == NULL) {
            show_register_form("请求数据为空");
            return 0;
        }
        int content_length = atoi(content_length_str);
        if (content_length <= 0 || content_length > 4096) {
            show_register_form("请求数据异常");
            return 0;
        }

        /*
         * 第三步：从 stdin 逐字节读取 POST 请求体
         */
        char body[2048] = {0};
        for (int i = 0; i < content_length && i < 2047; i++) {
            body[i] = (char)getchar();
        }
        body[content_length < 2047 ? content_length : 2047] = '\0';

        /*
         * 第四步：手动解析 URL 编码的表单数据
         *
         * 对比说明（论文第 4.1.3 节关键反思一）：
         * 这里 url_decode + 按 &/= 分割的手工操作，在 Spring Boot 中只需
         * @ModelAttribute RegisterRequest 一行注解，在 Flask 中只需
         * request.form['username'] 一行取值。
         * 从这 ~20 行的"基础设施代码"到框架自动化的跨越，
         * 是本文"开发效率"对比维度的核心素材。
         */
        char decoded_body[2048] = {0};
        url_decode(body, decoded_body);

        char username[64] = {0}, password[64] = {0};
        char confirm[64] = {0}, email[128] = {0};
        parse_post_body(decoded_body, username, password, confirm, email);

        /*
         * 第五步：服务器端验证
         *
         * 论文第 3.1.1 节强调：即使前端已验证，服务器端必须再次验证 —
         * 因为攻击者可以绕过前端直接发送 HTTP 请求。
         */
        /* 用户名验证 */
        if (!is_valid_username(username)) {
            show_register_form("用户名需为4-20位字母、数字或下划线");
            return 0;
        }

        /* 密码验证 */
        if (!is_valid_password(password)) {
            show_register_form("密码需为6-20位，且包含至少一个字母和一个数字");
            return 0;
        }

        /* 确认密码一致性 */
        if (strcmp(password, confirm) != 0) {
            show_register_form("两次输入的密码不一致");
            return 0;
        }

        /*
         * 第六步：检查用户名唯一性
         */
        User users[MAX_USERS];
        int user_count = 0;
        load_users(users, &user_count);
        if (find_user_by_username(users, user_count, username) != NULL) {
            show_register_form("该用户名已被注册，请更换");
            return 0;
        }

        /*
         * 第七步：生成盐值 → 密码哈希 → 创建用户 → 写入 CSV
         */
        User new_user;
        memset(&new_user, 0, sizeof(User));
        new_user.id = user_count + 1;
        strncpy(new_user.username, username, MAX_USERNAME_LEN - 1);

        char salt[SALT_LEN];
        generate_salt(salt);
        strncpy(new_user.salt, salt, SALT_LEN - 1);

        char hash[HASH_LEN];
        hash_password(password, salt, hash);
        strncpy(new_user.password_hash, hash, HASH_LEN - 1);

        strncpy(new_user.email, strlen(email) > 0 ? email : "",
                MAX_EMAIL_LEN - 1);
        get_current_time_str(new_user.created_at, sizeof(new_user.created_at));

        if (save_user(&new_user) != 0) {
            show_register_form("注册失败，请稍后重试");
            return 0;
        }

        /*
         * 第八步：返回注册成功页面
         *
         * 设计决策（论文第 3.1.1 节）：注册成功后不自动登录，
         * 而是重定向到登录页让用户手动登录。
         * 这样可以排除"自动登录"对会话层对比的干扰。
         */
        print_content_type_html();
        printf("<!DOCTYPE html>\n");
        printf("<html lang=\"zh-CN\">\n");
        printf("<head>\n");
        printf("  <meta charset=\"UTF-8\">\n");
        printf("  <meta http-equiv=\"refresh\" content=\"3;url=/cgi-bin/login.cgi\">\n");
        printf("  <title>注册成功</title>\n");
        printf("  <style>\n");
        printf("    body { font-family: Arial, sans-serif; display: flex; justify-content: center; align-items: center; min-height: 100vh; margin: 0; background: #f5f5f5; }\n");
        printf("    .card { background: #fff; padding: 2.5rem 3rem; border-radius: 12px; box-shadow: 0 4px 20px rgba(0,0,0,0.1); text-align: center; max-width: 420px; }\n");
        printf("    .success { color: #27ae60; font-size: 3rem; margin-bottom: 1rem; }\n");
        printf("    h1 { color: #333; margin-bottom: 0.5rem; }\n");
        printf("    p { color: #666; margin-bottom: 1.5rem; }\n");
        printf("    a { color: #667eea; text-decoration: none; font-weight: bold; }\n");
        printf("  </style>\n");
        printf("</head>\n");
        printf("<body>\n");
        printf("  <div class=\"card\">\n");
        printf("    <div class=\"success\">✓</div>\n");
        printf("    <h1>注册成功！</h1>\n");
        printf("    <p>3 秒后自动跳转至登录页...</p>\n");
        printf("    <p><a href=\"/cgi-bin/login.cgi\">立即去登录</a></p>\n");
        printf("  </div>\n");
        printf("</body>\n");
        printf("</html>\n");
    }
    else {
        print_error_page("方法不允许", "仅支持 GET 和 POST 请求",
                         "/cgi-bin/index.cgi", "返回首页");
    }

    return 0;
}
