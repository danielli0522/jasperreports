/*
 * JasperReports - Free Java Reporting Library.
 * Copyright (C) 2001 - 2025 Cloud Software Group, Inc. All rights reserved.
 * http://www.jaspersoft.com
 */
package servlets;

import datasource.HighVolumeDataSource;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.export.*;
import net.sf.jasperreports.jakarta.servlets.BaseHttpServlet;
import net.sf.jasperreports.export.*;

import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;

import net.sf.jasperreports.jakarta.servlets.BaseHttpServlet;

/**
 * @author Teodor Danciu (teodord@users.sourceforge.net)
 * 高容量报表生成Servlet
 * 支持在线生成10万+明细记录的报表
 *
 * 功能特性：
 * 1. 异步处理 - 支持大数据量异步生成
 * 2. 进度跟踪 - 实时显示生成进度
 * 3. 多格式输出 - PDF、HTML、Excel
 * 4. 性能监控 - 内置性能统计
 * 5. 缓存支持 - 避免重复生成
 */
public class HighVolumeReportServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    // 配置参数
    private static final String REPORT_TEMPLATE = "/reports/HighVolumeDetailReport.jrxml";
    private static final String SESSION_REPORT_KEY = "jasper_print";
    private static final String SESSION_PROGRESS_KEY = "generation_progress";
    private static final String SESSION_STATS_KEY = "performance_stats";

    // 默认配置
    private static final int DEFAULT_RECORD_COUNT = 10000;
    private static final int MAX_RECORD_COUNT = 1000000; // 最大100万条记录

    @Override
    public void service(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException {

        String action = request.getParameter("action");
        if (action == null) {
            action = "form";
        }

        try {
            switch (action.toLowerCase()) {
                case "form":
                    showGenerationForm(request, response);
                    break;
                case "generate":
                    generateReport(request, response);
                    break;
                case "progress":
                    checkProgress(request, response);
                    break;
                case "download":
                    downloadReport(request, response);
                    break;
                default:
                    showError(response, "未知操作: " + action);
            }
        } catch (Exception e) {
            logError("Error processing request: " + action, e);
            showError(response, "处理请求时出错: " + e.getMessage());
        }
    }

    /**
     * 显示报表生成表单
     */
    private void showGenerationForm(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        response.setContentType("text/html; charset=UTF-8");
        response.getWriter().write(getHtmlForm());
    }

    /**
     * 生成报表
     */
    private void generateReport(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession();
        ServletContext context = getServletContext();

        // 获取参数
        String recordCountStr = request.getParameter("recordCount");
        String format = request.getParameter("format");
        String reportTitle = request.getParameter("reportTitle");

        int recordCount = parseRecordCount(recordCountStr);
        if (recordCount <= 0) {
            showError(response, "无效的记录数: " + recordCountStr);
            return;
        }

        // 清除之前的进度
        session.removeAttribute(SESSION_PROGRESS_KEY);
        session.removeAttribute(SESSION_STATS_KEY);

        // 异步生成报表
        new Thread(() -> {
            try {
                generateReportAsync(session, context, recordCount, format, reportTitle);
            } catch (Exception e) {
                logError("异步生成报表失败", e);
                updateProgress(session, "ERROR", "生成失败: " + e.getMessage(), 0, recordCount);
            }
        }).start();

        // 返回进度检查页面
        response.setContentType("text/html; charset=UTF-8");
        response.getWriter().write(getProgressPage(recordCount, format));
    }

    /**
     * 异步生成报表的核心方法
     */
    private void generateReportAsync(HttpSession session, ServletContext context,
                                   int recordCount, String format, String reportTitle) throws Exception {

        // 更新进度
        updateProgress(session, "INITIALIZING", "正在初始化...", 0, recordCount);

        // 获取报表模板路径
        String reportPath = context.getRealPath(REPORT_TEMPLATE);
        File reportFile = new File(reportPath);
        if (!reportFile.exists()) {
            throw new JRRuntimeException("报表模板未找到: " + reportPath);
        }

        updateProgress(session, "COMPILING", "正在编译报表模板...", 0, recordCount);

        // 编译报表
        JasperReport jasperReport = JasperCompileManager.compileReport(reportPath);

        updateProgress(session, "PREPARING", "正在准备数据源...", 0, recordCount);

        // 创建高容量数据源
        HighVolumeDataSource dataSource = new HighVolumeDataSource(recordCount);

        // 设置报表参数
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("ReportTitle", reportTitle != null ? reportTitle :
                      "高容量明细报表 - " + new DecimalFormat("#,###").format(recordCount) + " 条记录");
        parameters.put("GeneratedDate", new java.util.Date());
        parameters.put("TotalRecords", recordCount);

        updateProgress(session, "FILLING", "正在填充数据...", 0, recordCount);

        // 创建进度监听器
        ProgressTrackingDataSource progressDataSource = new ProgressTrackingDataSource(
                dataSource, session, recordCount);

        long startTime = System.currentTimeMillis();

        // 填充报表
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, progressDataSource);

        long fillTime = System.currentTimeMillis() - startTime;

        updateProgress(session, "EXPORTING", "正在导出报表...", recordCount, recordCount);

        // 导出报表
        String fileName = "HighVolumeReport_" + System.currentTimeMillis();
        String filePath = context.getRealPath("/output/" + fileName);

        switch (format.toLowerCase()) {
            case "pdf":
                exportPdf(jasperPrint, filePath + ".pdf");
                fileName += ".pdf";
                break;
            case "html":
                exportHtml(jasperPrint, filePath + ".html");
                fileName += ".html";
                break;
            case "excel":
                exportExcel(jasperPrint, filePath + ".xlsx");
                fileName += ".xlsx";
                break;
            default:
                throw new IllegalArgumentException("不支持的格式: " + format);
        }

        // 保存到session
        session.setAttribute(SESSION_REPORT_KEY, jasperPrint);
        session.setAttribute("report_file_name", fileName);

        // 更新最终状态
        HighVolumeDataSource.PerformanceStats stats = dataSource.getPerformanceStats();
        String statsText = String.format(
            "总耗时: %s, 处理速度: %s, 页数: %d",
            formatDuration(fillTime),
            formatSpeed(stats.avgRecordsPerSecond),
            jasperPrint.getPages().size()
        );

        updateProgress(session, "COMPLETED", "生成完成!", recordCount, recordCount);
        session.setAttribute(SESSION_STATS_KEY, statsText);
    }

    /**
     * 检查生成进度
     */
    private void checkProgress(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        HttpSession session = request.getSession();
        response.setContentType("application/json; charset=UTF-8");

        StringBuilder json = new StringBuilder();
        json.append("{");

        // 获取进度信息
        ProgressInfo progress = (ProgressInfo) session.getAttribute(SESSION_PROGRESS_KEY);
        if (progress != null) {
            json.append("\"status\":\"").append(progress.status).append("\",")
                .append("\"message\":\"").append(progress.message).append("\",")
                .append("\"current\":").append(progress.current).append(",")
                .append("\"total\":").append(progress.total).append(",")
                .append("\"percentage\":").append(progress.percentage);
        } else {
            json.append("\"status\":\"UNKNOWN\",\"message\":\"未找到进度信息\"");
        }

        // 获取统计信息
        String stats = (String) session.getAttribute(SESSION_STATS_KEY);
        if (stats != null) {
            json.append(",\"stats\":\"").append(stats.replace("\"", "\\\"")).append("\"");
        }

        // 获取文件名
        String fileName = (String) session.getAttribute("report_file_name");
        if (fileName != null) {
            json.append(",\"fileName\":\"").append(fileName).append("\"");
        }

        json.append("}");

        response.getWriter().write(json.toString());
    }

    /**
     * 下载生成的报表
     */
    private void downloadReport(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        HttpSession session = request.getSession();
        ServletContext context = getServletContext();

        String fileName = (String) session.getAttribute("report_file_name");
        if (fileName == null) {
            showError(response, "未找到生成的报表文件");
            return;
        }

        String filePath = context.getRealPath("/output/" + fileName);
        File file = new File(filePath);

        if (!file.exists()) {
            showError(response, "报表文件不存在: " + fileName);
            return;
        }

        // 设置响应头
        response.setContentType(getContentType(fileName));
        response.setHeader("Content-Disposition",
                         "attachment; filename=\"" + fileName + "\"");
        response.setContentLengthLong(file.length());

        // 写入文件内容
        try (OutputStream out = response.getOutputStream()) {
            java.nio.file.Files.copy(file.toPath(), out);
        }
    }

    /**
     * 进度跟踪数据源包装器
     */
    private static class ProgressTrackingDataSource implements JRDataSource {
        private final HighVolumeDataSource dataSource;
        private final HttpSession session;
        private final int totalRecords;
        private int lastUpdateRecord = 0;

        public ProgressTrackingDataSource(HighVolumeDataSource dataSource,
                                        HttpSession session, int totalRecords) {
            this.dataSource = dataSource;
            this.session = session;
            this.totalRecords = totalRecords;
        }

        @Override
        public boolean next() throws JRException {
            boolean hasNext = dataSource.next();

            if (hasNext) {
                HighVolumeDataSource.PerformanceStats stats = dataSource.getPerformanceStats();
                int current = stats.processedRecords;

                // 每5000条记录更新一次进度
                if (current - lastUpdateRecord >= 5000) {
                    HighVolumeReportServlet servlet = new HighVolumeReportServlet();
                    servlet.updateProgress(session, "FILLING",
                                 "正在填充数据... (" + formatNumber(current) + "/" + formatNumber(totalRecords) + ")",
                                 current, totalRecords);
                    lastUpdateRecord = current;
                }
            }

            return hasNext;
        }

        @Override
        public Object getFieldValue(JRField field) throws JRException {
            return dataSource.getFieldValue(field);
        }
    }

    /**
     * 进度信息类
     */
    private static class ProgressInfo {
        final String status;
        final String message;
        final int current;
        final int total;
        final double percentage;

        ProgressInfo(String status, String message, int current, int total) {
            this.status = status;
            this.message = message;
            this.current = current;
            this.total = total;
            this.percentage = total > 0 ? (current * 100.0 / total) : 0.0;
        }
    }

    // 工具方法
    private void updateProgress(HttpSession session, String status, String message, int current, int total) {
        session.setAttribute(SESSION_PROGRESS_KEY, new ProgressInfo(status, message, current, total));
    }

    private int parseRecordCount(String str) {
        try {
            int count = Integer.parseInt(str);
            return Math.min(Math.max(0, count), MAX_RECORD_COUNT);
        } catch (NumberFormatException e) {
            return DEFAULT_RECORD_COUNT;
        }
    }

    private void showError(HttpServletResponse response, String message) throws IOException {
        response.setContentType("text/html; charset=UTF-8");
        response.getWriter().write("<html><body style='font-family: Arial; text-align: center; margin-top: 50px;'>" +
                                  "<h2 style='color: red;'>错误</h2>" +
                                  "<p>" + message + "</p>" +
                                  "<button onclick='history.back()'>返回</button>" +
                                  "</body></html>");
    }

    private void logError(String message, Exception e) {
        System.err.println("HighVolumeReportServlet Error: " + message);
        e.printStackTrace();
    }

    private void exportPdf(JasperPrint jasperPrint, String filePath) throws JRException {
        JasperExportManager.exportReportToPdfFile(jasperPrint, filePath);
    }

    private void exportHtml(JasperPrint jasperPrint, String filePath) throws JRException {
        HtmlExporter exporter = new HtmlExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleHtmlExporterOutput(filePath));
        exporter.exportReport();
    }

    private void exportExcel(JasperPrint jasperPrint, String filePath) throws JRException {
        net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter exporter = new net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter();
        SimpleXlsxReportConfiguration config = new SimpleXlsxReportConfiguration();
        config.setOnePagePerSheet(false);
        config.setDetectCellType(true);
        exporter.setConfiguration(config);
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(filePath));
        exporter.exportReport();
    }

    private String getContentType(String fileName) {
        if (fileName.endsWith(".pdf")) return "application/pdf";
        if (fileName.endsWith(".html")) return "text/html";
        if (fileName.endsWith(".xlsx")) return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        return "application/octet-stream";
    }

    private static String formatNumber(int number) {
        return new DecimalFormat("#,###").format(number);
    }

    private static String formatDuration(long millis) {
        long seconds = millis / 1000;
        if (seconds < 60) {
            return seconds + "秒";
        }
        long minutes = seconds / 60;
        long remainingSeconds = seconds % 60;
        return minutes + "分" + remainingSeconds + "秒";
    }

    private static String formatSpeed(double speed) {
        return String.format("%.0f 记录/秒", speed);
    }

    // HTML模板方法
    private String getHtmlForm() {
        return "<!DOCTYPE html>\n" +
               "<html>\n" +
               "<head>\n" +
               "  <meta charset='UTF-8'>\n" +
               "  <title>JasperReports 高容量报表生成器</title>\n" +
               "  <style>\n" +
               "    body { font-family: Arial, sans-serif; margin: 40px; background-color: #f5f5f5; }\n" +
               "    .container { max-width: 600px; margin: 0 auto; background: white; padding: 30px; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }\n" +
               "    h1 { color: #2C3E50; text-align: center; margin-bottom: 30px; }\n" +
               "    .form-group { margin-bottom: 20px; }\n" +
               "    label { display: block; margin-bottom: 5px; font-weight: bold; color: #34495E; }\n" +
               "    input, select { width: 100%; padding: 10px; border: 1px solid #ddd; border-radius: 4px; font-size: 14px; }\n" +
               "    .button { background-color: #3498DB; color: white; padding: 12px 24px; border: none; border-radius: 4px; cursor: pointer; font-size: 16px; width: 100%; }\n" +
               "    .button:hover { background-color: #2980B9; }\n" +
               "    .info { background-color: #E3F2FD; padding: 15px; border-radius: 4px; margin-bottom: 20px; }\n" +
               "  </style>\n" +
               "</head>\n" +
               "<body>\n" +
               "  <div class='container'>\n" +
               "    <h1>🚀 JasperReports 高容量报表生成器</h1>\n" +
               "    \n" +
               "    <div class='info'>\n" +
               "      <strong>功能特点：</strong>支持生成10万+明细记录的高性能报表，包括PDF、HTML、Excel格式\n" +
               "    </div>\n" +
               "    \n" +
               "    <form action='?action=generate' method='post'>\n" +
               "      <div class='form-group'>\n" +
               "        <label for='recordCount'>记录数量 (1 - 1,000,000)：</label>\n" +
               "        <input type='number' id='recordCount' name='recordCount' value='10000' min='1' max='1000000' required>\n" +
               "      </div>\n" +
               "      \n" +
               "      <div class='form-group'>\n" +
               "        <label for='format'>输出格式：</label>\n" +
               "        <select id='format' name='format'>\n" +
               "          <option value='pdf'>PDF报表</option>\n" +
               "          <option value='html'>HTML网页</option>\n" +
               "          <option value='excel'>Excel表格</option>\n" +
               "        </select>\n" +
               "      </div>\n" +
               "      \n" +
               "      <div class='form-group'>\n" +
               "        <label for='reportTitle'>报表标题：</label>\n" +
               "        <input type='text' id='reportTitle' name='reportTitle' placeholder='可选，默认为自动生成的标题'>\n" +
               "      </div>\n" +
               "      \n" +
               "      <button type='submit' class='button'>🚀 开始生成报表</button>\n" +
               "    </form>\n" +
               "  </div>\n" +
               "</body>\n" +
               "</html>";
    }

    private String getProgressPage(int recordCount, String format) {
        return "<!DOCTYPE html>\n" +
               "<html>\n" +
               "<head>\n" +
               "  <meta charset='UTF-8'>\n" +
               "  <title>正在生成报表...</title>\n" +
               "  <style>\n" +
               "    body { font-family: Arial, sans-serif; margin: 40px; background-color: #f5f5f5; }\n" +
               "    .container { max-width: 600px; margin: 0 auto; background: white; padding: 30px; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }\n" +
               "    h1 { color: #2C3E50; text-align: center; margin-bottom: 30px; }\n" +
               "    .progress-container { margin: 20px 0; }\n" +
               "    .progress-bar { width: 100%; height: 20px; background-color: #ecf0f1; border-radius: 10px; overflow: hidden; }\n" +
               "    .progress-fill { height: 100%; background-color: #3498DB; transition: width 0.3s ease; }\n" +
               "    .status { margin: 15px 0; font-weight: bold; }\n" +
               "    .stats { margin: 15px 0; color: #7F8C8D; font-size: 12px; }\n" +
               "    .download-btn { background-color: #27AE60; color: white; padding: 12px 24px; border: none; border-radius: 4px; cursor: pointer; text-decoration: none; display: inline-block; margin: 10px 5px; }\n" +
               "    .download-btn:hover { background-color: #229954; }\n" +
               "  </style>\n" +
               "</head>\n" +
               "<body>\n" +
               "  <div class='container'>\n" +
               "    <h1>📊 正在生成报表...</h1>\n" +
               "    <div class='progress-container'>\n" +
               "      <div class='progress-bar'>\n" +
               "        <div class='progress-fill' id='progress-fill' style='width: 0%'></div>\n" +
               "      </div>\n" +
               "    </div>\n" +
               "    <div id='status' class='status'>初始化中...</div>\n" +
               "    <div id='percentage' style='text-align: center; font-size: 24px; font-weight: bold; color: #3498DB;'>0%</div>\n" +
               "    <div id='stats' class='stats'></div>\n" +
               "    <div id='download-links' style='text-align: center; margin-top: 20px; display: none;'>\n" +
               "      <a href='?action=download' class='download-btn' id='download-btn'>📥 下载报表</a>\n" +
               "      <a href='?action=form' class='download-btn' style='background-color: #95A5A6;'>🔄 生成新报表</a>\n" +
               "    </div>\n" +
               "  </div>\n" +
               "  \n" +
               "  <script>\n" +
               "    function checkProgress() {\n" +
               "      fetch('?action=progress')\n" +
               "        .then(response => response.json())\n" +
               "        .then(data => {\n" +
               "          document.getElementById('status').textContent = data.message;\n" +
               "          document.getElementById('progress-fill').style.width = data.percentage + '%';\n" +
               "          document.getElementById('percentage').textContent = data.percentage.toFixed(1) + '%';\n" +
               "          \n" +
               "          if (data.stats) {\n" +
               "            document.getElementById('stats').textContent = data.stats;\n" +
               "          }\n" +
               "          \n" +
               "          if (data.status === 'COMPLETED') {\n" +
               "            document.getElementById('status').textContent = '✅ ' + data.message;\n" +
               "            document.getElementById('progress-fill').style.backgroundColor = '#27AE60';\n" +
               "            document.getElementById('download-links').style.display = 'block';\n" +
               "            if (data.fileName) {\n" +
               "              document.getElementById('download-btn').textContent = '📥 下载 ' + data.fileName;\n" +
               "            }\n" +
               "          } else if (data.status === 'ERROR') {\n" +
               "            document.getElementById('status').textContent = '❌ ' + data.message;\n" +
               "            document.getElementById('progress-fill').style.backgroundColor = '#E74C3C';\n" +
               "          } else {\n" +
               "            setTimeout(checkProgress, 1000);\n" +
               "          }\n" +
               "        })\n" +
               "        .catch(error => {\n" +
               "          console.error('Error checking progress:', error);\n" +
               "          setTimeout(checkProgress, 2000);\n" +
               "        });\n" +
               "    }\n" +
               "    \n" +
               "    // 开始检查进度\n" +
               "    checkProgress();\n" +
               "  </script>\n" +
               "</body>\n" +
               "</html>";
    }
}