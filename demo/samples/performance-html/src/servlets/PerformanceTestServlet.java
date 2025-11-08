package servlets;

import datasource.OrderPerformanceDataSource;
import engine.PerformanceEvaluator;
import engine.PerformanceMetrics;
import engine.TestStatus;
import engine.VirtualizerFactory;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * 性能测试控制Servlet
 */
public class PerformanceTestServlet extends HttpServlet {

    private final PerformanceEvaluator evaluator = new PerformanceEvaluator();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String pathInfo = req.getPathInfo();

        if ("/start".equals(pathInfo)) {
            handleStartTest(req, resp);
        } else {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Unknown API path");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String pathInfo = req.getPathInfo();

        if (pathInfo != null && pathInfo.startsWith("/progress/")) {
            String testId = pathInfo.substring("/progress/".length());
            handleGetProgress(testId, req, resp);
        } else if (pathInfo != null && pathInfo.startsWith("/results/")) {
            String testId = pathInfo.substring("/results/".length());
            handleGetResults(testId, resp);
        } else {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Unknown API path");
        }
    }

    /**
     * 处理启动测试请求
     */
    private void handleStartTest(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        try {
            // 简化参数解析
            String recordCountStr = req.getParameter("recordCount");
            String virtualizerStr = req.getParameter("virtualizer");

            int recordCount = Integer.parseInt(recordCountStr);

            // 验证参数
            if (recordCount <= 0 || recordCount > 1000000) {
                sendErrorResponse(resp, "Record count must be between 1 and 1,000,000");
                return;
            }

            VirtualizerFactory.VirtualizerType virtualizerType;
            try {
                virtualizerType = VirtualizerFactory.VirtualizerType.valueOf(virtualizerStr.toUpperCase());
            } catch (Exception e) {
                virtualizerType = VirtualizerFactory.VirtualizerType.NONE;
            }

            // 启动测试
            String testId = evaluator.startTest(recordCount, virtualizerType);

            // 返回测试ID
            sendSimpleResponse(resp,
                "testId=" + testId +
                "&status=STARTED" +
                "&message=Test started");

        } catch (Exception e) {
            sendErrorResponse(resp, "Failed to start test: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 处理获取进度请求
     */
    private void handleGetProgress(String testId, HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        OrderPerformanceDataSource.ProgressInfo progress = evaluator.getProgress(testId);
        TestStatus status = evaluator.getStatus(testId);

        if (status == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Test not found");
            return;
        }

        StringBuilder response = new StringBuilder();
        response.append("testId=").append(testId);
        response.append("&status=").append(status.name());
        response.append("&statusDescription=").append(status.getDescription());

        if (progress != null) {
            response.append("&currentRecords=").append(progress.getCurrentRecords());
            response.append("&totalRecords=").append(progress.getTotalRecords());
            response.append("&percentage=").append(progress.getPercentage());
            response.append("&recordsPerSecond=").append(progress.getRecordsPerSecond());
            response.append("&elapsedTime=").append(progress.getElapsedTime());
        } else {
            response.append("&currentRecords=0");
            response.append("&totalRecords=0");
            response.append("&percentage=0.0");
            response.append("&recordsPerSecond=0.0");
            response.append("&elapsedTime=0");
        }

        sendSimpleResponse(resp, response.toString());
    }

    /**
     * 处理获取结果请求
     */
    private void handleGetResults(String testId, HttpServletResponse resp)
            throws IOException {

        PerformanceMetrics metrics = evaluator.getResults(testId);

        if (metrics == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Test results not found");
            return;
        }

        // 返回简单的metrics信息
        StringBuilder response = new StringBuilder();
        response.append("testId=").append(testId);
        response.append("&recordCount=").append(metrics.getRecordCount());
        response.append("&virtualizer=").append(metrics.getVirtualizerType());
        response.append("&fillTime=").append(metrics.getFillTime());
        response.append("&firstPageRenderTime=").append(metrics.getFirstPageRenderTime());
        response.append("&fullRenderTime=").append(metrics.getFullRenderTime());
        response.append("&totalPages=").append(metrics.getTotalPages());
        response.append("&peakMemoryMB=").append(metrics.getPeakMemoryMB());
        response.append("&throughput=").append(metrics.getThroughput());

        sendSimpleResponse(resp, response.toString());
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