/*
 * Router.java — URL 路由注册与分发
 *
 * 对应论文：第 4.2.2 节 + 第 2.2.2 节
 *
 * 说明：Java SE 版本自建的简易路由表。
 *       使用 Map<String, Handler> 存储 URL → 处理器的映射，
 *       与 Express/Flask 的路由注册模式思想一致但实现更底层。
 *
 * 对比：
 *   — C/CGI：Apache 根据 URL 路径自动映射到对应的 .cgi 文件（无显式路由表）
 *   — Spring Boot：@GetMapping/@PostMapping 注解驱动（声明式路由）
 *   — Flask：@app.route('/path') 装饰器（装饰器模式）
 */

package route;

import http.HttpRequest;
import http.HttpResponse;
import java.util.HashMap;
import java.util.Map;

public class Router {
    /* 将 HTTP 方法 + 路径 映射到处理器 */
    private final Map<String, Handler> routes = new HashMap<>();

    @FunctionalInterface
    public interface Handler {
        void handle(HttpRequest req, HttpResponse res) throws Exception;
    }

    /**
     * 注册路由
     *
     * key 格式："METHOD:path"，如 "GET:/login"、"POST:/register"
     */
    public void register(String method, String path, Handler handler) {
        routes.put(method.toUpperCase() + ":" + path, handler);
    }

    /**
     * 查找并执行匹配的路由处理器
     */
    public boolean dispatch(HttpRequest req, HttpResponse res) throws Exception {
        String key = req.getMethod().toUpperCase() + ":" + req.getPath();
        Handler handler = routes.get(key);
        if (handler != null) {
            handler.handle(req, res);
            return true;
        }
        return false;
    }

    /**
     * 检查路由是否已注册
     */
    public boolean hasRoute(String method, String path) {
        return routes.containsKey(method.toUpperCase() + ":" + path);
    }
}
