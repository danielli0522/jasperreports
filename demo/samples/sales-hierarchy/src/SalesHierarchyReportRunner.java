package net.sf.jasperreports.samples.saleshierarchy;

import net.sf.jasperreports.engine.*;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * 销售区域层次报表生成器
 *
 * @author JasperReports Examples
 */
public class SalesHierarchyReportRunner {

    private static final String REPORT_TEMPLATE = "reports/SalesHierarchyReport.jrxml";
    private static final String OUTPUT_DIR = "output/";
    private static final String REPORT_NAME = "SalesHierarchyReport";

    public static void main(String[] args) {
        try {
            System.out.println("===========================================");
            System.out.println("  JasperReports 销售区域层次分析报表");
            System.out.println("===========================================");

            // 创建输出目录
            createOutputDirectory();

            // 创建数据源
            SalesHierarchyDataSource dataSource = new SalesHierarchyDataSource();
            System.out.println("📊 数据统计: " + dataSource.getStatistics());

            // 编译报表模板
            System.out.println("\n🔨 编译报表模板...");
            JasperReport jasperReport = compileReport(REPORT_TEMPLATE);

            // 填充报表数据
            System.out.println("📝 填充报表数据...");
            JasperPrint jasperPrint = fillReport(jasperReport, dataSource);

            // 导出多种格式
            System.out.println("📄 导出报表文件...");
            exportToPdf(jasperPrint);
            exportToHtml(jasperPrint);

            System.out.println("\n✅ 报表生成完成！");
            System.out.println("📁 输出目录: " + new File(OUTPUT_DIR).getAbsolutePath());
            System.out.println("\n📋 生成的文件:");
            System.out.println("  • " + REPORT_NAME + ".pdf - PDF格式（支持书签导航）");
            System.out.println("  • " + REPORT_NAME + ".html - HTML格式（支持锚点导航）");

        } catch (Exception e) {
            System.err.println("❌ 报表生成失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 创建输出目录
     */
    private static void createOutputDirectory() {
        File outputDir = new File(OUTPUT_DIR);
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }
    }

    /**
     * 编译报表模板
     */
    private static JasperReport compileReport(String templatePath) throws JRException {
        File templateFile = new File(templatePath);
        if (!templateFile.exists()) {
            throw new RuntimeException("报表模板文件不存在: " + templatePath);
        }

        String compiledPath = templatePath.replace(".jrxml", ".jasper");
        File compiledFile = new File(compiledPath);

        // 如果已编译的文件不存在或模板文件更新了，则重新编译
        if (!compiledFile.exists() || templateFile.lastModified() > compiledFile.lastModified()) {
            System.out.println("   正在编译: " + templatePath);
            JasperCompileManager.compileReportToFile(templatePath, compiledPath);
        } else {
            System.out.println("   使用已编译的模板: " + compiledPath);
        }

        return JasperCompileManager.compileReport(templatePath);
    }

    /**
     * 填充报表数据
     */
    private static JasperPrint fillReport(JasperReport jasperReport, SalesHierarchyDataSource dataSource) throws JRException {
        Map<String, Object> parameters = new HashMap<>();

        // 添加报表参数
        parameters.put("REPORT_TITLE", "销售区域层次分析报表");
        parameters.put("GENERATED_DATE", new java.util.Date());
        parameters.put("COMPANY_NAME", "示例零售集团");

        // 直接使用数据源
        return JasperFillManager.fillReport(jasperReport, parameters, dataSource);
    }

    /**
     * 导出为PDF格式
     */
    private static void exportToPdf(JasperPrint jasperPrint) throws JRException {
        String filePath = OUTPUT_DIR + REPORT_NAME + ".pdf";

        JasperExportManager.exportReportToPdfFile(jasperPrint, filePath);

        System.out.println("   ✅ PDF导出完成: " + filePath);
    }

    /**
     * 导出为HTML格式
     */
    private static void exportToHtml(JasperPrint jasperPrint) throws JRException {
        String filePath = OUTPUT_DIR + REPORT_NAME + ".html";

        JasperExportManager.exportReportToHtmlFile(jasperPrint, filePath);

        System.out.println("   ✅ HTML导出完成: " + filePath);
    }

    /**
     * 生成带参数的报表
     */
    public static void generateReportWithParameters(Map<String, Object> parameters) throws JRException {
        try {
            createOutputDirectory();

            SalesHierarchyDataSource dataSource = new SalesHierarchyDataSource();
            JasperReport jasperReport = compileReport(REPORT_TEMPLATE);

            // 合并默认参数和用户参数
            Map<String, Object> allParameters = new HashMap<>();
            allParameters.put("REPORT_TITLE", "销售区域层次分析报表");
            allParameters.put("GENERATED_DATE", new java.util.Date());
            allParameters.put("COMPANY_NAME", "示例零售集团");
            allParameters.putAll(parameters);

            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, allParameters, dataSource);

            // 导出报表
            exportToPdf(jasperPrint);
            exportToHtml(jasperPrint);

        } catch (Exception e) {
            throw new JRException("生成参数化报表失败", e);
        }
    }
}