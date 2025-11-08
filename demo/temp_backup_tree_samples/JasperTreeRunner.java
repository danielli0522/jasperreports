import java.io.File;
import java.util.HashMap;
import java.util.Map;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.export.JRHtmlExporter;
import net.sf.jasperreports.engine.export.JRXlsxExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleHtmlExporterOutput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimpleXlsxReportConfiguration;

/**
 * JasperReports 树状报表运行器
 */
public class JasperTreeRunner {

    private static final String REPORTS_DIR = "reports/";
    private static final String OUTPUT_DIR = "output/";

    public static void main(String[] args) {
        try {
            String mode = args.length > 0 ? args[0] : "all";

            System.out.println("===========================================");
            System.out.println("  JasperReports 树状报表生成器");
            System.out.println("  模式: " + mode);
            System.out.println("===========================================\n");

            // 创建输出目录
            new File(OUTPUT_DIR).mkdirs();

            // 创建数据源
            TreeReportDataSource dataSource = new TreeReportDataSource();

            switch (mode.toLowerCase()) {
                case "compile":
                    System.out.println("编译报表模板...");
                    compileReports();
                    break;

                case "pdf":
                    System.out.println("生成PDF报表（带书签树导航）...");
                    generatePdfReport(dataSource);
                    System.out.println("   ✓ 已生成: " + OUTPUT_DIR + "TreeReport.pdf");
                    System.out.println("     提示: 使用PDF阅读器查看左侧书签面板");
                    break;

                case "html":
                    System.out.println("生成HTML报表（带锚点导航）...");
                    generateHtmlReport(dataSource);
                    System.out.println("   ✓ 已生成: " + OUTPUT_DIR + "TreeReport.html");
                    break;

                case "excel":
                    System.out.println("生成Excel报表（带行分组）...");
                    generateExcelReport(dataSource);
                    System.out.println("   ✓ 已生成: " + OUTPUT_DIR + "TreeReportExcel.xlsx");
                    System.out.println("     提示: 在Excel中点击左侧的[+]/[-]符号展开/折叠");
                    break;

                case "all":
                default:
                    System.out.println("1. 正在生成PDF报表（带书签树导航）...");
                    generatePdfReport(dataSource);
                    System.out.println("   ✓ 已生成: " + OUTPUT_DIR + "TreeReport.pdf");
                    System.out.println("     提示: 使用PDF阅读器查看左侧书签面板\n");

                    System.out.println("2. 正在生成HTML报表（带锚点导航）...");
                    dataSource.moveFirst();
                    generateHtmlReport(dataSource);
                    System.out.println("   ✓ 已生成: " + OUTPUT_DIR + "TreeReport.html\n");

                    System.out.println("3. 正在生成Excel报表（带可展开/折叠的行分组）...");
                    dataSource.moveFirst();
                    generateExcelReport(dataSource);
                    System.out.println("   ✓ 已生成: " + OUTPUT_DIR + "TreeReportExcel.xlsx");
                    System.out.println("     提示: 在Excel中点击左侧的[+]/[-]符号展开/折叠\n");

                    System.out.println("===========================================");
                    System.out.println("  所有JasperReports报表生成完成!");
                    System.out.println("===========================================");
                    System.out.println("\n查看报表文件:");
                    System.out.println("  - PDF:   " + new File(OUTPUT_DIR + "TreeReport.pdf").getAbsolutePath());
                    System.out.println("  - HTML:  " + new File(OUTPUT_DIR + "TreeReport.html").getAbsolutePath());
                    System.out.println("  - Excel: " + new File(OUTPUT_DIR + "TreeReportExcel.xlsx").getAbsolutePath());
                    break;
            }

        } catch (Exception e) {
            System.err.println("错误: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 编译报表模板
     */
    private static void compileReports() throws JRException {
        System.out.println("编译 SimpleTreeReport.jrxml...");
        JasperCompileManager.compileReportToFile(
            REPORTS_DIR + "SimpleTreeReport.jrxml",
            OUTPUT_DIR + "SimpleTreeReport.jasper");
        System.out.println("   ✓ 已编译: " + OUTPUT_DIR + "SimpleTreeReport.jasper");
    }

    /**
     * 生成PDF报表（带书签树）
     */
    private static void generatePdfReport(TreeReportDataSource dataSource) throws JRException {
        // 编译报表
        JasperReport jasperReport = JasperCompileManager.compileReport(
                REPORTS_DIR + "SimpleTreeReport.jrxml");

        // 填充报表
        Map<String, Object> parameters = new HashMap<>();
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource);

        // 导出为PDF
        JasperExportManager.exportReportToPdfFile(
                jasperPrint, OUTPUT_DIR + "TreeReport.pdf");
    }

    /**
     * 生成HTML报表
     */
    private static void generateHtmlReport(TreeReportDataSource dataSource) throws JRException {
        // 编译报表
        JasperReport jasperReport = JasperCompileManager.compileReport(
                REPORTS_DIR + "SimpleTreeReport.jrxml");

        // 填充报表
        Map<String, Object> parameters = new HashMap<>();
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource);

        // 配置HTML导出器
        JRHtmlExporter exporter = new JRHtmlExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleHtmlExporterOutput(
                OUTPUT_DIR + "TreeReport.html"));
        exporter.exportReport();
    }

    /**
     * 生成Excel报表（带行分组）
     */
    private static void generateExcelReport(TreeReportDataSource dataSource) throws JRException {
        // 编译报表
        JasperReport jasperReport = JasperCompileManager.compileReport(
                REPORTS_DIR + "SimpleTreeReport.jrxml");

        // 填充报表
        Map<String, Object> parameters = new HashMap<>();
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource);

        // 配置Excel导出选项
        SimpleXlsxReportConfiguration configuration = new SimpleXlsxReportConfiguration();
        configuration.setDetectCellType(true);
        configuration.setCollapseRowSpan(false);
        configuration.setWhitePageBackground(false);

        // 导出为Excel
        JRXlsxExporter exporter = new JRXlsxExporter();
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(
                OUTPUT_DIR + "TreeReportExcel.xlsx"));
        exporter.setConfiguration(configuration);
        exporter.exportReport();
    }
}