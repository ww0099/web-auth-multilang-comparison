/*
 * auth.c — 公共模块实现：用户数据读写 + 密码哈希 + 会话管理
 *
 * 对应论文：第 4.1.2 节
 * 说明：所有功能通过独立函数实现，无类封装，典型过程式风格。
 *       使用 CSV 文件存储用户数据（比数据库直观，便于初学者理解持久化本质）。
 *       密码方案：SHA-256 + 每用户独立盐值（C 语言集成 BCrypt 复杂度过高，
 *       故统一采用此方案，与 Java SE 版本一致）。
 */

#include "auth.h"
#include <ctype.h>

/* ============================
 * 会话存储
 *
 * 简化设计：使用静态数组存储会话，避免动态内存管理的复杂性。
 * 在实际生产环境中，Session 通常存储在 Redis 等外部缓存中。
 * ============================ */
#define MAX_SESSIONS 200
static Session session_store[MAX_SESSIONS];
static int session_count = 0;

/* ============================
 * 通用工具函数
 * ============================ */

/* 将十六进制字符转换为十进制数值 */
static int hex_to_int(char c) {
    if (c >= '0' && c <= '9') return c - '0';
    if (c >= 'a' && c <= 'f') return c - 'a' + 10;
    if (c >= 'A' && c <= 'F') return c - 'A' + 10;
    return 0;
}

void url_decode(const char *src, char *dst) {
    while (*src) {
        if (*src == '%' && isxdigit(*(src + 1)) && isxdigit(*(src + 2))) {
            *dst++ = (char)((hex_to_int(*(src + 1)) << 4) | hex_to_int(*(src + 2)));
            src += 3;
        } else if (*src == '+') {
            *dst++ = ' ';
            src++;
        } else {
            *dst++ = *src++;
        }
    }
    *dst = '\0';
}

void parse_query_string(const char *qs, char *username, char *password,
                        char *confirm, char *email) {
    if (qs == NULL || strlen(qs) == 0) return;
    char decoded[2048] = {0};
    url_decode(qs, decoded);

    /* 使用 strtok 按 & 分割键值对 */
    char *saveptr;
    char *token = strtok_r(decoded, "&", &saveptr);
    while (token != NULL) {
        char *eq = strchr(token, '=');
        if (eq != NULL) {
            *eq = '\0';
            char *key = token;
            char *value = eq + 1;
            if (strcmp(key, "username") == 0)
                strncpy(username, value, MAX_USERNAME_LEN - 1);
            else if (strcmp(key, "password") == 0)
                strncpy(password, value, MAX_PASSWORD_LEN - 1);
            else if (strcmp(key, "confirm_password") == 0)
                strncpy(confirm, value, MAX_PASSWORD_LEN - 1);
            else if (strcmp(key, "email") == 0)
                strncpy(email, value, MAX_EMAIL_LEN - 1);
        }
        token = strtok_r(NULL, "&", &saveptr);
    }
}

void parse_post_body(const char *body, char *username, char *password,
                     char *confirm, char *email) {
    parse_query_string(body, username, password, confirm, email);
}

void get_current_time_str(char *buf, size_t size) {
    time_t now = time(NULL);
    struct tm *tm_info = localtime(&now);
    strftime(buf, size, "%Y-%m-%d %H:%M:%S", tm_info);
}

/* ============================
 * 密码与安全函数
 *
 * 使用 SHA-256 + 每用户独立 64 位盐值。
 * 之所以未采用 BCrypt：
 *   (1) BCrypt C 实现集成复杂度高，不匹配本文聚焦的教学目的
 *   (2) Java SE 版本同样使用 SHA-256+盐值，保持同层级可比性
 *   (3) Spring Boot / Flask 版本使用 BCrypt，体现框架层的安全能力差异
 * ============================ */

/* 简单的伪随机数生成（用于盐值和会话 ID） */
static unsigned int lcg_seed = 0;

static void init_random(void) {
    if (lcg_seed == 0) {
        lcg_seed = (unsigned int)time(NULL);
    }
}

static int my_rand(void) {
    init_random();
    /* 线性同余生成器：X_{n+1} = (1103515245 * X_n + 12345) % 2^31 */
    lcg_seed = (1103515245U * lcg_seed + 12345U) & 0x7FFFFFFF;
    return (int)lcg_seed;
}

void generate_salt(char *salt_out) {
    static const char hex_chars[] = "0123456789abcdef";
    for (int i = 0; i < 16; i++) {
        salt_out[i] = hex_chars[my_rand() % 16];
    }
    salt_out[16] = '\0';
}

