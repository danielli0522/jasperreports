package engine;

import datasource.OrderPerformanceDataSource;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.export.HtmlExporter;
import net.sf.jasperreports.engine.JRVirtualizer;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleHtmlExporterConfiguration;
import net.sf.jasperreports.export.SimpleHtmlExporterOutput;
import net.sf.jasperreports.export.SimpleHtmlReportConfiguration;
import net.sf.jasperreports.engine.util.JRLoader;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 性能评估引擎
 *
 * 核心功能：
 * 1. 管理测试生命周期
 * 2. 执行性能测试
 * 3. 记录性能指标
 * 4. 提供报表分页查看
 */
public class PerformanceEvaluator {

    // 活动的测试会话
    private static final Map<String, TestSession> activeSessions = new ConcurrentHashMap<>();

    // 报表模板路径（运行时编译 JRXML）
    private static final String REPORT_TEMPLATE = "reports/SimpleOrderReport.jrxml";

    /**
     * 启动性能测试
     *
     * @param recordCount     记录数
     * @param virtualizerType 虚拟化器类型
     * @return 测试ID
     */
    public String startTest(int recordCount, VirtualizerFactory.VirtualizerType virtualizerType) {
        String testId = generateTestId();
        TestSession session = new TestSession(testId, recordCount, virtualizerType);
        activeSessions.put(testId, session);

        System.out.println("\n========================================");
        System.out.println("启动性能测试");
        System.out.println("测试ID: " + testId);
        System.out.println("数据量: " + formatNumber(recordCount) + " 条");
        System.out.println("虚拟化: " + VirtualizerFactory.getDescription(virtualizerType));
        System.out.println("========================================\n");

        // 在后台线程执行测试
        new Thread(() -> executeTest(session)).start();

        return testId;
    }

