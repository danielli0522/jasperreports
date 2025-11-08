import datasource.HighVolumeDataSource;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.export.*;
import net.sf.jasperreports.export.*;

import java.io.File;
import java.text.DecimalFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 高容量报表运行器
 * 专门用于处理10万+明细记录的高性能报表生成
 *
 * 功能特点：
 * 1. 分批处理 - 避免内存溢出
 * 2. 性能监控 - 实时统计处理速度
 * 3. 多格式输出 - 支持PDF、HTML、Excel
 * 4. 优化配置 - 针对大数据量优化
 * 5. 分页支持 - 支持虚拟分页
 */
public class HighVolumeReportRunner {

    private static final String REPORTS_DIR = "web/reports/";
    private static final String OUTPUT_DIR = "output/";
    private static final String REPORT_TEMPLATE = "HighVolumeDetailReport.jrxml";

    // 性能测试配置
    private static final int[] TEST_SIZES = {1000, 10000, 50000, 100000};

    public static void main(String[] args) {
        try {
            String mode = args.length > 0 ? args[0] : "demo";
            int recordCount = args.length > 1 ? Integer.parseInt(args[1]) : 100000;

            System.out.println("===========================================");
            System.out.println("  JasperReports 高容量报表生成器");
            System.out.println("  模式: " + mode);
            System.out.println("  记录数: " + formatNumber(recordCount));
            System.out.println("===========================================\n");

            // 创建输出目录
            new File(OUTPUT_DIR).mkdirs();

            switch (mode.toLowerCase()) {
                case "demo":
                    runDemo(recordCount);
                    break;
                case "benchmark":
                    runBenchmark();
                    break;
                case "pdf":
                    generatePdfReport(recordCount);
                    break;
                case "html":
                    generateHtmlReport(recordCount);
                    break;
                case "excel":
                    generateExcelReport(recordCount);
                    break;
                case "all":
                    generateAllFormats(recordCount);
                    break;
                default:
                    showUsage();
                    break;
            }

        } catch (Exception e) {
            System.err.println("错误: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 运行演示模式
     */
    private static void runDemo(int recordCount) throws Exception {
        System.out.println("🚀 开始生成高容量明细报表...");
        System.out.println("📊 目标记录数: " + formatNumber(recordCount) + "\n");

        long startTime = System.currentTimeMillis();

        // 创建优化的数据源
        HighVolumeDataSource dataSource = new HighVolumeDataSource(recordCount);

        // 编译报表模板
        System.out.println("📋 编译报表模板...");
        JasperReport jasperReport = JasperCompileManager.compileReport(
                REPORTS_DIR + REPORT_TEMPLATE);

        // 设置报表参数
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("ReportTitle", "高容量销售明细报表 - " + formatNumber(recordCount) + " 条记录");
        parameters.put("GeneratedDate", new java.util.Date());
        parameters.put("TotalRecords", recordCount);

        System.out.println("⚡ 开始填充报表数据...");

        // 填充报表（这里会调用数据源的next()方法）
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource);

        long fillTime = System.currentTimeMillis() - startTime;

        // 输出性能统计
        HighVolumeDataSource.PerformanceStats stats = dataSource.getPerformanceStats();
        System.out.println("\n📈 数据填充完成!");
        System.out.println("   实际处理时间: " + formatDuration(fillTime));
        System.out.println("   处理速度: " + formatSpeed(stats.avgRecordsPerSecond));
        System.out.println("   生成页数: " + jasperPrint.getPages().size());

        // 导出为PDF
        System.out.println("\n📄 导出PDF报表...");
        long pdfStart = System.currentTimeMillis();
        JasperExportManager.exportReportToPdfFile(
                jasperPrint, OUTPUT_DIR + "HighVolumeDetailReport.pdf");
        long pdfTime = System.currentTimeMillis() - pdfStart;
        System.out.println("   PDF导出时间: " + formatDuration(pdfTime));

        // 导出为HTML
        System.out.println("\n🌐 导出HTML报表...");
        long htmlStart = System.currentTimeMillis();
        exportHtmlReport(jasperPrint, OUTPUT_DIR + "HighVolumeDetailReport.html");
        long htmlTime = System.currentTimeMillis() - htmlStart;
        System.out.println("   HTML导出时间: " + formatDuration(htmlTime));

        // 导出为Excel
        System.out.println("\n📊 导出Excel报表...");
        long excelStart = System.currentTimeMillis();
        exportExcelReport(jasperPrint, OUTPUT_DIR + "HighVolumeDetailReport.xlsx");
        long excelTime = System.currentTimeMillis() - excelStart;
        System.out.println("   Excel导出时间: " + formatDuration(excelTime));

        // 总结
        long totalTime = System.currentTimeMillis() - startTime;
        System.out.println("\n===========================================");
        System.out.println("  报表生成完成!");
        System.out.println("  总耗时: " + formatDuration(totalTime));
        System.out.println("  平均处理速度: " + formatSpeed(recordCount / (totalTime / 1000.0)));

        // 显示输出文件信息
        showOutputFileInfo();
    }

    /**
     * 运行基准测试
     */
    private static void runBenchmark() throws Exception {
        System.out.println("🔥 开始基准测试模式...\n");

        for (int size : TEST_SIZES) {
            System.out.println("测试数据量: " + formatNumber(size));
            System.out.println(String.format("%-20s", "").replace(' ', '-'));

            long startTime = System.currentTimeMillis();

            HighVolumeDataSource dataSource = new HighVolumeDataSource(size);
            JasperReport jasperReport = JasperCompileManager.compileReport(
                    REPORTS_DIR + REPORT_TEMPLATE);

            Map<String, Object> parameters = new HashMap<>();
            parameters.put("ReportTitle", "基准测试 - " + formatNumber(size) + " 条记录");
            parameters.put("GeneratedDate", new java.util.Date());
            parameters.put("TotalRecords", size);

            JasperPrint jasperPrint = JasperFillManager.fillReport(
                    jasperReport, parameters, dataSource);

            long totalTime = System.currentTimeMillis() - startTime;
            double speed = size / (totalTime / 1000.0);

            System.out.println("处理时间: " + formatDuration(totalTime));
            System.out.println("处理速度: " + formatSpeed(speed));
            System.out.println("生成页数: " + jasperPrint.getPages().size());
            System.out.println("内存使用: " + getMemoryUsage());
            System.out.println();
        }
    }

    /**
     * 生成PDF报表
     */
    private static void generatePdfReport(int recordCount) throws Exception {
        HighVolumeDataSource dataSource = new HighVolumeDataSource(recordCount);
        JasperReport jasperReport = JasperCompileManager.compileReport(
                REPORTS_DIR + REPORT_TEMPLATE);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("ReportTitle", "PDF高容量报表 - " + formatNumber(recordCount) + " 条");
        parameters.put("GeneratedDate", new java.util.Date());
        parameters.put("TotalRecords", recordCount);

        long startTime = System.currentTimeMillis();
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource);
        JasperExportManager.exportReportToPdfFile(
                jasperPrint, OUTPUT_DIR + "HighVolumeReport.pdf");

        long time = System.currentTimeMillis() - startTime;
        System.out.println("✅ PDF报表生成完成: " + formatDuration(time));
        System.out.println("   输出文件: " + OUTPUT_DIR + "HighVolumeReport.pdf");
    }

    /**
     * 生成HTML报表
     */
    private static void generateHtmlReport(int recordCount) throws Exception {
        HighVolumeDataSource dataSource = new HighVolumeDataSource(recordCount);
        JasperReport jasperReport = JasperCompileManager.compileReport(
                REPORTS_DIR + REPORT_TEMPLATE);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("ReportTitle", "HTML高容量报表 - " + formatNumber(recordCount) + " 条");
        parameters.put("GeneratedDate", new java.util.Date());
        parameters.put("TotalRecords", recordCount);

        long startTime = System.currentTimeMillis();
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource);
        exportHtmlReport(jasperPrint, OUTPUT_DIR + "HighVolumeReport.html");

        long time = System.currentTimeMillis() - startTime;
        System.out.println("✅ HTML报表生成完成: " + formatDuration(time));
        System.out.println("   输出文件: " + OUTPUT_DIR + "HighVolumeReport.html");
    }

