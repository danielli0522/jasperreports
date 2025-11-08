/*
 * JasperReports - Free Java Reporting Library.
 * Copyright (C) 2001 - 2025 Cloud Software Group, Inc. All rights reserved.
 * http://www.jaspersoft.com
 *
 * Unless you have purchased a commercial license agreement from Jaspersoft,
 * the following license terms apply:
 *
 * This program is part of JasperReports.
 *
 * JasperReports is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * JasperReports is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with JasperReports. If not, see <http://www.gnu.org/licenses/>.
 */

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.util.AbstractSampleApp;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleHtmlExporterConfiguration;
import net.sf.jasperreports.export.SimpleHtmlExporterOutput;
import net.sf.jasperreports.export.SimpleHtmlReportConfiguration;
import net.sf.jasperreports.engine.export.HtmlExporter;

/**
 * 一个极简的后端 Web 浏览器：
 * - 列出 crosstabs 示例中的报表
 * - 以 HTML 方式分页展示指定报表
 */
public class CrosstabServer extends AbstractSampleApp {

    @Override
    public void test() throws JRException {
        // 后端服务不需要执行示例任务
    }

    public static void main(String[] args) throws Exception {
        // 保证与 demo/hsqldb 的服务器端口一致
        System.setProperty("hsqldb.server.port", "59001");

        CrosstabServer server = new CrosstabServer();
        // 预编译示例报表（模块相对路径）
        server.compileReports();
        server.startServer();
        // 阻塞主线程避免进程退出
        server.blockForever();
    }

    private void startServer() throws IOException {
        HttpServer httpServer = HttpServer.create(new InetSocketAddress(8080), 0);

        // 首页：列出可用报表
        httpServer.createContext("/", new ListHandler());

        // 展示：按页输出 HTML
        httpServer.createContext("/view", new ViewHandler());

        httpServer.setExecutor(null);
        httpServer.start();
        System.out.println("CrosstabServer started at http://localhost:8080/");
    }

    private void blockForever() {
        try {
            Thread.sleep(Long.MAX_VALUE);
        } catch (InterruptedException ignored) {
        }
    }
    // 在 crosstabs 模块内编译 JRXML 到 target/reports
    private void compileReports() throws JRException {
        System.out.println("user.dir=" + System.getProperty("user.dir"));
        File reportsDir = new File("reports");
        System.out.println("Looking for JRXML in: " + reportsDir.getAbsolutePath());
        File[] files = reportsDir.listFiles((dir, name) -> name.endsWith(".jrxml"));
        if (files == null || files.length == 0) {
            System.out.println("No report design files found to compile.");
            return;
        }
        File destDir = new File("target/reports");
        if (!destDir.exists()) destDir.mkdirs();
        System.out.println("Compiling " + files.length + " report design files.");
        for (File srcFile : files) {
            String destName = srcFile.getName().replaceAll("\\.jrxml$", ".jasper");
            net.sf.jasperreports.engine.JasperCompileManager.compileReportToFile(
                    srcFile.getAbsolutePath(), new File(destDir, destName).getAbsolutePath());
        }
        System.out.println("Compilation done.");
    }

    private class ListHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            List<String> reports = listReportNames();
            StringBuilder sb = new StringBuilder();
            sb.append("<html><head><meta charset=\"UTF-8\"></head><body>");
            sb.append("<h2>Crosstab 示例报表</h2>");
            sb.append("<ul>");
            for (String name : reports) {
                sb.append("<li><a href=\"/view?name=")
                  .append(name)
                  .append("&page=0\">")
                  .append(name)
                  .append("</a></li>");
            }
            sb.append("</ul>");
            sb.append("<p>提示：先在另一个终端启动 demo/hsqldb：<code>mvn -q -f demo/hsqldb/pom.xml exec:java</code></p>");
            sb.append("</body></html>");

            byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private class ViewHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQuery(exchange.getRequestURI().getRawQuery());
            String name = params.getOrDefault("name", "ShippingFreightCrosstabReport");
            int page = parseInt(params.get("page"), 0);

            File jasperFile = new File("target/reports/" + name + ".jasper");
            if (!jasperFile.exists()) {
                String msg = "未找到报表：" + jasperFile.getAbsolutePath();
                sendText(exchange, 404, msg);
                return;
            }