    /**
     * 执行测试
     */
    private void executeTest(TestSession session) {
        PerformanceMetrics metrics = new PerformanceMetrics();
        metrics.setTestId(session.getTestId());
        metrics.setRecordCount(session.getRecordCount());
        metrics.setVirtualizerType(session.getVirtualizerType().name());

        JRVirtualizer virtualizer = null;

        try {
            session.setStatus(TestStatus.PREPARING);

            // 记录初始内存
            Runtime runtime = Runtime.getRuntime();
            runtime.gc();
            Thread.sleep(500); // 等待GC完成
            long initialMemory = runtime.totalMemory() - runtime.freeMemory();
            metrics.setInitialMemory(initialMemory);

            System.out.println("[测试] 初始内存: " + formatMemory(initialMemory));

            // 1. 创建数据源
            session.setStatus(TestStatus.CREATING_DATASOURCE);
            OrderPerformanceDataSource dataSource =
                new OrderPerformanceDataSource(session.getRecordCount());

            // 设置进度回调
            dataSource.setProgressCallback(progress -> {
                session.setProgress(progress);
            });

            // 2. 配置虚拟化器
            virtualizer = VirtualizerFactory.createVirtualizer(session.getVirtualizerType());

            // 3. 准备报表参数
            Map<String, Object> parameters = new HashMap<>();
            if (virtualizer != null) {
                parameters.put(JRParameter.REPORT_VIRTUALIZER, virtualizer);
            }

            // 4. 加载并编译报表模板（运行时编译）
            session.setStatus(TestStatus.LOADING_TEMPLATE);
            // 使用线程上下文类加载器来加载资源（去掉开头的 /）
            String templatePath = REPORT_TEMPLATE.startsWith("/") ?
                REPORT_TEMPLATE.substring(1) : REPORT_TEMPLATE;
            InputStream reportStream = Thread.currentThread()
                .getContextClassLoader()
                .getResourceAsStream(templatePath);

            if (reportStream == null) {
                throw new RuntimeException("找不到报表模板: " + templatePath);
            }

            System.out.println("[测试] 加载报表模板: " + templatePath);
            JasperReport jasperReport = JasperCompileManager.compileReport(reportStream);
            System.out.println("[测试] 模板编译完成");

            // 5. 填充报表
            session.setStatus(TestStatus.FILLING);
            System.out.println("\n[测试] 开始填充报表...");
            long fillStartTime = System.currentTimeMillis();

            JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource
            );

            long fillTime = System.currentTimeMillis() - fillStartTime;
            metrics.setFillTime(fillTime);
            metrics.setTotalPages(jasperPrint.getPages().size());

            System.out.println("[测试] 填充完成: " + formatTime(fillTime));
            System.out.println("[测试] 生成页数: " + formatNumber(jasperPrint.getPages().size()));

            // 记录峰值内存
            long peakMemory = runtime.totalMemory() - runtime.freeMemory();
            metrics.setPeakMemory(peakMemory);
            System.out.println("[测试] 峰值内存: " + formatMemory(peakMemory));

            // 6. 导出首页HTML
            session.setStatus(TestStatus.EXPORTING_FIRST_PAGE);
            System.out.println("\n[测试] 导出首页...");
            long firstPageStart = System.currentTimeMillis();

            String firstPageHtml = exportPage(jasperPrint, 0);

            long firstPageTime = System.currentTimeMillis() - firstPageStart;
            metrics.setFirstPageRenderTime(firstPageTime);
            System.out.println("[测试] 首页导出完成: " + formatTime(firstPageTime));

            // 7. 计算完全渲染时间（估算：实际不导出所有页面）
            // 完全渲染时间 = 填充时间 + 估算的所有页面导出时间
            long fullRenderTime = fillTime + (firstPageTime * jasperPrint.getPages().size());
            metrics.setFullRenderTime(fullRenderTime);

            // 8. 计算总耗时
            metrics.setTotalTime(fillTime + firstPageTime);

            // 9. 计算吞吐量
            double recordsPerSec = session.getRecordCount() / (fillTime / 1000.0);
            metrics.setRecordsPerSecond(recordsPerSec);

            double pagesPerSec = jasperPrint.getPages().size() / (firstPageTime / 1000.0);
            metrics.setPagesPerSecond(pagesPerSec);

            // 10. 记录最终内存
            long finalMemory = runtime.totalMemory() - runtime.freeMemory();
            metrics.setFinalMemory(finalMemory);

            // 11. 保存JasperPrint到session
            session.setJasperPrint(jasperPrint);
            session.setMetrics(metrics);
            session.setStatus(TestStatus.COMPLETED);

            // 打印结果摘要
            metrics.printSummary();

        } catch (Exception e) {
            session.setStatus(TestStatus.FAILED);
            String errorMsg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            session.setError(errorMsg);
            System.err.println("[错误] 测试失败: " + errorMsg);
            System.err.println("[错误详情] " + e.getClass().getName());
            if (e.getCause() != null) {
                System.err.println("[根本原因] " + e.getCause().getMessage());
            }
            e.printStackTrace();
        } finally {
            // 清理虚拟化器
            if (virtualizer != null) {
                VirtualizerFactory.cleanup(virtualizer);
            }
        }
    }

    /**
     * 导出单页HTML
     */
    private String exportPage(JasperPrint jasperPrint, int pageIndex) throws JRException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        HtmlExporter exporter = new HtmlExporter();

        // 配置输入
        SimpleExporterInput input = new SimpleExporterInput(jasperPrint);
        exporter.setExporterInput(input);

        // 配置输出
        SimpleHtmlExporterOutput output = new SimpleHtmlExporterOutput(outputStream);
        exporter.setExporterOutput(output);

        // 配置HTML导出参数
        SimpleHtmlExporterConfiguration configuration = new SimpleHtmlExporterConfiguration();
        configuration.setHtmlHeader("");  // 不输出完整HTML头
        configuration.setHtmlFooter("");  // 不输出HTML尾
        configuration.setBetweenPagesHtml("");
        exporter.setConfiguration(configuration);

        // 配置报表参数（指定页码）
        SimpleHtmlReportConfiguration reportConfig = new SimpleHtmlReportConfiguration();
        reportConfig.setPageIndex(pageIndex);
        exporter.setConfiguration(reportConfig);

        // 导出
        exporter.exportReport();

        try {
            return outputStream.toString("UTF-8");
        } catch (Exception e) {
            throw new JRException("转换HTML字符串失败", e);
        }
    }

    /**
     * 获取测试进度
     */
    public OrderPerformanceDataSource.ProgressInfo getProgress(String testId) {
        TestSession session = activeSessions.get(testId);
        if (session == null) {
            return null;
        }
        return session.getProgress();
    }

    /**
     * 获取测试状态
     */
    public TestStatus getStatus(String testId) {
        TestSession session = activeSessions.get(testId);
        if (session == null) {
            return null;
        }
        return session.getStatus();
    }

    /**
     * 获取测试结果
     */
    public PerformanceMetrics getResults(String testId) {
        TestSession session = activeSessions.get(testId);
        if (session == null || session.getMetrics() == null) {
            return null;
        }
        return session.getMetrics();
    }

    /**
     * 获取报表页面
     */
    public String getReportPage(String testId, int pageNumber) throws JRException {
        TestSession session = activeSessions.get(testId);
        if (session == null || session.getJasperPrint() == null) {
            return null;
        }

        JasperPrint jasperPrint = session.getJasperPrint();
        if (pageNumber < 1 || pageNumber > jasperPrint.getPages().size()) {
            throw new IllegalArgumentException("无效的页码: " + pageNumber);
        }

        return exportPage(jasperPrint, pageNumber - 1);
    }

    /**
     * 获取报表元数据
     */
    public Map<String, Object> getReportMetadata(String testId) {
        TestSession session = activeSessions.get(testId);
        if (session == null || session.getJasperPrint() == null) {
            return null;
        }

        JasperPrint jasperPrint = session.getJasperPrint();
        PerformanceMetrics metrics = session.getMetrics();

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("totalPages", jasperPrint.getPages().size());
        metadata.put("totalRecords", session.getRecordCount());
        metadata.put("recordsPerPage", session.getRecordCount() / jasperPrint.getPages().size());
        metadata.put("generatedAt", metrics != null ? metrics.getTimestamp() : System.currentTimeMillis());

        return metadata;
    }

    /**
     * 清理测试会话
     */
    public void cleanupSession(String testId) {
        activeSessions.remove(testId);
        System.out.println("[清理] 删除测试会话: " + testId);
    }

    /**
     * 生成测试ID
     */
    private String generateTestId() {
        String timestamp = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
        String random = String.format("%04d", (int) (Math.random() * 10000));
        return "test-" + timestamp + "-" + random;
    }

    /**
     * 格式化数字
     */
    private String formatNumber(int number) {
        return String.format("%,d", number);
    }

    /**
     * 格式化时间
     */
    private String formatTime(long millis) {
        if (millis < 1000) {
            return millis + " ms";
        } else {
            return String.format("%.2f s", millis / 1000.0);
        }
    }

    /**
     * 格式化内存
     */
    private String formatMemory(long bytes) {
        double mb = bytes / (1024.0 * 1024.0);
        if (mb < 1024) {
            return String.format("%.1f MB", mb);
        } else {
            return String.format("%.2f GB", mb / 1024.0);
        }
    }
}