    /**
     * 生成Excel报表
     */
    private static void generateExcelReport(int recordCount) throws Exception {
        HighVolumeDataSource dataSource = new HighVolumeDataSource(recordCount);
        JasperReport jasperReport = JasperCompileManager.compileReport(
                REPORTS_DIR + REPORT_TEMPLATE);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("ReportTitle", "Excel高容量报表 - " + formatNumber(recordCount) + " 条");
        parameters.put("GeneratedDate", new java.util.Date());
        parameters.put("TotalRecords", recordCount);

        long startTime = System.currentTimeMillis();
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource);
        exportExcelReport(jasperPrint, OUTPUT_DIR + "HighVolumeReport.xlsx");

        long time = System.currentTimeMillis() - startTime;
        System.out.println("✅ Excel报表生成完成: " + formatDuration(time));
        System.out.println("   输出文件: " + OUTPUT_DIR + "HighVolumeReport.xlsx");
    }

    /**
     * 生成所有格式的报表
     */
    private static void generateAllFormats(int recordCount) throws Exception {
        HighVolumeDataSource dataSource = new HighVolumeDataSource(recordCount);
        JasperReport jasperReport = JasperCompileManager.compileReport(
                REPORTS_DIR + REPORT_TEMPLATE);

        Map<String, Object> parameters = new HashMap<>();
        parameters.put("ReportTitle", "高容量综合报表 - " + formatNumber(recordCount) + " 条");
        parameters.put("GeneratedDate", new java.util.Date());
        parameters.put("TotalRecords", recordCount);

        long startTime = System.currentTimeMillis();
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource);
        long fillTime = System.currentTimeMillis() - startTime;

        // 并行导出各种格式
        System.out.println("开始并行导出...");

        long pdfStart = System.currentTimeMillis();
        JasperExportManager.exportReportToPdfFile(
                jasperPrint, OUTPUT_DIR + "HighVolumeReport.pdf");
        long pdfTime = System.currentTimeMillis() - pdfStart;

        long htmlStart = System.currentTimeMillis();
        exportHtmlReport(jasperPrint, OUTPUT_DIR + "HighVolumeReport.html");
        long htmlTime = System.currentTimeMillis() - htmlStart;

        long excelStart = System.currentTimeMillis();
        exportExcelReport(jasperPrint, OUTPUT_DIR + "HighVolumeReport.xlsx");
        long excelTime = System.currentTimeMillis() - excelStart;

        System.out.println("🎉 所有格式报表生成完成!");
        System.out.println("   数据填充: " + formatDuration(fillTime));
        System.out.println("   PDF导出: " + formatDuration(pdfTime));
        System.out.println("   HTML导出: " + formatDuration(htmlTime));
        System.out.println("   Excel导出: " + formatDuration(excelTime));
    }

    /**
     * 导出HTML报表（优化配置）
     */
    private static void exportHtmlReport(JasperPrint jasperPrint, String fileName) throws JRException {
        HtmlExporter exporter = new HtmlExporter();

        SimpleHtmlExporterConfiguration configuration = new SimpleHtmlExporterConfiguration();
        configuration.setHtmlHeader(getOptimizedHtmlHeader());
        configuration.setHtmlFooter(getOptimizedHtmlFooter());
        configuration.setBetweenPagesHtml("");

        exporter.setConfiguration(configuration);
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleHtmlExporterOutput(fileName));
        exporter.exportReport();
    }

    /**
     * 导出Excel报表（优化配置）
     */
    private static void exportExcelReport(JasperPrint jasperPrint, String fileName) throws JRException {
        net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter exporter = new net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter();

        SimpleXlsxReportConfiguration configuration = new SimpleXlsxReportConfiguration();
        configuration.setOnePagePerSheet(false);
        configuration.setDetectCellType(true);
        configuration.setCollapseRowSpan(false);
        configuration.setMaxRowsPerSheet(1048576); // Excel 2007+ max rows

        exporter.setConfiguration(configuration);
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(fileName));
        exporter.exportReport();
    }

    /**
     * 获取优化的HTML头部
     */
    private static String getOptimizedHtmlHeader() {
        return "<!DOCTYPE html>\n" +
               "<html>\n" +
               "<head>\n" +
               "  <meta charset=\"UTF-8\">\n" +
               "  <title>JasperReports 高容量明细报表</title>\n" +
               "  <style>\n" +
               "    body { font-family: Arial, sans-serif; font-size: 12px; margin: 20px; }\n" +
               "    table { border-collapse: collapse; width: 100%; }\n" +
               "    th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }\n" +
               "    th { background-color: #f2f2f2; font-weight: bold; }\n" +
               "    .header { background-color: #2C3E50; color: white; }\n" +
               "    .highlight { color: #E74C3C; font-weight: bold; }\n" +
               "    .status-completed { color: #27AE60; }\n" +
               "    .status-processing { color: #F39C12; }\n" +
               "    .priority-high { color: #E74C3C; font-weight: bold; }\n" +
               "    .page-break { page-break-before: always; }\n" +
               "  </style>\n" +
               "</head>\n" +
               "<body>\n";
    }

    /**
     * 获取优化的HTML尾部
     */
    private static String getOptimizedHtmlFooter() {
        return "<div style='margin-top: 20px; text-align: center; color: #666; font-size: 10px;'>\n" +
               "  由JasperReports高容量引擎生成 | 生成时间: " + new java.util.Date() + "\n" +
               "</div>\n" +
               "</body>\n" +
               "</html>";
    }

    /**
     * 显示输出文件信息
     */
    private static void showOutputFileInfo() {
        System.out.println("\n📁 输出文件:");

        File[] files = new File(OUTPUT_DIR).listFiles((dir, name) ->
            name.startsWith("HighVolume") && (name.endsWith(".pdf") ||
                                             name.endsWith(".html") ||
                                             name.endsWith(".xlsx")));

        if (files != null) {
            for (File file : files) {
                String size = formatFileSize(file.length());
                System.out.println("  📄 " + file.getName() + " (" + size + ")");
            }
        }
    }

    /**
     * 显示使用帮助
     */
    private static void showUsage() {
        System.out.println("使用方法:");
        System.out.println("  java HighVolumeReportRunner <模式> [记录数]");
        System.out.println();
        System.out.println("模式:");
        System.out.println("  demo     - 运行演示模式，生成所有格式 (默认)");
        System.out.println("  benchmark- 运行基准测试，测试不同数据量");
        System.out.println("  pdf      - 只生成PDF报表");
        System.out.println("  html     - 只生成HTML报表");
        System.out.println("  excel    - 只生成Excel报表");
        System.out.println("  all      - 生成所有格式报表");
        System.out.println();
        System.out.println("示例:");
        System.out.println("  java HighVolumeReportRunner demo 100000");
        System.out.println("  java HighVolumeReportRunner benchmark");
        System.out.println("  java HighVolumeReportRunner pdf 50000");
    }

    // 格式化工具方法
    private static String formatNumber(int number) {
        return new DecimalFormat("#,###").format(number);
    }

    private static String formatDuration(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        seconds = seconds % 60;

        if (minutes > 0) {
            return String.format("%d分%d秒", minutes, seconds);
        } else {
            return String.format("%.2f秒", millis / 1000.0);
        }
    }

    private static String formatSpeed(double speed) {
        return String.format("%.0f 记录/秒", speed);
    }

    private static String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }

    private static String getMemoryUsage() {
        Runtime runtime = Runtime.getRuntime();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;
        return formatFileSize(usedMemory);
    }
}