"""
routes/auth.py — 认证路由（Blueprint）

对应论文：代码清单 4-12（第 4.4.2 节）

核心机制（论文第 2.2.4 节 + 第 4.4.2 节）：
  — Blueprint：Flask 的模块化路由机制，将相关路由组织在一起
  — @auth_bp.route('/register', methods=['GET', 'POST'])：
    装饰器同时声明 URL 路径和支持的 HTTP 方法
  — request.form['username']：自动解析 POST 表单数据（字典式访问）
  — session['user_id'] = user.id：
    直接对字典赋值即完成 Session 创建 + Cookie 设置（框架自动处理底层细节）

对比说明（论文第 4.4.2 节）：
  — C/CGI：手动 getenv + stdin 读取 + url_decode 解析，~20 行
  — Java SE：HttpRequest.parse() + getFormParams().get()，~5 行
  — Spring Boot：@ModelAttribute 自动绑定到 DTO 对象，0 行手动解析
  — Flask：request.form['username'] 字典取值，1 行
  — Python 的"胜在最少行"在此体现得淋漓尽致

动态类型的风险（论文第 4.4.3 节关键反思）：
  session['user_id'] 和 session['userId'] 是不同的键，
  拼写错误不会在编辑器中产生红色波浪线（IDE 无法推断字典的键名类型），
  但会导致运行时 KeyError 或逻辑错误。
  这是动态类型"开发速度"与"运行时安全"之间权衡的典型案例。
"""

from flask import (
    Blueprint, render_template, request,
    redirect, url_for, session, flash
)
from models import db, User
from flask_bcrypt import Bcrypt

auth_bp = Blueprint('auth', __name__)
bcrypt = Bcrypt()


@auth_bp.route('/register', methods=['GET', 'POST'])
def register():
    """
    用户注册

    对应论文第 3.1.1 节规范 + 代码清单 4-12

    装饰器 @auth_bp.route('/register', methods=['GET', 'POST'])
    在 Python 中等价于：
      register = auth_bp.route('/register', methods=['GET', 'POST'])(register)
    即把函数"注册"到 URL 映射表中（类似 Spring 的 @PostMapping）。
    """
    if request.method == 'POST':
        username = request.form.get('username', '').strip()
        password = request.form.get('password', '')
        confirm = request.form.get('confirm_password', '')
        email = request.form.get('email', '').strip()

        # 验证：用户名 4-20 位字母、数字或下划线
        import re
        if not re.match(r'^[a-zA-Z0-9_]{4,20}$', username):
            return render_template('register.html',
                                   error='用户名需为4-20位字母、数字或下划线')

        # 验证：密码 6-20 位，至少包含一个字母和一个数字
        if not re.match(r'^(?=.*[a-zA-Z])(?=.*\d).{6,20}$', password):
            return render_template('register.html',
                                   error='密码需为6-20位，且包含至少一个字母和一个数字')

        # 验证：两次密码一致
        if password != confirm:
            return render_template('register.html',
                                   error='两次输入的密码不一致')

        # 验证：用户名唯一性
        existing_user = User.query.filter_by(username=username).first()
        if existing_user:
            return render_template('register.html',
                                   error='该用户名已被注册，请更换')

        # 创建用户 + BCrypt 密码加密
        hashed_password = bcrypt.generate_password_hash(password).decode('utf-8')
        user = User(username=username, password=hashed_password, email=email)
        db.session.add(user)
        db.session.commit()

        return redirect(url_for('auth.login', registered=1))

    # GET 请求 — 显示注册表单
    return render_template('register.html')


@auth_bp.route('/login', methods=['GET', 'POST'])
def login():
    """
    用户登录

    对应论文第 3.1.2 节规范 + 代码清单 4-12

    安全说明（论文第 3.1.2 节）：
      无论用户名不存在还是密码错误，都返回相同的模糊错误信息，
      防止攻击者通过错误信息差异枚举系统中的有效用户名。
    """
    if request.method == 'POST':
        username = request.form.get('username', '').strip()
        password = request.form.get('password', '')

        # 查询用户
        user = User.query.filter_by(username=username).first()

        # BCrypt 密码验证 + 统一错误信息
        if user and bcrypt.check_password_hash(user.password, password):
            """登录成功 — 创建 Session（论文第 4.4.2 节注释）

            对比：C/CGI 中需要手动 generate_session_id()、手动
            printf Set-Cookie 头、手动管理静态数组。
            Flask 中 session['user_id'] = user.id 一行代码，
            框架自动完成 ID 生成、Cookie 签名和设置。
            """
            session['user_id'] = user.id
            session['username'] = user.username
            return redirect(url_for('profile.profile_page'))

        return render_template('login.html', error='用户名或密码错误')

    # GET 请求 — 显示登录表单
    return render_template('login.html')


@auth_bp.route('/logout')
def logout():
    """
    退出登录

    对应论文第 3.1.3 节：清除 Session → 重定向首页

    对比：
      — C/CGI：手动 delete_session() + Set-Cookie Max-Age=0 (~10 行)
      — Java SE：SessionManager.deleteSession() + 手动 Cookie (~5 行)
      — Spring Boot：session.invalidate() (~1 行)
      — Flask：session.clear() (~1 行)
    """
    session.clear()
    return redirect(url_for('auth.home'))
