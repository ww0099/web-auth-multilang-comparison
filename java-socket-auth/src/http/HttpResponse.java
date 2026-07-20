/*
 * HttpResponse.java — HTTP 响应构建与输出
 *
 * 对应论文：第 4.2.3 节
 *
 * 说明：将"要返回的内容"封装为"标准的 HTTP 响应字节流"。
 *       C/CGI 版本通过 printf 向 stdout 输出原始 HTTP 头字符串；
 *       Java SE 版本通过对象封装和 OutputStream 发送；
 *       Spring Boot 版本自动通过 ViewResolver 完成此过程。
 */

package http;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class HttpResponse {
    private int statusCode = 200;
    private String statusMessage = "OK";
    private Map<String, String> headers = new HashMap<>();
    private String body = "";

    public HttpResponse() {
        headers.put("Content-Type", "text/html; charset=utf-8");
    }

    public void setStatusCode(int code) { this.statusCode = code; }
    public void setStatusMessage(String message) { this.statusMessage = message; }

    public void setHeader(String name, String value) {
        headers.put(name, value);
    }

    public void setBody(String body) {
        this.body = body;
    }

    /**
     * 设置 Cookie
     */
    public void setCookie(String name, String value, String path, int maxAge) {
        StringBuilder cookie = new StringBuilder();
        cookie.append(name).append("=").append(value).append("; Path=").append(path);
        cookie.append("; HttpOnly");
        if (maxAge > 0) {
            cookie.append("; Max-Age=").append(maxAge);
        } else if (maxAge < 0) {
            cookie.append("; Max-Age=0");  // 删除 Cookie
        }
        headers.put("Set-Cookie", cookie.toString());
    }

    /**
     * 发送 302 重定向
     */
    public void sendRedirect(String location) {
        this.statusCode = 302;
        this.statusMessage = "Found";
        headers.put("Location", location);
        this.body = "";
    }

    /**
     * 将响应序列化为 HTTP 字节流并写入 OutputStream
     */
    public void send(OutputStream out) throws IOException {
        StringBuilder response = new StringBuilder();

        // 状态行
        response.append("HTTP/1.1 ").append(statusCode)
                .append(" ").append(statusMessage).append("\r\n");

        // 响应头
        if (body != null && !body.isEmpty()) {
            headers.put("Content-Length", String.valueOf(
                body.getBytes(StandardCharsets.UTF_8).length));
        }
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            response.append(entry.getKey()).append(": ")
                    .append(entry.getValue()).append("\r\n");
        }
        response.append("\r\n");  // 空行分隔头部与体

        // 响应体
        if (body != null && !body.isEmpty()) {
            response.append(body);
        }

        out.write(response.toString().getBytes(StandardCharsets.UTF_8));
        out.flush();
    }
}
