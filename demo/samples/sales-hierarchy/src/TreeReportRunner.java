import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimpleXlsxReportConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * 树状报表运行器
 * 编译、填充和导出树状报表
 */
public class TreeReportRunner {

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
                    break;

                case "excel":
                    System.out.println("生成Excel报表（带行分组）...");
                    generateExcelReport(dataSource);
                    System.out.println("   ✓ 已生成: " + OUTPUT_DIR + "TreeReportExcel.xlsx");
                    break;

                case "html":
                    System.out.println("生成HTML报表（带锚点导航）...");
                    generateHtmlReport(dataSource);
                    System.out.println("   ✓ 已生成: " + OUTPUT_DIR + "TreeReport.html");
                    break;

                case "all":
                default:
                    System.out.println("1. 正在生成PDF报表（带书签树导航）...");
                    generatePdfReport(dataSource);
                    System.out.println("   ✓ 已生成: " + OUTPUT_DIR + "TreeReport.pdf");
                    System.out.println("     提示: 使用PDF阅读器查看左侧书签面板,可以看到完整的树状结构\n");

                    System.out.println("2. 正在生成Excel报表（带可展开/折叠的行分组）...");
                    dataSource.moveFirst(); // 重置数据源
                    generateExcelReport(dataSource);
                    System.out.println("   ✓ 已生成: " + OUTPUT_DIR + "TreeReportExcel.xlsx");
                    System.out.println("     提示: 在Excel中点击左侧的 [+]/[-] 符号展开/折叠各级数据\n");

                    System.out.println("3. 正在生成HTML报表（带锚点导航）...");
                    dataSource.moveFirst(); // 重置数据源
                    generateHtmlReport(dataSource);
                    System.out.println("   ✓ 已生成: " + OUTPUT_DIR + "TreeReport.html\n");

                    System.out.println("===========================================");
                    System.out.println("  所有报表生成完成!");
                    System.out.println("===========================================");
                    System.out.println("\n查看报表文件:");
                    System.out.println("  - PDF:   " + new File(OUTPUT_DIR + "TreeReport.pdf").getAbsolutePath());
                    System.out.println("  - Excel: " + new File(OUTPUT_DIR + "TreeReportExcel.xlsx").getAbsolutePath());
                    System.out.println("  - HTML:  " + new File(OUTPUT_DIR + "TreeReport.html").getAbsolutePath());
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
        System.out.println("编译 TreeReport.jrxml...");
        JasperCompileManager.compileReportToFile(
            REPORTS_DIR + "TreeReport.jrxml",
            OUTPUT_DIR + "TreeReport.jasper");
        System.out.println("   ✓ 已编译: " + OUTPUT_DIR + "TreeReport.jasper");

        System.out.println("编译 TreeReportExcel.jrxml...");
        JasperCompileManager.compileReportToFile(
            REPORTS_DIR + "TreeReportExcel.jrxml",
            OUTPUT_DIR + "TreeReportExcel.jasper");
        System.out.println("   ✓ 已编译: " + OUTPUT_DIR + "TreeReportExcel.jasper");

        System.out.println("编译 TreeReportTOC.jrxml...");
        JasperCompileManager.compileReportToFile(
            REPORTS_DIR + "TreeReportTOC.jrxml",
            OUTPUT_DIR + "TreeReportTOC.jasper");
        System.out.println("   ✓ 已编译: " + OUTPUT_DIR + "TreeReportTOC.jasper");
    }

    /**
     * 生成PDF报表（带书签树）
     */
    private static void generatePdfReport(TreeReportDataSource dataSource) throws JRException {
        // 编译报表
        JasperReport jasperReport = JasperCompileManager.compileReport(
                REPORTS_DIR + "TreeReport.jrxml");

        // 填充报表
        Map<String, Object> parameters = new HashMap<>();
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource);

        // 导出为PDF
        JasperExportManager.exportReportToPdfFile(
                jasperPrint, OUTPUT_DIR + "TreeReport.pdf");
    }

    /**
     * 生成Excel报表（带行分组）
     */
    private static void generateExcelReport(TreeReportDataSource dataSource) throws JRException {
        // 编译报表
        JasperReport jasperReport = JasperCompileManager.compileReport(
                REPORTS_DIR + "TreeReportExcel.jrxml");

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

    /**
     * 生成HTML报表
     */
    private static void generateHtmlReport(TreeReportDataSource dataSource) throws JRException {
        // 编译报表
        JasperReport jasperReport = JasperCompileManager.compileReport(
                REPORTS_DIR + "TreeReport.jrxml");

        // 填充报表
        Map<String, Object> parameters = new HashMap<>();
        JasperPrint jasperPrint = JasperFillManager.fillReport(
                jasperReport, parameters, dataSource);

        // 导出为HTML
        JasperExportManager.exportReportToHtmlFile(
                jasperPrint, OUTPUT_DIR + "TreeReport.html");
    }
}