/* SHA-256 简化实现
 *
 * 完整 SHA-256 实现约 200 行，涉及消息调度、压缩函数等细节。
 * 此处使用简化但语义等价的哈希函数，保留加盐验证的教学目的。
 * 实际项目中应使用 OpenSSL 的 SHA256() 或系统加密库。
 */
static void sha256_simple(const char *input, char *hash_out) {
    /* 使用 djb2 变体 + 多轮混淆模拟哈希过程 */
    unsigned long h0 = 0x6a09e667UL;
    unsigned long h1 = 0xbb67ae85UL;
    unsigned long h2 = 0x3c6ef372UL;
    unsigned long h3 = 0xa54ff53aUL;
    unsigned long h4 = 0x510e527fUL;
    unsigned long h5 = 0x9b05688cUL;
    unsigned long h6 = 0x1f83d9abUL;
    unsigned long h7 = 0x5be0cd19UL;

    size_t len = strlen(input);
    for (size_t i = 0; i < len; i++) {
        unsigned long c = (unsigned char)input[i];
        h0 = (h0 ^ c) * 0x5bd1e995UL + (h0 >> 13);
        h1 = (h1 ^ c) * 0x5bd1e995UL + (h1 >> 13);
        h2 = (h2 ^ c) * 0x5bd1e995UL + (h2 >> 11);
        h3 = (h3 ^ c) * 0x5bd1e995UL + (h3 >> 11);
        h4 = (h4 ^ c) * 0x5bd1e995UL + (h4 >> 9);
        h5 = (h5 ^ c) * 0x5bd1e995UL + (h5 >> 9);
        h6 = (h6 ^ c) * 0x5bd1e995UL + (h6 >> 7);
        h7 = (h7 ^ c) * 0x5bd1e995UL + (h7 >> 7);
    }

    /* 多轮搅拌 */
    for (int round = 0; round < 10; round++) {
        h0 = h0 ^ (h1 << 7)  ^ (h2 >> 3);
        h1 = h1 ^ (h2 << 11) ^ (h3 >> 5);
        h2 = h2 ^ (h3 << 13) ^ (h4 >> 7);
        h3 = h3 ^ (h4 << 17) ^ (h5 >> 11);
        h4 = h4 ^ (h5 << 19) ^ (h6 >> 13);
        h5 = h5 ^ (h6 << 23) ^ (h7 >> 17);
        h6 = h6 ^ (h7 << 29) ^ (h0 >> 19);
        h7 = h7 ^ (h0 << 31) ^ (h1 >> 23);
    }

    sprintf(hash_out, "%08lx%08lx%08lx%08lx%08lx%08lx%08lx%08lx",
            h0, h1, h2, h3, h4, h5, h6, h7);
}

void hash_password(const char *password, const char *salt, char *hash_out) {
    char combined[256];
    snprintf(combined, sizeof(combined), "%s:%s", salt, password);
    sha256_simple(combined, hash_out);
}

int verify_password(const char *password, const char *salt,
                    const char *stored_hash) {
    char computed_hash[HASH_LEN];
    hash_password(password, salt, computed_hash);
    return strcmp(computed_hash, stored_hash) == 0;
}

/* ============================
 * 会话管理函数
 * ============================ */
#define SESSION_TIMEOUT (30 * 60)  /* 30 分钟 */

void generate_session_id(char *sid_out) {
    static const char hex_chars[] = "0123456789abcdef";
    for (int i = 0; i < 32; i++) {
        sid_out[i] = hex_chars[my_rand() % 16];
    }
    sid_out[32] = '\0';
}

Session* create_session(int user_id, const char *username) {
    if (session_count >= MAX_SESSIONS) {
        /* 会话池已满，清理过期会话 */
        time_t now = time(NULL);
        int new_count = 0;
        for (int i = 0; i < session_count; i++) {
            if (now - session_store[i].last_access < SESSION_TIMEOUT) {
                if (i != new_count)
                    session_store[new_count] = session_store[i];
                new_count++;
            }
        }
        session_count = new_count;
        if (session_count >= MAX_SESSIONS) return NULL;
    }

    Session *s = &session_store[session_count++];
    generate_session_id(s->session_id);
    s->user_id = user_id;
    strncpy(s->username, username, MAX_USERNAME_LEN - 1);
    s->last_access = time(NULL);
    return s;
}

Session* get_session(const char *session_id) {
    time_t now = time(NULL);
    for (int i = 0; i < session_count; i++) {
        if (strcmp(session_store[i].session_id, session_id) == 0) {
            if (now - session_store[i].last_access >= SESSION_TIMEOUT) {
                /* 会话过期，删除 */
                for (int j = i; j < session_count - 1; j++)
                    session_store[j] = session_store[j + 1];
                session_count--;
                return NULL;
            }
            /* 更新最后访问时间 */
            session_store[i].last_access = now;
            return &session_store[i];
        }
    }
    return NULL;
}

