import java.io.*;
import java.util.*;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

/**
 * 简化的销售区域层次报表生成器
 */
public class SimpleSalesRunner {

    private static final String OUTPUT_DIR = "output/";

    public static void main(String[] args) {
        try {
            System.out.println("===========================================");
            System.out.println("  JasperReports 销售区域层次分析报表");
            System.out.println("===========================================");

            // 创建输出目录
            new File(OUTPUT_DIR).mkdirs();

            // 创建示例数据
            List<SalesRegionData> salesData = createSampleSalesData();
            System.out.println("📊 数据统计: 总区域数: " + salesData.size());

            // 编译报表模板
            System.out.println("\n🔨 编译报表模板...");
            JasperReport report = JasperCompileManager.compileReport("reports/SalesHierarchyReport.jrxml");

            // 填充报表数据
            System.out.println("📝 填充报表数据...");
            JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(salesData);
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("REPORT_TITLE", "销售区域层次分析报表");

            JasperPrint print = JasperFillManager.fillReport(report, parameters, dataSource);

            // 导出报表
            System.out.println("📄 导出报表文件...");

            // 导出PDF
            String pdfFile = OUTPUT_DIR + "SalesHierarchyReport.pdf";
            JasperExportManager.exportReportToPdfFile(print, pdfFile);
            System.out.println("   ✅ PDF导出完成: " + pdfFile);

            // 导出HTML
            String htmlFile = OUTPUT_DIR + "SalesHierarchyReport.html";
            JasperExportManager.exportReportToHtmlFile(print, htmlFile);
            System.out.println("   ✅ HTML导出完成: " + htmlFile);

            System.out.println("\n🎉 报表生成成功！");
            System.out.println("📁 输出目录: " + new File(OUTPUT_DIR).getAbsolutePath());

            System.out.println("\n💡 使用说明:");
            System.out.println("   • PDF文件: 使用PDF阅读器查看左侧书签面板进行层次导航");
            System.out.println("   • HTML文件: 在浏览器中查看，支持锚点导航");

            // 在macOS上自动打开文件
            if (System.getProperty("os.name").toLowerCase().contains("mac")) {
                try {
                    Runtime.getRuntime().exec("open " + new File(pdfFile).getAbsolutePath());
                    System.out.println("\n🌐 已自动打开PDF文件");
                } catch (Exception e) {
                    System.out.println("\n📄 请手动打开: " + pdfFile);
                }
            }

        } catch (Exception e) {
            System.err.println("❌ 报表生成失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 创建示例销售区域数据
     */
    private static List<SalesRegionData> createSampleSalesData() {
        List<SalesRegionData> data = new ArrayList<>();

        // Level 1: 大区
        data.add(new SalesRegionData(1, "CN-01", "华东大区", "大区", null,
            856000000.0, 245, 1250, 800000000.0, "张建国", "华东区域总负责人"));
        data.add(new SalesRegionData(1, "CN-02", "华北大区", "大区", null,
            642000000.0, 189, 980, 650000000.0, "李明华", "华北区域总负责人"));
        data.add(new SalesRegionData(1, "CN-03", "华南大区", "大区", null,
            528000000.0, 156, 820, 550000000.0, "王志强", "华南区域总负责人"));

        // Level 2: 省份
        data.add(new SalesRegionData(2, "CN-01-01", "江苏省", "省份", "CN-01",
            320000000.0, 85, 450, 300000000.0, "刘伟", "江苏省区域经理"));
        data.add(new SalesRegionData(2, "CN-01-02", "浙江省", "省份", "CN-01",
            285000000.0, 78, 380, 280000000.0, "赵敏", "浙江省区域经理"));
        data.add(new SalesRegionData(2, "CN-01-03", "上海市", "直辖市", "CN-01",
            251000000.0, 82, 420, 220000000.0, "孙杨", "上海市区域经理"));

        data.add(new SalesRegionData(2, "CN-02-01", "北京市", "直辖市", "CN-02",
            325000000.0, 92, 480, 310000000.0, "周涛", "北京市区域经理"));
        data.add(new SalesRegionData(2, "CN-02-02", "河北省", "省份", "CN-02",
            178000000.0, 52, 280, 180000000.0, "吴婷", "河北省区域经理"));

        data.add(new SalesRegionData(2, "CN-03-01", "广东省", "省份", "CN-03",
            268000000.0, 72, 360, 250000000.0, "黄丽", "广东省区域经理"));
        data.add(new SalesRegionData(2, "CN-03-02", "福建省", "省份", "CN-03",
            142000000.0, 48, 240, 150000000.0, "林强", "福建省区域经理"));

        // Level 3: 城市
        data.add(new SalesRegionData(3, "CN-01-01-01", "南京市", "城市", "CN-01-01",
            125000000.0, 32, 180, 120000000.0, "王涛", "南京市城市经理"));
        data.add(new SalesRegionData(3, "CN-01-01-02", "苏州市", "城市", "CN-01-01",
            98000000.0, 25, 140, 90000000.0, "李娜", "苏州市城市经理"));
        data.add(new SalesRegionData(3, "CN-01-02-01", "杭州市", "城市", "CN-01-02",
            132000000.0, 35, 160, 130000000.0, "陈静", "杭州市城市经理"));
        data.add(new SalesRegionData(3, "CN-02-01-01", "朝阳区", "区", "CN-02-01",
            85000000.0, 25, 130, 80000000.0, "周强", "朝阳区区域经理"));
        data.add(new SalesRegionData(3, "CN-02-01-02", "海淀区", "区", "CN-02-01",
            92000000.0, 28, 140, 90000000.0, "吴敏", "海淀区区域经理"));

        // Level 4: 门店
        data.add(new SalesRegionData(4, "CN-02-01-01-01", "朝阳大悦城店", "门店", "CN-02-01-01",
            25000000.0, 1, 25, 22000000.0, "马丽", "店长"));
        data.add(new SalesRegionData(4, "CN-02-01-01-02", "朝阳SKP店", "门店", "CN-02-01-01",
            32000000.0, 1, 35, 30000000.0, "杨军", "店长"));
        data.add(new SalesRegionData(4, "CN-02-01-02-01", "海淀中关村店", "门店", "CN-02-01-02",
            31000000.0, 1, 32, 30000000.0, "黄强", "店长"));
        data.add(new SalesRegionData(4, "CN-01-02-01-01", "杭州西湖店", "门店", "CN-01-02-01",
            38000000.0, 1, 40, 35000000.0, "张敏", "店长"));

        return data;
    }
}