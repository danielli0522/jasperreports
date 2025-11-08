import net.sf.jasperreports.engine.JasperPrint;

/**
 * 简单的页面数测试工具
 */
public class PageCountTest {
    public static void main(String[] args) throws Exception {
        // 模拟计算
        int countries = 50;
        int areasPerCountry = 5;
        int regionsPerArea = 20;
        int citiesPerRegion = 50;
        int years = 5;
        int quartersPerYear = 4;
        int monthsPerQuarter = 3; // 假设每季度平均3个月有效数据

        // 交叉报表理论组合数
        int rowCombinations = areasPerCountry * regionsPerArea * citiesPerRegion; // 5 * 20 * 50 = 5000
        int colCombinations = years * quartersPerYear * monthsPerQuarter; // 5 * 4 * 3 = 60

        // 假设每个页面可以显示 50 行 × 10 列 = 500 个数据单元格
        int cellsPerPage = 500;

        // 总数据单元格数
        long totalCells = (long)countries * rowCombinations * colCombinations;

        // 理论页面数
        long totalPages = totalCells / cellsPerPage;

        System.out.println("=== 页面数分析 ===");
        System.out.println("国家数: " + countries);
        System.out.println("行组合/国家: " + rowCombinations + " (Area × Region × City)");
        System.out.println("列组合: " + colCombinations + " (Year × Quarter × Month)");
        System.out.println("总数据单元格: " + totalCells);
        System.out.println("每页单元格: " + cellsPerPage);
        System.out.println("理论页面数: " + totalPages);

        // 实际测试 - 运行原始SwingCrosstabViewer看页面数
        System.out.println("\n=== 实际测试建议 ===");
        System.out.println("1. 运行 SwingCrosstabViewer 看实际页面数");
        System.out.println("2. 对比数据量: 300,000条 vs 2,760,000条");
        System.out.println("3. 检查虚拟化查看器是否只显示最后一批次数据");
    }
}