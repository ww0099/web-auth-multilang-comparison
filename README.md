# 多语言视角下的Web应用实现与对比 —— 以用户认证模块为例

> 项目配套代码仓库：使用四种技术栈实现同一用户认证模块（注册/登录/个人中心），从开发效率、代码复杂度、架构设计、编程范式四个维度进行横向对比。

## 项目概述

本项目旨在通过"同功能异构实现"的方式，以 Web 应用中最典型的**用户认证模块**（注册 + 登录 + 个人中心 + 退出）为统一功能基线，分别使用以下四种技术栈完成独立可运行的 Web 应用：

| 版本 | 技术栈 | 编程范式 | 核心特点 |
|------|--------|----------|----------|
| `cgi-auth` | C语言 + Apache CGI | 过程式 | 手写 HTTP 解析、CSV 文件存储、SHA-256 加盐 |
| `java-socket-auth` | Java SE + Socket | 面向对象 | 自建 HTTP 服务器、JSON 文件存储、多线程处理 |
| `spring-boot-auth` | Spring Boot + Thymeleaf | 框架化 | IoC/DI、JPA/H2、Spring Security、BCrypt |
| `flask-auth` | Python Flask + Jinja2 | 动态脚本 | 装饰器路由、SQLAlchemy/SQLite、Flask-Login |

## 目录结构

```
web-auth-multilang-comparison/
├── cgi-auth/                    # 版本一：C/CGI 过程式实现
│   ├── cgi-bin/                 # CGI 可执行程序（.c → .cgi）
│   │   ├── index.c
│   │   ├── register.c
│   │   ├── login.c
│   │   ├── profile.c
│   │   ├── logout.c
│   │   ├── auth.h               # 公共头文件（数据结构 + 函数原型）
│   │   └── auth.c               # 公共实现（用户读写 + 密码哈希 + 会话管理）
│   └── templates/               # HTML 模板片段
│
├── java-socket-auth/            # 版本二：Java SE Socket 面向对象实现
│   └── src/
│       ├── server/               # 服务器主类 + 线程池
│       ├── http/                 # HTTP 请求/响应解析与封装
│       ├── route/                # URL 路由注册与分发
│       ├── controller/           # 控制器（AuthController, PageController）
│       ├── service/              # 业务逻辑（UserService）
│       ├── model/                # 数据模型（User POJO）
│       ├── util/                 # 工具类（密码加密、会话管理、JSON 读写）
│       └── data/                 # 持久化数据文件（users.json）
│
├── spring-boot-auth/            # 版本三：Spring Boot 框架化实现
│   └── src/main/
│       ├── java/com/example/demo/
│       │   ├── config/           # Spring Security 配置
│       │   ├── controller/       # 控制器（AuthController）
│       │   ├── service/          # 业务接口 + impl 实现
│       │   ├── repository/       # JPA Repository 接口
│       │   ├── entity/           # JPA 实体类（User）
│       │   └── dto/              # 数据传输对象（RegisterRequest, LoginRequest）
│       └── resources/
│           ├── static/css/       # 静态样式
│           └── templates/        # Thymeleaf 模板（login, register, profile）
│
├── flask-auth/                  # 版本四：Python Flask 动态脚本实现
│   ├── routes/                   # Blueprint 路由（auth.py, profile.py）
│   ├── templates/                # Jinja2 模板（base, home, login, register, profile）
│   ├── static/                   # 静态资源（style.css）
│   └── instance/                 # SQLite 数据库文件（自动生成）
│
├── docs/                        # 论文相关参考文档
├── scripts/                     # 辅助脚本（统计、对比等）
└── README.md                    # 本文件
```

## 对比维度

四个版本在统一功能基线之上，从以下维度进行对比：

1. **开发效率**：代码行数（CLOC）、开发时间、依赖学习成本
2. **代码复杂度**：核心功能代码并排对比、圈复杂度、类型系统差异
3. **架构设计**：分层清晰度、关注分离、可维护性与可扩展性
4. **编程范式**：过程式→面向对象→框架化→动态脚本的演进路径

## 各版本技术要点

| 维度 | C/CGI | Java SE | Spring Boot | Flask |
|------|-------|---------|-------------|-------|
| Web服务器 | Apache 2.4 | 自建 ServerSocket | 内嵌 Tomcat | Werkzeug (开发) |
| HTTP处理 | 环境变量 + stdin/stdout | 手动解析字节流 | DispatcherServlet | @app.route 装饰器 |
| 数据存储 | CSV 文本文件 | JSON 文件 | JPA + H2 内存库 | SQLAlchemy + SQLite |
| 密码加密 | SHA-256 + 盐值 | SHA-256 + 盐值 | BCrypt (Spring Security) | BCrypt (Flask-Bcrypt) |
| 会话管理 | 手动 Session ID + Cookie 头 | ConcurrentHashMap + 手动 Cookie | HttpSession 自动 | flask.session 字典 |
| 前端模板 | 手动 printf HTML | 字符串拼接 | Thymeleaf | Jinja2 |

## 许可

本项目为学术研究配套代码，仅供学习参考。

## 论文状态

A corresponding English manuscript is under submission. The manuscript source and compiled files are kept private until editorial acceptance. The build tooling for the manuscript is under `manuscript/`.
