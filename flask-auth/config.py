"""
config.py — 应用配置类

对应论文：第 4.4.2 节 项目结构

说明：Flask 推荐使用 Python 类来组织不同环境的配置。
      SQLite 文件存储在 instance/ 目录下（Flask 自动管理），
      相比 H2 内存数据库，SQLite 数据在应用重启后仍然保留。
"""

import os

BASE_DIR = os.path.abspath(os.path.dirname(__file__))


class Config:
    """基础配置"""

    # Flask 密钥 — 用于 Session 签名（生产环境必须使用强随机值）
    SECRET_KEY = os.environ.get('SECRET_KEY', 'dev-secret-key-change-in-production')

    # SQLite 数据库路径（instance/ 目录为 Flask 默认实例文件夹）
    SQLALCHEMY_DATABASE_URI = os.environ.get(
        'DATABASE_URL',
        'sqlite:///' + os.path.join(BASE_DIR, 'instance', 'users.db')
    )
    SQLALCHEMY_TRACK_MODIFICATIONS = False

    # Session 配置：浏览器关闭时过期 + 30 分钟服务端超时
    SESSION_COOKIE_HTTPONLY = True
    PERMANENT_SESSION_LIFETIME = 1800  # 30 分钟（秒）
