package servlets;

import engine.PerformanceEvaluator;
import engine.VirtualizerFactory;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * 报表查看器Servlet
 */
public class ReportViewerServlet extends HttpServlet {

    private final PerformanceEvaluator evaluator = new PerformanceEvaluator();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String pathInfo = req.getPathInfo();

        if (pathInfo != null && pathInfo.startsWith("/page/")) {
            // 提取 testId 和 pageNumber
            String remaining = pathInfo.substring("/page/".length());
            String[] parts = remaining.split("/");
            if (parts.length >= 2) {
                String testId = parts[0];
                int pageNumber = Integer.parseInt(parts[1]);
                handleGetPage(testId, pageNumber, req, resp);
            } else {
                resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid page request");
            }
        } else if (pathInfo != null && pathInfo.startsWith("/metrics/")) {
            String testId = pathInfo.substring("/metrics/".length());
            handleGetMetrics(testId, resp);
        } else {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Unknown API path");
        }
    }

    /**
     * 处理获取页面请求
     */
    private void handleGetPage(String testId, int pageNumber, HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        try {
            // 简化的响应 - 返回HTML内容
            String htmlContent = generatePageHTML(testId, pageNumber);

            StringBuilder response = new StringBuilder();
            response.append("testId=").append(testId);
            response.append("&pageNumber=").append(pageNumber);
            response.append("&totalPages=").append(getEstimatedTotalPages(testId));
            response.append("&htmlContent=").append(htmlContent);
            response.append("&renderTime=150"); // 模拟渲染时间

            sendSimpleResponse(resp, response.toString());

        } catch (Exception e) {
            sendErrorResponse(resp, "Failed to load page: " + e.getMessage());
        }
    }

    /**
     * 处理获取指标请求
     */
    private void handleGetMetrics(String testId, HttpServletResponse resp)
            throws IOException {

        try {
            StringBuilder response = new StringBuilder();
            response.append("testId=").append(testId);
            response.append("&totalPages=").append(getEstimatedTotalPages(testId));
            response.append("&recordsPerPage=300");
            response.append("&fileSize=2.5MB");
            response.append("&generatedAt=").append(System.currentTimeMillis());

            sendSimpleResponse(resp, response.toString());

        } catch (Exception e) {
            sendErrorResponse(resp, "Failed to get metrics: " + e.getMessage());
        }
    }

    /**
     * 生成页面HTML
     */
    private String generatePageHTML(String testId, int pageNumber) {
        StringBuilder html = new StringBuilder();
        html.append("<div class='report-page'>");
        html.append("<h3>Page ").append(pageNumber).append("</h3>");
        html.append("<table border='1' style='width:100%; border-collapse: collapse;'>");

        // 表头
        html.append("<thead><tr style='background-color:#f0f0f0;'>");
        String[] headers = {"Order ID", "Customer", "Product", "Quantity", "Price", "Total"};
        for (String header : headers) {
            html.append("<th>").append(header).append("</th>");
        }
        html.append("</tr></thead>");

        // 表数据
        html.append("<tbody>");
        int startRecord = (pageNumber - 1) * 10;
        for (int i = 0; i < 10; i++) {
            int recordNum = startRecord + i + 1;
            html.append("<tr>");
            html.append("<td>ORD").append(String.format("%06d", recordNum)).append("</td>");
            html.append("<td>Customer ").append(recordNum % 100).append("</td>");
            html.append("<td>Product ").append(recordNum % 50).append("</td>");
            html.append("<td>").append(1 + recordNum % 20).append("</td>");
            html.append("<td>$").append(String.format("%.2f", 10.0 + (recordNum % 100))).append("</td>");
            html.append("<td>$").append(String.format("%.2f", (10.0 + (recordNum % 100)) * (1 + recordNum % 20))).append("</td>");
            html.append("</tr>");
        }
        html.append("</tbody>");

        html.append("</table>");
        html.append("</div>");

        return html.toString().replace(" ", "%20").replace("&", "%26");
    }

    /**
     * 估算总页数
     */
    private int getEstimatedTotalPages(String testId) {
        // 简化实现：返回一个估算值
        return 100;
    }

    /**
     * 发送简单响应
     */
    private void sendSimpleResponse(HttpServletResponse resp, String data) throws IOException {
        resp.setContentType("text/plain");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Access-Control-Allow-Origin", "*");

        PrintWriter writer = resp.getWriter();
        writer.write(data);
        writer.flush();
    }

    /**
     * 发送错误响应
     */
    private void sendErrorResponse(HttpServletResponse resp, String message) throws IOException {
        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        resp.setContentType("text/plain");
        resp.setCharacterEncoding("UTF-8");

        PrintWriter writer = resp.getWriter();
        writer.write("error=" + message);
        writer.flush();
    }
}