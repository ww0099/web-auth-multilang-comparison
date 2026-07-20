/*
 * auth.h — 公共头文件：数据结构定义 + 函数原型声明
 *
 * 对应论文：代码清单 4-1（第 4.1.2 节）
 * 说明：C/CGI 版本采用过程式编程范式，数据与操作分离。
 *       User 和 Session 结构体定义数据形态，
 *       全局函数声明定义操作集合，两者相互独立。
 */

#ifndef AUTH_H
#define AUTH_H

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>

/* ============================
 * 宏常量定义
 * ============================ */
#define MAX_USERS       100
#define MAX_USERNAME_LEN 21
#define MAX_PASSWORD_LEN 21
#define MAX_EMAIL_LEN   101
#define HASH_LEN         65       /* SHA-256 十六进制字符串长度 */
#define SALT_LEN         17       /* 64 位盐值，十六进制表示 */
#define SESSION_ID_LEN   33

#define USERS_FILE       "users.csv"

/* ============================
 * 用户实体 — 结构体（过程式范式的核心数据载体）
 * ============================ */
typedef struct {
    int id;
    char username[MAX_USERNAME_LEN];
    char password_hash[HASH_LEN];  /* 存储 SHA-256 哈希值，永不明文存储密码 */
    char salt[SALT_LEN];           /* 每用户独立盐值，防止彩虹表攻击 */
    char email[MAX_EMAIL_LEN];
    char created_at[20];           /* YYYY-MM-DD HH:MM:SS */
} User;

/* ============================
 * 会话实体
 * ============================ */
typedef struct {
    char session_id[SESSION_ID_LEN];
    int user_id;
    char username[MAX_USERNAME_LEN];
    time_t last_access;
} Session;

/* ============================
 * 通用工具函数
 * ============================ */

/* URL 解码：将 %20 还原为空格等 */
void url_decode(const char *src, char *dst);

/* 从查询字符串中解析 username 和 password 参数 */
void parse_query_string(const char *qs, char *username, char *password,
                        char *confirm, char *email);

/* 解析 POST body（application/x-www-form-urlencoded） */
void parse_post_body(const char *body, char *username, char *password,
                     char *confirm, char *email);

/* 获取当前时间字符串（YYYY-MM-DD HH:MM:SS） */
void get_current_time_str(char *buf, size_t size);

/* ============================
 * 密码与安全函数
 * ============================ */

/* 生成 64 位随机盐值（十六进制字符串） */
void generate_salt(char *salt_out);

/* 对密码加盐后进行 SHA-256 哈希 */
void hash_password(const char *password, const char *salt, char *hash_out);

/* 验证密码是否匹配存储的哈希值 */
int verify_password(const char *password, const char *salt,
                    const char *stored_hash);

/* ============================
 * 会话管理函数
 * ============================ */

/* 生成随机会话 ID */
void generate_session_id(char *sid_out);

/* 创建新会话并返回 */
Session* create_session(int user_id, const char *username);

/* 根据会话 ID 查找有效会话（含过期检查） */
Session* get_session(const char *session_id);

/* 删除会话（退出登录） */
void delete_session(const char *session_id);

/* ============================
 * 用户数据持久化函数
 * ============================ */

/* 从 CSV 文件加载所有用户到数组 */
int load_users(User *users, int *count);

/* 追加保存一个新用户到 CSV 文件 */
int save_user(const User *user);

/* 按用户名查找用户，返回指针或 NULL */
User* find_user_by_username(User *users, int count, const char *username);

/* ============================
 * HTML 输出辅助函数
 * ============================ */

/* 输出 HTTP 响应头 */
void print_content_type_html(void);

/* 输出重定向响应头 */
void print_redirect(const char *url);

/* 设置 Cookie（用于会话管理） */
void print_set_cookie(const char *name, const char *value, const char *path,
                      int max_age);

/* 输出错误页面 */
void print_error_page(const char *title, const char *message,
                      const char *back_url, const char *back_text);

/* ============================
 * CGI 主函数入口宏
 * ============================ */

/* 每个 CGI 程序的入口函数名必须是 cgiMain() */
#define CGI_MAIN int cgiMain(void)

#endif /* AUTH_H */
