/*
 * SessionManager.java — 会话管理器
 *
 * 对应论文：第 2.1.2 节 Cookie/Session 机制 + 第 4.2.4 节 多线程安全
 *
 * 说明：使用 ConcurrentHashMap 存储会话，保证多线程环境下的线程安全。
 *       这是 Java SE 版本相对于 C/CGI 版本的一个重要进步 —
 *       C 版本中会话存储在全局静态数组中，由 OS 进程隔离自然保证安全；
 *       Java 版本使用多线程模型，必须主动考虑并发控制。
 *
 * 对比：Spring Boot 使用 HttpSession API，Flask 使用 flask.session 字典，
 *       开发者完全不需要关心底层 ConcurrentHashMap 的选择和线程安全问题。
 */

package util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    /* 论文第 3.1.2 节：Session 有效期为 30 分钟 */
    private static final long SESSION_TIMEOUT_MS = 30 * 60 * 1000;

    /* 使用 ConcurrentHashMap 而非 HashMap 保证线程安全（论文第 4.2.4 节关键反思二） */
    private static final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public static class Session {
        private final String sessionId;
        private final int userId;
        private final String username;
        private long lastAccessTime;

        public Session(String sessionId, int userId, String username) {
            this.sessionId = sessionId;
            this.userId = userId;
            this.username = username;
            this.lastAccessTime = System.currentTimeMillis();
        }

        public String getSessionId() { return sessionId; }
        public int getUserId() { return userId; }
        public String getUsername() { return username; }
        public long getLastAccessTime() { return lastAccessTime; }
        public void touch() { this.lastAccessTime = System.currentTimeMillis(); }
    }

    /**
     * 创建新会话
     */
    public static Session createSession(int userId, String username) {
        String sessionId = UUID.randomUUID().toString().replace("-", "");
        Session session = new Session(sessionId, userId, username);
        sessions.put(sessionId, session);
        return session;
    }

    /**
     * 获取会话（含过期检查，访问时自动续期）
     *
     * 论文第 3.1.2 节：每次访问受保护页面时 Session 时间戳自动刷新
     */
    public static Session getSession(String sessionId) {
        if (sessionId == null) return null;
        Session session = sessions.get(sessionId);
        if (session == null) return null;

        long now = System.currentTimeMillis();
        if (now - session.getLastAccessTime() > SESSION_TIMEOUT_MS) {
            sessions.remove(sessionId);
            return null;
        }
        session.touch();  // 自动续期
        return session;
    }

    /**
     * 删除会话
     */
    public static void deleteSession(String sessionId) {
        if (sessionId != null) {
            sessions.remove(sessionId);
        }
    }
}