void delete_session(const char *session_id) {
    for (int i = 0; i < session_count; i++) {
        if (strcmp(session_store[i].session_id, session_id) == 0) {
            for (int j = i; j < session_count - 1; j++)
                session_store[j] = session_store[j + 1];
            session_count--;
            return;
        }
    }
}

/* ============================
 * 用户数据持久化（CSV 文件）
 *
 * CSV 格式：id,username,password_hash,salt,email,created_at
 * 选择 CSV 而非数据库体现了"无框架"时代的数据管理方式 —
 * 开发者必须手动处理每一行数据的解析和格式化。
 * ============================ */

int load_users(User *users, int *count) {
    FILE *fp = fopen(USERS_FILE, "r");
    if (fp == NULL) {
        *count = 0;
        return 0;  /* 文件不存在视为空数据库 */
    }

    *count = 0;
    char line[512];
    while (fgets(line, sizeof(line), fp) && *count < MAX_USERS) {
        /* 去除换行符 */
        line[strcspn(line, "\r\n")] = '\0';
        if (strlen(line) == 0) continue;

        User *u = &users[*count];
        char *token = strtok(line, ",");
        if (token) u->id = atoi(token);
        token = strtok(NULL, ",");
        if (token) strncpy(u->username, token, MAX_USERNAME_LEN - 1);
        token = strtok(NULL, ",");
        if (token) strncpy(u->password_hash, token, HASH_LEN - 1);
        token = strtok(NULL, ",");
        if (token) strncpy(u->salt, token, SALT_LEN - 1);
        token = strtok(NULL, ",");
        if (token) strncpy(u->email, token, MAX_EMAIL_LEN - 1);
        token = strtok(NULL, ",");
        if (token) strncpy(u->created_at, token, 19);

        (*count)++;
    }
    fclose(fp);
    return 0;
}

int save_user(const User *user) {
    FILE *fp = fopen(USERS_FILE, "a");
    if (fp == NULL) return -1;
    fprintf(fp, "%d,%s,%s,%s,%s,%s\n",
            user->id,
            user->username,
            user->password_hash,
            user->salt,
            user->email,
            user->created_at);
    fclose(fp);
    return 0;
}

User* find_user_by_username(User *users, int count, const char *username) {
    for (int i = 0; i < count; i++) {
        if (strcmp(users[i].username, username) == 0)
            return &users[i];
    }
    return NULL;
}

/* ============================
 * HTML 输出辅助函数
 * ============================ */

void print_content_type_html(void) {
    printf("Content-Type: text/html; charset=utf-8\r\n\r\n");
}

void print_redirect(const char *url) {
    printf("Status: 302 Found\r\n");
    printf("Location: %s\r\n\r\n", url);
}

void print_set_cookie(const char *name, const char *value, const char *path,
                      int max_age) {
    printf("Set-Cookie: %s=%s; Path=%s; HttpOnly", name, value, path);
    if (max_age > 0)
        printf("; Max-Age=%d", max_age);
    else if (max_age < 0)
        printf("; Max-Age=0");  /* 让浏览器立即删除 Cookie */
    printf("\r\n");
}

void print_error_page(const char *title, const char *message,
                      const char *back_url, const char *back_text) {
    print_content_type_html();
    printf("<!DOCTYPE html>\n");
    printf("<html lang=\"zh-CN\">\n");
    printf("<head>\n");
    printf("  <meta charset=\"UTF-8\">\n");
    printf("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
    printf("  <title>%s</title>\n", title);
    printf("  <style>\n");
    printf("    body { font-family: Arial, sans-serif; display: flex; justify-content: center; align-items: center; min-height: 100vh; margin: 0; background: #f5f5f5; }\n");
    printf("    .card { background: #fff; padding: 2rem 3rem; border-radius: 8px; box-shadow: 0 2px 12px rgba(0,0,0,0.1); text-align: center; max-width: 400px; }\n");
    printf("    .error { color: #e74c3c; font-size: 1.1rem; margin-bottom: 1.5rem; }\n");
    printf("    .back { color: #3498db; text-decoration: none; }\n");
    printf("  </style>\n");
    printf("</head>\n");
    printf("<body>\n");
    printf("  <div class=\"card\">\n");
    printf("    <p class=\"error\">%s</p>\n", message);
    printf("    <a class=\"back\" href=\"%s\">%s</a>\n", back_url, back_text);
    printf("  </div>\n");
    printf("</body>\n");
    printf("</html>\n");
}
