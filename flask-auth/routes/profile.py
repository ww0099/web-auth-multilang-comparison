"""
routes/profile.py — 个人中心路由（Blueprint）

对应论文：第 3.1.3 节 个人中心展示功能规范

说明：与 auth.py 分离为两个 Blueprint，体现"关注分离"原则。
      Flask Blueprint 相当于 Spring Boot 中的子 Controller —
      将路由按功能模块分组，支持独立注册和 URL 前缀。
"""

from flask import Blueprint, render_template, redirect, url_for, session
from models import User
from functools import wraps
from datetime import datetime

profile_bp = Blueprint('profile', __name__)


def login_required(f):
    """
    登录检查装饰器

    对应论文第 3.1.3 节访问控制逻辑：
    未登录用户访问 /profile → 302 重定向到 /login

    对比说明（论文第 4.4.3 节）：
      Python 装饰器是 Flask 路由系统中"声明式"能力的核心。
      @login_required 不需要在 Controller 方法中写 if-else 检查，
      也不需要像 Spring Security 那样配置 SecurityFilterChain。
    """
    @wraps(f)
    def decorated_function(*args, **kwargs):
        if 'user_id' not in session:
            return redirect(url_for('auth.login'))
        return f(*args, **kwargs)
    return decorated_function


@profile_bp.route('/profile')
@login_required
def profile_page():
    """
    个人中心页面

    从数据库加载完整用户信息，展示用户名、邮箱（未填写则显示"未填写"）、注册时间。
    """
    user = User.query.get(session['user_id'])
    return render_template('profile.html',
                           username=session.get('username', '未知'),
                           email=user.email if user and user.email else '未填写',
                           created_at=user.created_at.strftime('%Y-%m-%d %H:%M:%S')
                           if user else '')
