import datasource.OrderPerformanceDataSource;
import engine.*;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.export.HtmlExporter;
import net.sf.jasperreports.export.*;

import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 简化的性能测试服务器
 * 提供HTTP API来执行真实的JasperReports性能测试
 */
public class SimplePerformanceServer {

    private static final Map<String, TestSession> activeSessions = new ConcurrentHashMap<>();
    private static final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) {
        System.out.println("🚀 启动JasperReports性能测试服务器...");
        System.out.println("📊 真实性能验证系统 - 支持HTML分页测试");
        System.out.println("🌐 服务地址: http://localhost:8083");
        System.out.println("🔧 支持的虚拟化方案: None, File, Swap, Gzip");
        System.out.println("📈 测试数据量: 5K, 10K, 100K, 500K");
        System.out.println();

        // 启动内置HTTP服务器
        startSimpleServer();
    }

    private static void startSimpleServer() {
        try {
            // 使用com.sun.net.httpserver.HttpServer (内置Java HTTP服务器)
            com.sun.net.httpserver.HttpServer server = com.sun.net.httpserver.HttpServer.create(
                new java.net.InetSocketAddress(8083), 0);

            // 设置路由
            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();

                try {
                    if ("/".equals(path) || "/index.html".equals(path)) {
                        // 返回主页
                        String html = loadIndexHtml();
                        sendResponse(exchange, 200, "text/html", html);
                    } else if (path.startsWith("/api/test/")) {
                        handleApiRequest(exchange, path);
                    } else {
                        // 尝试返回静态文件
                        serveStaticFile(exchange, path);
                    }
                } catch (Exception e) {
                    try {
                        sendResponse(exchange, 500, "text/plain", "Internal Server Error: " + e.getMessage());
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
            });

            server.setExecutor(null); // 使用默认执行器
            server.start();

            System.out.println("✅ 服务器启动成功！");
            System.out.println("🌐 http://localhost:8083");
            System.out.println("⏰ 启动时间: " + dateFormat.format(new Date()));
            System.out.println();
            System.out.println("📝 使用说明:");
            System.out.println("  1. 在浏览器中打开上述地址");
            System.out.println("  2. 选择数据量和虚拟化方案");
            System.out.println("  3. 点击'🚀 启动测试'开始性能验证");
            System.out.println("  4. 实时监控测试进度和性能指标");

        } catch (Exception e) {
            System.err.println("❌ 服务器启动失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void handleApiRequest(com.sun.net.httpserver.HttpExchange exchange, String path)
            throws Exception {

        if (path.equals("/api/test/start") && "POST".equals(exchange.getRequestMethod())) {
            // 启动性能测试
            InputStream is = exchange.getRequestBody();
            BufferedReader br = new BufferedReader(new InputStreamReader(is));
            String body = "";
            String line;
            while ((line = br.readLine()) != null) {
                body += line;
            }
            br.close();
            Map<String, String> params = parseFormData(body);

            int recordCount = Integer.parseInt(params.getOrDefault("recordCount", "10000"));
            String virtualizer = params.getOrDefault("virtualizer", "none");

            VirtualizerFactory.VirtualizerType virtualizerType =
                VirtualizerFactory.VirtualizerType.valueOf(virtualizer.toUpperCase());

            String testId = startPerformanceTest(recordCount, virtualizerType);

            String response = "testId=" + testId + "&status=RUNNING";
            sendResponse(exchange, 200, "application/x-www-form-urlencoded", response);

            System.out.println("🆕 开始测试: " + testId + " (" + recordCount + " 记录, " + virtualizer + " 虚拟化)");

        } else if (path.startsWith("/api/test/progress/") && "GET".equals(exchange.getRequestMethod())) {
            // 获取测试进度
            String testId = path.substring(path.lastIndexOf('/') + 1);
            TestSession session = activeSessions.get(testId);

            if (session == null) {
                sendResponse(exchange, 404, "text/plain", "Test not found");
                return;
            }

            // 获取进度信息，如果还没有进度就创建默认值
            OrderPerformanceDataSource.ProgressInfo progress = session.getProgress();
            int currentRecords = progress != null ? progress.getCurrentRecords() : 0;
            int totalRecords = progress != null ? progress.getTotalRecords() : session.getRecordCount();
            double recordsPerSecond = progress != null ? progress.getRecordsPerSecond() : 0.0;
            long elapsedTime = progress != null ? progress.getElapsedTime() : 0;
            double percentage = progress != null ? progress.getPercentage() : 0.0;

            // 计算可用页面（基于进度估算）
            int availablePages = session.getJasperPrint() != null ? session.getJasperPrint().getPages().size() : 0;
            int totalPages = session.getJasperPrint() != null ? session.getJasperPrint().getPages().size() : (int)(totalRecords / 100); // 估算总页数

            String response = String.format(
                "testId=%s&status=%s&percentage=%.1f&currentRecords=%d&totalRecords=%d&" +
                "recordsPerSecond=%.1f&elapsedTime=%d&availablePages=%d&totalPages=%d",
                testId,
                session.getStatus().name(),
                percentage,
                currentRecords,
                totalRecords,
                recordsPerSecond,
                elapsedTime,
                availablePages,
                totalPages
            );

            sendResponse(exchange, 200, "application/x-www-form-urlencoded", response);

        } else if (path.startsWith("/api/test/results/") && "GET".equals(exchange.getRequestMethod())) {
            // 获取测试结果
            String testId = path.substring(path.lastIndexOf('/') + 1);
            TestSession session = activeSessions.get(testId);

            if (session == null || session.getStatus() != TestStatus.COMPLETED) {
                sendResponse(exchange, 404, "text/plain", "Results not available");
                return;
            }

            PerformanceMetrics metrics = session.getMetrics();
            String response = String.format(
                "testId=%s&fillTime=%d&firstPageRenderTime=%d&fullRenderTime=%d&" +
                "totalPages=%d&peakMemoryMB=%d&throughput=%.1f",
                testId,
                metrics.getFillTime(),
                metrics.getFirstPageRenderTime(),
                metrics.getFullRenderTime(),
                metrics.getTotalPages(),
                metrics.getPeakMemoryMB(),
                metrics.getThroughput()
            );

            sendResponse(exchange, 200, "application/x-www-form-urlencoded", response);

            System.out.println("📊 测试完成: " + testId +
                " | 填充: " + (metrics.getFillTime()/1000) + "s" +
                " | 首页: " + (metrics.getFirstPageRenderTime()/1000) + "s" +
                " | 内存: " + metrics.getPeakMemoryMB() + "MB" +
                " | 吞吐: " + String.format("%.0f", metrics.getThroughput()) + " 条/秒");
        }
    }

    private static String startPerformanceTest(int recordCount, VirtualizerFactory.VirtualizerType virtualizerType) {
        PerformanceEvaluator evaluator = new PerformanceEvaluator();
        String testId = evaluator.startTest(recordCount, virtualizerType);
        return testId;
    }

    private static String loadIndexHtml() {
        try {
            // 读取index.html文件
            File file = new File("web/index.html");
            if (file.exists()) {
                return new String(java.nio.file.Files.readAllBytes(file.toPath()));
            }
        } catch (Exception e) {
            System.err.println("无法加载index.html: " + e.getMessage());
        }

        // 返回简单的HTML页面
        return "<!DOCTYPE html><html><head><title>JasperReports性能测试</title></head>" +
               "<body><h1>JasperReports性能测试服务器运行中</h1>" +
               "<p>服务器已启动，但无法加载主页面。请检查web/index.html文件。</p></body></html>";
    }

    private static void serveStaticFile(com.sun.net.httpserver.HttpExchange exchange, String path)
            throws Exception {
        String fileName = "web" + (path.startsWith("/") ? path : "/" + path);
        File file = new File(fileName);

        if (file.exists() && file.isFile()) {
            String contentType = getContentType(fileName);
            String content = new String(java.nio.file.Files.readAllBytes(file.toPath()));
            sendResponse(exchange, 200, contentType, content);
        } else {
            sendResponse(exchange, 404, "text/plain", "File not found: " + path);
        }
    }

    private static String getContentType(String fileName) {
        if (fileName.endsWith(".html")) return "text/html";
        if (fileName.endsWith(".css")) return "text/css";
        if (fileName.endsWith(".js")) return "application/javascript";
        if (fileName.endsWith(".json")) return "application/json";
        return "text/plain";
    }

    private static Map<String, String> parseFormData(String data) {
        Map<String, String> params = new HashMap<>();
        for (String pair : data.split("&")) {
            String[] keyValue = pair.split("=");
            if (keyValue.length == 2) {
                try {
                    params.put(keyValue[0], java.net.URLDecoder.decode(keyValue[1], "UTF-8"));
                } catch (java.io.UnsupportedEncodingException e) {
                    params.put(keyValue[0], keyValue[1]); // 如果解码失败，使用原始值
                }
            }
        }
        return params;
    }

    private static void sendResponse(com.sun.net.httpserver.HttpExchange exchange,
                                   int statusCode, String contentType, String response)
            throws Exception {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(statusCode, response.getBytes().length);

        java.io.OutputStream os = exchange.getResponseBody();
        os.write(response.getBytes());
        os.close();
    }
}