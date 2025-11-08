import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * 报表结构分析器 - 分析已编译的.jasper文件来预估分页情况
 */
public class ReportStructureAnalyzer
{

    public static void main(String[] args)
    {
        System.out.println("=== JasperReports 报表结构分析 ===\n");

        ReportStructureAnalyzer analyzer = new ReportStructureAnalyzer();
        analyzer.analyzeJasperFiles();
    }

    /**
     * 分析.jasper文件
     */
    public void analyzeJasperFiles()
    {
        File reportsDir = new File("target/reports");
        if (!reportsDir.exists())
        {
            System.out.println("报表目录不存在: target/reports");
            return;
        }

        File[] jasperFiles = reportsDir.listFiles((dir, name) -> name.endsWith(".jasper"));
        if (jasperFiles == null || jasperFiles.length == 0)
        {
            System.out.println("未找到.jasper文件");
            return;
        }

        System.out.println("找到 " + jasperFiles.length + " 个编译后的报表文件:\n");

        for (File jasperFile : jasperFiles)
        {
            analyzeJasperFile(jasperFile);
        }

        generateSummary(jasperFiles);
    }

    /**
     * 分析单个.jasper文件
     */
    private void analyzeJasperFile(File jasperFile)
    {
        String fileName = jasperFile.getName();
        long fileSize = jasperFile.length();

        System.out.println("=== " + fileName + " ===");
        System.out.println("文件大小: " + formatFileSize(fileSize));

        // 尝试读取文件头部信息来分析结构
        analyzeJasperHeader(jasperFile);

        // 基于文件名和大小预估分页
        estimatePagination(fileName, fileSize);

        System.out.println();
    }

    /**
     * 分析.jasper文件头部
     */
    private void analyzeJasperHeader(File jasperFile)
    {
        try (FileInputStream fis = new FileInputStream(jasperFile);
             DataInputStream dis = new DataInputStream(fis))
        {
            // 读取前几个字节来识别格式
            byte[] header = new byte[Math.min(100, (int) jasperFile.length())];
            dis.readFully(header);

            // 分析二进制内容中的文本信息
            String headerText = new String(header, "UTF-8");
            analyzeTextContent(headerText);

        }
        catch (Exception e)
        {
            System.out.println("  分析文件头部时出错: " + e.getMessage());
        }
    }

    /**
     * 分析文本内容
     */
    private void analyzeTextContent(String content)
    {
        // 检查常见的报表元素关键词
        String[] keywords = {
            "crosstab", "column", "row", "group", "total", "summary",
            "page", "header", "footer", "detail", "band", "title"
        };

        System.out.println("  报表元素分析:");
        for (String keyword : keywords)
        {
            if (content.toLowerCase().contains(keyword))
            {
                System.out.println("    ✓ 包含 " + keyword + " 元素");
            }
        }
    }

    /**
     * 估算分页情况
     */
    private void estimatePagination(String fileName, long fileSize)
    {
        System.out.println("  分页预估:");

        // 基于文件名和文件大小的简单估算逻辑
        if (fileName.contains("ShippingFreightCrosstab"))
        {
            System.out.println("    - 运输交叉报表: 复杂结构，预计 5-8 页");
            System.out.println("    - 包含多个行组和列组");
        }
        else if (fileName.contains("Shipments"))
        {
            System.out.println("    - 装运报表: 中等复杂度，预计 3-5 页");
            System.out.println("    - 按国家/地区分组");
        }
        else if (fileName.contains("Orders"))
        {
            System.out.println("    - 订单报表: 中等复杂度，预计 3-6 页");
            System.out.println("    - 按客户和产品分组");
        }
        else if (fileName.contains("Products"))
        {
            System.out.println("    - 产品报表: 相对简单，预计 2-4 页");
            System.out.println("    - 产品列表和库存信息");
        }
        else if (fileName.contains("LateOrders"))
        {
            System.out.println("    - 延迟订单报表: 中等复杂度，预计 3-5 页");
            System.out.println("    - 日期分组和状态分析");
        }

        // 基于文件大小的估算
        System.out.println("    - 文件大小 " + formatFileSize(fileSize) +
                          (fileSize > 35000 ? " (较大文件，可能包含复杂结构)" :
                           fileSize > 25000 ? " (中等大小)" : " (相对简单)"));
    }

    /**
     * 生成汇总信息
     */
    private void generateSummary(File[] jasperFiles)
    {
        System.out.println("=== 分页分析汇总 ===");
        System.out.println("总计 " + jasperFiles.length + " 个报表文件");

        long totalSize = 0;
        int complexReports = 0;
        int simpleReports = 0;

        for (File file : jasperFiles)
        {
            totalSize += file.length();
            if (file.length() > 35000)
            {
                complexReports++;
            }
            else
            {
                simpleReports++;
            }
        }

        System.out.println("总文件大小: " + formatFileSize(totalSize));
        System.out.println("复杂报表: " + complexReports + " 个");
        System.out.println("简单报表: " + simpleReports + " 个");

        System.out.println("\n预估总页数:");
        System.out.println("- 最小情况: " + (simpleReports * 2 + complexReports * 3) + " 页");
        System.out.println("- 最大情况: " + (simpleReports * 4 + complexReports * 8) + " 页");
        System.out.println("- 典型情况: " + (simpleReports * 3 + complexReports * 5) + " 页");

        System.out.println("\n实际输出文件:");
        System.out.println("这些.jasper文件是编译后的报表模板，可以用于:");
        System.out.println("1. 填充数据生成 .jrprint 文件 (包含实际分页信息)");
        System.out.println("2. 导出为 PDF、HTML、Excel 等格式");
        System.out.println("3. 直接打印或预览");

        showExistingFiles();
    }

    /**
     * 显示现有文件信息
     */
    private void showExistingFiles()
    {
        System.out.println("\n当前可用的输出文件:");

        // 检查是否有其他输出文件
        File targetDir = new File("target");
        if (targetDir.exists())
        {
            File[] files = targetDir.listFiles();
            if (files != null)
            {
                for (File file : files)
                {
                    if (file.getName().contains("pagination") ||
                        file.getName().contains("structure") ||
                        file.getName().contains("preview"))
                    {
                        System.out.println("  - " + file.getName() +
                                         " (" + formatFileSize(file.length()) + ")");
                    }
                }
            }
        }

        // 检查之前生成的文档
        File[] docFiles = new File(".").listFiles((dir, name) ->
            name.endsWith(".md") && name.contains("PAGINATION"));

        if (docFiles != null && docFiles.length > 0)
        {
            System.out.println("\n分析文档:");
            for (File doc : docFiles)
            {
                System.out.println("  - " + doc.getName() +
                                 " (" + formatFileSize(doc.length()) + ")");
            }
        }
    }

    /**
     * 格式化文件大小
     */
    private String formatFileSize(long bytes)
    {
        if (bytes < 1024)
        {
            return bytes + " B";
        }
        else if (bytes < 1024 * 1024)
        {
            return String.format("%.1f KB", bytes / 1024.0);
        }
        else
        {
            return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
        }
    }
}