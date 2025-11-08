import datasource.OrderPerformanceDataSource;
import net.sf.jasperreports.engine.*;

import java.io.File;
import java.io.InputStream;
import java.io.FileInputStream;

/**
 * 独立的性能测试程序
 * 用于验证报表模板和数据源是否正常工作
 */
public class StandalonePerformanceTest {

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("JasperReports 独立性能测试");
        System.out.println("========================================\n");

        try {
            // 1. 创建数据源
            System.out.println("[1] 创建数据源（5,000条记录）...");
            OrderPerformanceDataSource dataSource = new OrderPerformanceDataSource(5000);
            System.out.println("✓ 数据源创建成功\n");

            // 2. 加载并编译报表模板
            System.out.println("[2] 加载并编译报表模板...");
            String jrxmlPath = "reports/OrderDetailReport.jrxml";
            File jrxmlFile = new File(jrxmlPath);

            if (!jrxmlFile.exists()) {
                System.err.println("✗ 文件不存在: " + jrxmlFile.getAbsolutePath());
                System.err.println("尝试使用类加载器...");

                InputStream stream = StandalonePerformanceTest.class
                    .getClassLoader()
                    .getResourceAsStream(jrxmlPath);

                if (stream == null) {
                    throw new RuntimeException("无法找到报表模板: " + jrxmlPath);
                }

                System.out.println("✓ 通过类加载器找到模板");
                JasperReport jasperReport = JasperCompileManager.compileReport(stream);
                System.out.println("✓ 模板编译成功\n");

                // 3. 填充报表
                System.out.println("[3] 填充报表...");
                long startTime = System.currentTimeMillis();
                JasperPrint jasperPrint = JasperFillManager.fillReport(
                    jasperReport, null, dataSource
                );
                long fillTime = System.currentTimeMillis() - startTime;

                System.out.println("✓ 报表填充成功");
                System.out.println("  • 填充时间: " + fillTime + " ms");
                System.out.println("  • 生成页数: " + jasperPrint.getPages().size());
                System.out.println("  • 处理速度: " + (5000.0 / (fillTime / 1000.0)) + " 记录/秒\n");

            } else {
                System.out.println("✓ 找到文件: " + jrxmlFile.getAbsolutePath());
                JasperReport jasperReport = JasperCompileManager.compileReport(
                    new FileInputStream(jrxmlFile)
                );
                System.out.println("✓ 模板编译成功\n");

                // 3. 填充报表
                System.out.println("[3] 填充报表...");
                long startTime = System.currentTimeMillis();
                JasperPrint jasperPrint = JasperFillManager.fillReport(
                    jasperReport, null, dataSource
                );
                long fillTime = System.currentTimeMillis() - startTime;

                System.out.println("✓ 报表填充成功");
                System.out.println("  • 填充时间: " + fillTime + " ms");
                System.out.println("  • 生成页数: " + jasperPrint.getPages().size());
                System.out.println("  • 处理速度: " + (5000.0 / (fillTime / 1000.0)) + " 记录/秒\n");
            }

            System.out.println("========================================");
            System.out.println("✓ 所有测试通过！");
            System.out.println("========================================");

        } catch (Exception e) {
            System.err.println("\n✗ 测试失败!");
            System.err.println("错误: " + e.getMessage());
            System.err.println("类型: " + e.getClass().getName());
            if (e.getCause() != null) {
                System.err.println("原因: " + e.getCause().getMessage());
            }
            e.printStackTrace();
            System.exit(1);
        }
    }
}
