"""
app.py — Flask 应用工厂（~30 行）

对应论文：第 4.4.2 节 项目结构

说明：app.py 承担"总调度"角色：
  — 创建 Flask 应用实例
  — 加载配置
  — 初始化扩展（数据库、密码加密）
  — 注册 Blueprint（路由）
  — 创建数据库表

对比（论文第 4.4.1 节注释）：
  当项目规模从"用户认证模块"扩展到"完整 Web 应用"时，
  Flask 的单文件结构能否保持可维护性？
  答案：通过 Blueprint 模块化 + 工厂函数模式，
  Flask 可以优雅地从单文件进化到多模块架构。
"""

from flask import Flask, render_template, redirect, url_for, session
from config import Config
from models import db
from routes.auth import auth_bp, bcrypt


def create_app():
    """Flask 应用工厂函数"""
    app = Flask(__name__)
    app.config.from_object(Config)

    # 初始化扩展
    db.init_app(app)
    bcrypt.init_app(app)

    # 注册 Blueprint
    from routes.auth import auth_bp
    from routes.profile import profile_bp
    app.register_blueprint(auth_bp)
    app.register_blueprint(profile_bp)

    # 首页路由
    @app.route('/')
    def home():
        return render_template('home.html',
                               username=session.get('username'))

    # 创建数据库表
    with app.app_context():
        db.create_all()

    return app


# 如果直接运行 python app.py
if __name__ == '__main__':
    application = create_app()
    print("=" * 40)
    print("  Flask 用户认证系统已启动")
    print("  端口: 5000")
    print("  访问: http://localhost:5000/")
    print("=" * 40)
    application.run(debug=True)
