/*
 * HttpRequest.java — HTTP 请求解析与封装
 *
 * 对应论文：代码清单 4-3（第 4.2.3 节）
 *
 * 核心功能：将原始 TCP 字节流解析为结构化的 HTTP 请求对象。
 *
 * 说明：这是 Java SE 版本最关键的基础设施代码之一。
 *       与 C/CGI 版本相比：通过面向对象封装（将 method/path/headers/body
 *       封装为对象属性 + getter 方法），提供了更清晰的接口。
 *       与 Spring Boot 版本相比：框架通过 DispatcherServlet 自动完成这一步，
 *       开发者只需在 Controller 方法参数上声明 @ModelAttribute 即可。
 */

package http;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class HttpRequest {
    private String method;                 // GET / POST
    private String path;                   // /login /register 等
    private Map<String, String> headers;   // Content-Type, Cookie, ...
    private Map<String, String> queryParams; // URL 查询参数
    private String body;                   // POST 请求体

    public HttpRequest() {
        this.headers = new HashMap<>();
        this.queryParams = new HashMap<>();
    }

    /**
     * 从 Socket 输入流解析 HTTP 请求
     *
     * 步骤（论文第 4.2.3 节）：
     *   1. 读取请求行 "POST /login HTTP/1.1"
     *   2. 分离 URL 路径和查询参数
     *   3. 解析请求头直到空行
     *   4. 根据 Content-Length 读取请求体
     */
    public static HttpRequest parse(InputStream in) throws IOException {
        HttpRequest req = new HttpRequest();
        BufferedReader reader = new BufferedReader(new InputStreamReader(in));

        // 第一步：读取请求行
        String requestLine = reader.readLine();
        if (requestLine == null || requestLine.isEmpty()) {
            throw new IOException("空请求");
        }
        String[] parts = requestLine.split(" ");
        if (parts.length < 2) {
            throw new IOException("无效的请求行: " + requestLine);
        }
        req.method = parts[0];
        String fullPath = parts[1];

        // 第二步：分离路径和查询参数（论文第 4.2.3 节第二步）
        int qIndex = fullPath.indexOf('?');
        if (qIndex != -1) {
            req.path = fullPath.substring(0, qIndex);
            String queryString = fullPath.substring(qIndex + 1);
            parseQueryParams(queryString, req.queryParams);
        } else {
            req.path = fullPath;
        }

        // 第三步：解析请求头直到空行（论文第 4.2.3 节第三步）
        String line;
        while ((line = reader.readLine()) != null && !line.isEmpty()) {
            int colonIndex = line.indexOf(':');
            if (colonIndex != -1) {
                String key = line.substring(0, colonIndex).trim();
                String value = line.substring(colonIndex + 1).trim();
                req.headers.put(key, value);
            }
        }

        // 第四步：根据 Content-Length 读取请求体（论文第 4.2.3 节第四步）
        String contentLength = req.headers.get("Content-Length");
        if (contentLength != null) {
            int length = Integer.parseInt(contentLength);
            char[] bodyChars = new char[length];
            int totalRead = 0;
            while (totalRead < length) {
                int read = reader.read(bodyChars, totalRead, length - totalRead);
                if (read == -1) break;
                totalRead += read;
            }
            req.body = new String(bodyChars, 0, totalRead);
        }

        return req;
    }

    /**
     * 解析 URL 查询参数：key1=value1&key2=value2
     */
    private static void parseQueryParams(String queryString,
                                         Map<String, String> params) {
        if (queryString == null || queryString.isEmpty()) return;
        String[] pairs = queryString.split("&");
        for (String pair : pairs) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) {
                String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
                String value = URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
                params.put(key, value);
            }
        }
    }

    // Getter 方法 — 封装内部实现，只暴露查询接口
    public String getMethod() { return method; }
    public String getPath() { return path; }
    public String getHeader(String name) { return headers.get(name); }
    public String getQueryParam(String name) { return queryParams.get(name); }
    public String getBody() { return body; }

    /**
     * 解析 POST body 中的表单参数
     */
    public Map<String, String> getFormParams() {
        Map<String, String> formParams = new HashMap<>();
        if (body != null && !body.isEmpty()) {
            parseQueryParams(body, formParams);
        }
        return formParams;
    }

    /**
     * 从 Cookie 头中提取指定 cookie 值
     */
    public String getCookie(String name) {
        String cookieHeader = headers.get("Cookie");
        if (cookieHeader == null) return null;
        String[] cookies = cookieHeader.split(";");
        for (String cookie : cookies) {
            String[] kv = cookie.trim().split("=", 2);
            if (kv.length == 2 && kv[0].equals(name)) {
                return kv[1];
            }
        }
        return null;
    }
}