            try (Connection conn = getFileDbConnection()) {
                JasperPrint jasperPrint = JasperFillManager.fillReport(
                        jasperFile.getAbsolutePath(), new HashMap<>(), conn);

                int lastPageIndex = jasperPrint.getPages() != null ? jasperPrint.getPages().size() - 1 : 0;
                if (page < 0) page = 0;
                if (page > lastPageIndex) page = lastPageIndex;

                StringBuffer htmlBuffer = new StringBuffer();
                HtmlExporter exporter = new HtmlExporter();
                exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
                SimpleHtmlExporterOutput output = new SimpleHtmlExporterOutput(htmlBuffer);
                exporter.setExporterOutput(output);

                SimpleHtmlReportConfiguration reportCfg = new SimpleHtmlReportConfiguration();
                reportCfg.setPageIndex(page);
                reportCfg.setEmbedImage(Boolean.TRUE); // 避免单独的图片资源处理
                exporter.setConfiguration(reportCfg);

                SimpleHtmlExporterConfiguration expCfg = new SimpleHtmlExporterConfiguration();
                expCfg.setHtmlHeader("");
                expCfg.setBetweenPagesHtml("");
                expCfg.setHtmlFooter("");
                exporter.setConfiguration(expCfg);

                exporter.exportReport();

                String nav = buildNav(name, page, lastPageIndex);
                String pageHtml = wrapHtml(nav, htmlBuffer.toString());

                byte[] bytes = pageHtml.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            } catch (JRException e) {
                String msg = "填充或导出报表失败：" + e.getMessage();
                sendText(exchange, 500, msg);
            } catch (Exception e) {
                String msg = "发生异常：" + e.getMessage();
                sendText(exchange, 500, msg);
            }
        }

        private String buildNav(String name, int page, int lastPageIndex) {
            int prev = Math.max(page - 1, 0);
            int next = Math.min(page + 1, lastPageIndex);
            return new StringBuilder()
                    .append("<div style=\"margin:12px 0;\">")
                    .append("<a href=\"/view?name=").append(escape(name)).append("&page=").append(prev).append("\">上一页</a>")
                    .append(" | 第 ").append(page + 1).append(" / ").append(lastPageIndex + 1).append(" 页 | ")
                    .append("<a href=\"/view?name=").append(escape(name)).append("&page=").append(next).append("\">下一页</a>")
                    .append("</div>")
                    .toString();
        }

        private String wrapHtml(String nav, String bodyContent) {
            StringBuilder sb = new StringBuilder();
            sb.append("<html><head><meta charset=\"UTF-8\"></head><body>");
            sb.append(nav);
            sb.append(bodyContent);
            sb.append(nav);
            sb.append("</body></html>");
            return sb.toString();
        }
    }

    private List<String> listReportNames() {
        File[] files = getFiles(new File("target/reports"), "jasper");
        List<String> names = new ArrayList<>();
        if (files != null) {
            for (File f : files) {
                String n = f.getName();
                int idx = n.lastIndexOf('.');
                names.add(idx > 0 ? n.substring(0, idx) : n);
            }
        }
        return names;
    }

    private Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) return map;
        String[] pairs = raw.split("&");
        for (String p : pairs) {
            int i = p.indexOf('=');
            if (i >= 0) {
                String k = decode(p.substring(0, i));
                String v = decode(p.substring(i + 1));
                map.put(k, v);
            } else {
                map.put(decode(p), "");
            }
        }
        return map;
    }

    private int parseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (Exception e) { return def; }
    }

    private String decode(String s) {
        try { return URLDecoder.decode(s, StandardCharsets.UTF_8.name()); } catch (Exception e) { return s; }
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private void sendText(HttpExchange exchange, int status, String message) throws IOException {
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    // 直接使用 HSQLDB 文件数据库，避免外部服务器对 Java 版本的要求
    private Connection getFileDbConnection() throws Exception {
        Class.forName("org.hsqldb.jdbcDriver");
        // 指向 demo/hsqldb/test 数据库（基于文件）
        // 从 crosstabs 模块到 demo/hsqldb/test 的相对路径
        String url = "jdbc:hsqldb:file:" + new File("../../hsqldb/test").getAbsolutePath();
        return DriverManager.getConnection(url, "sa", "");
    }
}