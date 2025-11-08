import java.io.*;
import java.util.*;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

/**
 * 真正的JasperReports销售区域层次报表生成器
 */
public class RealJasperReportRunner {

    public static void main(String[] args) {
        try {
            System.out.println("===========================================");
            System.out.println("  JasperReports 销售区域层次分析报表");
            System.out.println("  (使用JasperReports生成PDF和HTML文件)");
            System.out.println("===========================================");

            // 创建输出目录
            new File("output").mkdirs();

            // 创建符合JRXML字段的数据
            List<Map<String, Object>> salesData = createJasperData();
            System.out.println("📊 数据统计: 总区域数: " + salesData.size());

            // 编译JasperReport模板
            System.out.println("\n🔨 编译JasperReport模板...");
            JasperReport report = JasperCompileManager.compileReport("reports/SalesHierarchyReport.jrxml");

            // 填充报表数据
            System.out.println("📝 填充报表数据...");
            JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(salesData);
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("REPORT_TITLE", "销售区域层次分析报表");

            JasperPrint print = JasperFillManager.fillReport(report, parameters, dataSource);

            // 导出PDF文件
            System.out.println("📄 生成PDF文件...");
            String pdfFile = "output/SalesHierarchyReport.pdf";
            JasperExportManager.exportReportToPdfFile(print, pdfFile);
            System.out.println("   ✅ PDF导出完成: " + pdfFile);

            // 导出HTML文件
            System.out.println("📄 生成HTML文件...");
            String htmlFile = "output/SalesHierarchyReport.html";
            JasperExportManager.exportReportToHtmlFile(print, htmlFile);
            System.out.println("   ✅ HTML导出完成: " + htmlFile);

            // 尝试导出Excel（如果可用）
            tryExportExcel(print);

            System.out.println("\n🎉 JasperReports报表生成成功！");
            System.out.println("📁 输出目录: " + new File("output").getAbsolutePath());

            System.out.println("\n💡 使用说明:");
            System.out.println("   • PDF文件: 使用PDF阅读器查看左侧书签面板进行层次导航");
            System.out.println("   • HTML文件: 在浏览器中查看，支持锚点导航");
            System.out.println("   • Excel文件: 支持大纲分组展开/折叠功能（如果生成成功）");

            // 显示生成的文件信息
            File outputDir = new File("output");
            System.out.println("\n📄 生成的文件:");
            for (File file : outputDir.listFiles()) {
                if (file.isFile()) {
                    long size = file.length();
                    String sizeStr = size < 1024 ? size + " B" :
                                     size < 1024 * 1024 ? (size / 1024) + " KB" :
                                     (size / (1024 * 1024)) + " MB";
                    System.out.println("   • " + file.getName() + " (" + sizeStr + ")");
                }
            }

            // 在macOS上自动打开PDF文件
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
     * 创建符合JRXML字段要求的数据
     */
    private static List<Map<String, Object>> createJasperData() {
        List<Map<String, Object>> data = new ArrayList<>();

        // Level 1: 大区
        data.add(createDataRow(1, "CN-01", "华东大区", "大区", null,
            856000000.0, 800000000.0, 107.0, 245, 1250, "张建国"));
        data.add(createDataRow(1, "CN-02", "华北大区", "大区", null,
            642000000.0, 650000000.0, 98.8, 189, 980, "李明华"));
        data.add(createDataRow(1, "CN-03", "华南大区", "大区", null,
            528000000.0, 550000000.0, 96.0, 156, 820, "王志强"));

        // Level 2: 省份
        data.add(createDataRow(2, "CN-01-01", "江苏省", "省份", "CN-01",
            320000000.0, 300000000.0, 106.7, 85, 450, "刘伟"));
        data.add(createDataRow(2, "CN-01-02", "浙江省", "省份", "CN-01",
            285000000.0, 280000000.0, 101.8, 78, 380, "赵敏"));
        data.add(createDataRow(2, "CN-01-03", "上海市", "直辖市", "CN-01",
            251000000.0, 220000000.0, 114.1, 82, 420, "孙杨"));

        data.add(createDataRow(2, "CN-02-01", "北京市", "直辖市", "CN-02",
            325000000.0, 310000000.0, 104.8, 92, 480, "周涛"));
        data.add(createDataRow(2, "CN-02-02", "河北省", "省份", "CN-02",
            178000000.0, 180000000.0, 98.9, 52, 280, "吴婷"));
        data.add(createDataRow(2, "CN-02-03", "天津市", "直辖市", "CN-02",
            139000000.0, 160000000.0, 86.9, 45, 220, "徐峰"));

        data.add(createDataRow(2, "CN-03-01", "广东省", "省份", "CN-03",
            268000000.0, 250000000.0, 107.2, 72, 360, "黄丽"));
        data.add(createDataRow(2, "CN-03-02", "福建省", "省份", "CN-03",
            142000000.0, 150000.0, 94.7, 48, 240, "林强"));

        // Level 3: 城市
        data.add(createDataRow(3, "CN-01-01-01", "南京市", "城市", "CN-01-01",
            125000000.0, 120000000.0, 104.2, 32, 180, "王涛"));
        data.add(createDataRow(3, "CN-01-01-02", "苏州市", "城市", "CN-01-01",
            98000000.0, 90000000.0, 108.9, 25, 140, "李娜"));
        data.add(createDataRow(3, "CN-01-01-03", "无锡市", "城市", "CN-01-01",
            67000000.0, 70000000.0, 95.7, 18, 90, "张伟"));
        data.add(createDataRow(3, "CN-01-01-04", "常州市", "城市", "CN-01-01",
            30000000.0, 20000000.0, 150.0, 10, 40, "刘洋"));
        data.add(createDataRow(3, "CN-01-02-01", "杭州市", "城市", "CN-01-02",
            132000000.0, 130000000.0, 101.5, 35, 160, "陈静"));
        data.add(createDataRow(3, "CN-01-02-02", "宁波市", "城市", "CN-01-02",
            85000000.0, 90000000.0, 94.4, 22, 110, "赵磊"));
        data.add(createDataRow(3, "CN-01-02-03", "温州市", "城市", "CN-01-02",
            68000000.0, 60000000.0, 113.3, 21, 110, "孙丽"));

        data.add(createDataRow(3, "CN-02-01-01", "朝阳区", "区", "CN-02-01",
            85000000.0, 80000000.0, 106.3, 25, 130, "周强"));
        data.add(createDataRow(3, "CN-02-01-02", "海淀区", "区", "CN-02-01",
            92000000.0, 90000000.0, 102.2, 28, 140, "吴敏"));
        data.add(createDataRow(3, "CN-02-01-03", "东城区", "区", "CN-02-01",
            48000000.0, 50000000.0, 96.0, 15, 75, "徐涛"));
        data.add(createDataRow(3, "CN-02-01-04", "西城区", "区", "CN-02-01",
            51000000.0, 50000000.0, 102.0, 16, 85, "林芳"));
        data.add(createDataRow(3, "CN-02-01-05", "丰台区", "区", "CN-02-01",
            49000000.0, 40000000.0, 122.5, 8, 50, "黄华"));

        data.add(createDataRow(3, "CN-03-01-01", "深圳市", "城市", "CN-03-01",
            95000000.0, 90000000.0, 105.6, 32, 180, "张伟"));

        // Level 4: 门店
        data.add(createDataRow(4, "CN-02-01-01-01", "朝阳大悦城店", "门店", "CN-02-01-01",
            25000000.0, 22000000.0, 113.6, 1, 25, "马丽"));
        data.add(createDataRow(4, "CN-02-01-01-02", "朝阳SKP店", "门店", "CN-02-01-01",
            32000000.0, 30000000.0, 106.7, 1, 35, "杨军"));
        data.add(createDataRow(4, "CN-02-01-01-03", "朝阳三里屯店", "门店", "CN-02-01-01",
            28000000.0, 28000000.0, 100.0, 1, 30, "罗婷"));

        data.add(createDataRow(4, "CN-02-01-02-01", "海淀中关村店", "门店", "CN-02-01-02",
            31000000.0, 30000000.0, 103.3, 1, 32, "黄强"));
        data.add(createDataRow(4, "CN-02-01-02-02", "海淀五道口店", "门店", "CN-02-01-02",
            35000000.0, 30000000.0, 116.7, 1, 35, "郑美"));
        data.add(createDataRow(4, "CN-02-01-02-03", "海淀西单店", "门店", "CN-02-01-02",
            26000000.0, 30000000.0, 86.7, 1, 28, "王芳"));

        data.add(createDataRow(4, "CN-01-02-01-01", "杭州西湖店", "门店", "CN-01-02-01",
            38000000.0, 35000000.0, 108.6, 1, 40, "张敏"));
        data.add(createDataRow(4, "CN-01-02-01-02", "杭州滨江店", "门店", "CN-01-02-01",
            35000000.0, 35000000.0, 100.0, 1, 36, "李华"));
        data.add(createDataRow(4, "CN-01-02-01-03", "杭州萧山店", "门店", "CN-01-02-01",
            29000000.0, 30000000.0, 96.7, 1, 32, "王强"));
        data.add(createDataRow(4, "CN-01-02-01-04", "杭州余杭店", "门店", "CN-01-02-01",
            30000000.0, 30000000.0, 100.0, 1, 32, "刘丽"));

        data.add(createDataRow(4, "CN-03-01-01-01", "深圳福田店", "门店", "CN-03-01-01",
            38000000.0, 35000000.0, 108.6, 1, 38, "李华"));
        data.add(createDataRow(4, "CN-03-01-01-02", "深圳南山店", "门店", "CN-03-01-01",
            32000000.0, 30000000.0, 106.7, 1, 32, "王强"));
        data.add(createDataRow(4, "CN-03-01-01-03", "深圳罗湖店", "门店", "CN-03-01-01",
            25000000.0, 25000000.0, 100.0, 1, 25, "刘敏"));

        return data;
    }

    /**
     * 创建数据行
     */
    private static Map<String, Object> createDataRow(int level, String regionCode, String regionName,
            String regionType, String parentRegionCode, double salesAmount, double targetAmount,
            double achievementRate, int storeCount, int employeeCount, String managerName) {
        Map<String, Object> row = new HashMap<>();
        row.put("level", level);
        row.put("regionCode", regionCode);
        row.put("regionName", regionName);
        row.put("regionType", regionType);
        row.put("parentRegionCode", parentRegionCode);
        row.put("salesAmount", salesAmount);
        row.put("targetAmount", targetAmount);
        row.put("achievementRate", achievementRate);
        row.put("storeCount", storeCount);
        row.put("employeeCount", employeeCount);
        row.put("managerName", managerName);
        return row;
    }

    /**
     * 尝试导出Excel文件
     */
    private static void tryExportExcel(JasperPrint print) {
        try {
            // 尝试使用Excel导出器
            Class<?> excelExporterClass = Class.forName("net.sf.jasperreports.engine.export.JRXlsxExporter");
            Object exporter = excelClass.newInstance();

            // 使用反射设置导出配置
            java.lang.reflect.Method setExporterInput = exporterClass.getMethod("setExporterInput", Class.forName("net.sf.jasperreports.export.SimpleExporterInput"));
            java.lang.reflect.Method setExporterOutput = exporterClass.getMethod("setExporterOutput", Class.forName("net.sf.jasperreports.export.SimpleOutputStreamExporterOutput"));
            java.lang.reflect.Method exportReport = exporterClass.getMethod("exportReport");

            Object input = Class.forName("net.sf.jasperreports.export.SimpleExporterInput")
                .getConstructor(Class.forName("net.sf.jasperreports.engine.JasperPrint"))
                .newInstance(print);

            Object output = Class.forName("net.sf.jasperreports.export.SimpleOutputStreamExporterOutput")
                .getConstructor(String.class)
                .newInstance("output/SalesHierarchyReport.xlsx");

            setExporterInput.invoke(exporter, input);
            setExporterOutput.invoke(exporter, output);
            exportReport.invoke(exporter);

            System.out.println("   ✅ Excel导出完成: output/SalesHierarchyReport.xlsx");

        } catch (Exception e) {
            System.out.println("   ⚠️ Excel导出跳过 (需要额外依赖): " + e.getMessage());
        }
    }
}