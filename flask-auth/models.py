"""
models.py — 数据模型（SQLAlchemy ORM）

对应论文：代码清单 4-11（第 4.4.2 节）

核心机制：
  — class User(db.Model)：继承 SQLAlchemy 的 Model 基类，自动获得数据库映射能力
  — db.Column：定义字段类型和约束
  — 元类（metaclass）在类定义时自动注册字段到 SQLAlchemy 的映射表
  — 无需像 JPA 那样写 getter/setter（Python 的约定优先于配置）

对比说明（论文第 4.4.2 节）：
  — Spring Boot JPA User.java：~25 行 + getter/setter（约 15 行）
  — Flask SQLAlchemy User：~15 行，无需 getter/setter
  — 动态语言在 ORM 模型定义上的简洁性优势明显
"""

from flask_sqlalchemy import SQLAlchemy
from datetime import datetime, timezone

# SQLAlchemy 实例（在 app.py 中通过 init_app 初始化）
db = SQLAlchemy()


class User(db.Model):
    """用户模型"""
    __tablename__ = 'users'

    id = db.Column(db.Integer, primary_key=True, autoincrement=True)
    username = db.Column(db.String(20), unique=True, nullable=False)
    password = db.Column(db.String(100), nullable=False)  # BCrypt 哈希值
    email = db.Column(db.String(100), default='')
    created_at = db.Column(db.DateTime, default=lambda: datetime.now(timezone.utc))

    def __repr__(self):
        return f'<User {self.username}>'
