/*
 * HttpServer.java — 自建 HTTP 服务器主类
 *
 * 对应论文：代码清单 4-4（第 4.2.3 节）
 *
 * 核心功能：通过 ServerSocket 在 8080 端口监听 TCP 连接，
 *          为每个连接分配线程处理。
 *
 * 架构对比（论文第 2.2.2 节）：
 *   — C/CGI：依赖 Apache 作为 Web 服务器，每个请求 fork 一个新进程
 *   — Java SE：自建 ServerSocket → 多线程处理，共享 JVM 堆空间
 *   — Spring Boot：内嵌 Tomcat，框架自动管理线程池
 *   — Flask：Werkzeug 开发服务器 + WSGI 协议
 *
 * 线程安全反思（论文第 4.2.4 节关键反思二）：
 *   "没有框架"的必然代价：开发者必须主动选择 ConcurrentHashMap
 *   而非 HashMap、用线程池而非无限创建线程。
 *   框架（Spring Boot）通过 IoC 容器和 DispatcherServlet
 *   将这些并发控制问题在底层默默解决了。
 */

package server;

import controller.AuthController;
import controller.PageController;
import http.HttpRequest;
import http.HttpResponse;
import route.Router;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HttpServer {
    private static final int PORT = 8080;

    /* 线程池 —— 相比 C/CGI 的"每请求一个进程"，多线程模型轻量得多（论文第 2.2.2 节） */
    private static final ExecutorService threadPool =
        Executors.newFixedThreadPool(10);

    public static void main(String[] args) throws IOException {
        /* 初始化路由表 */
        Router router = new Router();
        AuthController auth = new AuthController();
        PageController pages = new PageController();

        router.register("GET", "/", pages::showHomePage);
        router.register("GET", "/login", auth::handleLogin);
        router.register("POST", "/login", auth::handleLogin);
        router.register("GET", "/register", auth::handleRegister);
        router.register("POST", "/register", auth::handleRegister);
        router.register("GET", "/profile", pages::showProfilePage);
        router.register("GET", "/logout", auth::handleLogout);

        /* 启动服务器 */
        ServerSocket serverSocket = new ServerSocket(PORT);
        System.out.println("========================================");
        System.out.println("  Java SE HTTP 服务器已启动");
        System.out.println("  端口: " + PORT);
        System.out.println("  模式: 多线程（线程池 10）");
        System.out.println("  访问: http://localhost:" + PORT + "/");
        System.out.println("========================================");

        while (true) {
            Socket clientSocket = serverSocket.accept();  // 阻塞等待连接
            threadPool.execute(() -> {
                try {
                    handleRequest(clientSocket, router);
                } catch (Exception e) {
                    System.err.println("请求处理异常: " + e.getMessage());
                } finally {
                    try { clientSocket.close(); } catch (IOException ignored) {}
                }
            });
        }
    }

    /**
     * 处理单个 HTTP 请求
     *
     * 流程（论文第 4.2.3 节）：
     *   InputStream → HttpRequest.parse() → Router.dispatch() → HttpResponse.send()
     *
     * 对比 C/CGI：
     *   — C 版本：getenv → stdin → printf → stdout（标准 I/O 流）
     *   — Java 版本：Socket InputStream → 对象封装 → Socket OutputStream
     */
    private static void handleRequest(Socket socket, Router router) throws Exception {
        HttpRequest req = HttpRequest.parse(socket.getInputStream());
        HttpResponse res = new HttpResponse();

        /* 路由分发 */
        if (!router.dispatch(req, res)) {
            /* 404 */
            res.setStatusCode(404);
            res.setStatusMessage("Not Found");
            res.setBody("<html><body><h1>404 Not Found</h1>" +
                        "<p>路径: " + req.getPath() + "</p>" +
                        "<a href=\"/\">返回首页</a></body></html>");
        }

        res.send(socket.getOutputStream());
    }
}
