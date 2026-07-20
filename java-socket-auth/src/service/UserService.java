/*
 * UserService.java — 用户业务逻辑
 *
 * 对应论文：第 4.2.2 节 service 层 + 第 3.1 节 功能模块定义
 *
 * 说明：Java SE 版本将业务逻辑集中到 Service 层，
 *       这是 OOP 中"关注分离"原则的自然体现。
 *       与 C/CGI 版本将业务逻辑散布在各 .c 文件中相比，
 *       Service 层的出现是代码组织方式的一次质的提升。
 */

package service;

import model.User;
import util.JsonUtil;
import util.PasswordUtil;
import util.SessionManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class UserService {

    /**
     * 用户注册
     *
     * 对应论文第 3.1.1 节规定的 7 步流程：
     *  (1) 格式验证 → (2) 密码一致性 → (3) 用户名唯一性 → (4) 加盐哈希 → (5) 持久化
     */
    public String register(String username, String password,
                           String confirmPassword, String email) {
        // 验证：用户名 4-20 位字母、数字或下划线
        if (username == null || !username.matches("^[a-zA-Z0-9_]{4,20}$")) {
            return "用户名需为4-20位字母、数字或下划线";
        }

        // 验证：密码 6-20 位，至少包含一个字母和一个数字
        if (password == null || !password.matches("^(?=.*[a-zA-Z])(?=.*\\d).{6,20}$")) {
            return "密码需为6-20位，且包含至少一个字母和一个数字";
        }

        // 验证：两次密码一致
        if (!password.equals(confirmPassword)) {
            return "两次输入的密码不一致";
        }

        // 验证：用户名唯一性
        List<User> users = JsonUtil.loadUsers();
        for (User u : users) {
            if (u.getUsername().equals(username)) {
                return "该用户名已被注册，请更换";
            }
        }

        // 生成盐值 → 密码哈希 → 创建用户
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hashPassword(password, salt);

        User newUser = new User();
        newUser.setId(users.size() + 1);
        newUser.setUsername(username);
        newUser.setPasswordHash(hash);
        newUser.setSalt(salt);
        newUser.setEmail(email != null ? email : "");
        newUser.setCreatedAt(LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        JsonUtil.saveUser(newUser);
        return null;  // null 表示成功
    }

    /**
     * 用户登录验证
     *
     * 对应论文第 3.1.2 节：模糊错误信息 + Session 创建
     *
     * @return SessionManager.Session 或 null（登录失败）
     */
    public SessionManager.Session login(String username, String password) {
        if (username == null || password == null) return null;

        List<User> users = JsonUtil.loadUsers();
        for (User user : users) {
            if (user.getUsername().equals(username)) {
                if (PasswordUtil.verifyPassword(password, user.getSalt(),
                                                user.getPasswordHash())) {
                    return SessionManager.createSession(user.getId(), user.getUsername());
                }
                /* 密码不匹配 — 不返回具体原因（安全最佳实践） */
                return null;
            }
        }
        /* 用户名不存在 — 同样返回 null */
        return null;
    }
}
