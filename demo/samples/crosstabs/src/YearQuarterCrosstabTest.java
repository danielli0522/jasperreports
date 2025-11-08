import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.engine.util.JRSaver;

/**
 * 年份-季度两层表头交叉报表测试类
 * 演示年份作为主列，季度作为子列的交叉报表功能
 */
public class YearQuarterCrosstabTest
{
	public static void main(String[] args)
	{
		try
		{
			testYearQuarterCrosstab();
			System.out.println("\n✓ 年份-季度交叉报表测试成功完成！");
		}
		catch (Exception e)
		{
			System.err.println("✗ 年份-季度交叉报表测试失败: " + e.getMessage());
			e.printStackTrace();
			System.exit(1);
		}
	}

	public static void testYearQuarterCrosstab() throws Exception
	{
		// Step 1: 准备测试数据
		List<YearQuarterData> dataList = createTestData();

		// Step 2: 编译JRXML文件
		String jrxmlPath = "reports/YearQuarterCrosstabReport.jrxml";
		String jasperPath = "target/reports/YearQuarterCrosstabReport.jasper";

		// 确保目录存在
		File targetDir = new File("target/reports");
		if (!targetDir.exists()) {
			targetDir.mkdirs();
		}

		JasperCompileManager.compileReportToFile(jrxmlPath, jasperPath);

		// Step 3: 加载编译后的报表
		JasperReport jasperReport = (JasperReport) JRLoader.loadObject(new File(jasperPath));

		// Step 4: 填充报表数据
		Map<String, Object> parameters = new HashMap<>();
		JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(dataList);

		JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);

		// Step 5: 保存输出文件
		// 保存JasperPrint对象
		File jrprintFile = new File(targetDir, "year_quarter_crosstab_output.jrprint");
		JRSaver.saveObject(jasperPrint, jrprintFile.getAbsolutePath());

		// 生成PDF文件
		File pdfFile = new File(targetDir, "year_quarter_crosstab_output.pdf");
		JasperExportManager.exportReportToPdfFile(jasperPrint, pdfFile.getAbsolutePath());

		// 生成HTML文件
		File htmlFile = new File(targetDir, "year_quarter_crosstab_output.html");
		JasperExportManager.exportReportToHtmlFile(jasperPrint, htmlFile.getAbsolutePath());

		// 显示简短结果
		System.out.println("✅ 年份-季度交叉报表生成成功");
		System.out.println("📊 数据: " + dataList.size() + " 条记录 (2023-2025年)");
		System.out.println("📄 生成文件:");
		System.out.println("   - " + pdfFile.getName() + " (PDF)");
		System.out.println("   - " + htmlFile.getName() + " (HTML)");
		System.out.println("   - " + jrprintFile.getName() + " (JRPrint)");
	}

	/**
	 * 创建测试数据
	 */
	private static List<YearQuarterData> createTestData()
	{
		List<YearQuarterData> dataList = new ArrayList<>();

		// 产品类别定义
		String[] categories = {"电子产品", "服装鞋帽", "食品饮料"};
		String[] products = {
			"智能手机", "笔记本电脑", "平板电脑",  // 电子产品
			"运动鞋", "休闲装", "羽绒服",        // 服装鞋帽
			"零食", "饮料", "保健品"            // 食品饮料
		};

		// 创建2023-2025年的测试数据
		for (int year = 2023; year <= 2025; year++)
		{
			for (int quarter = 1; quarter <= 4; quarter++)
			{
				for (int i = 0; i < categories.length; i++)
				{
					String category = categories[i];
					String product = products[(i * 3 + (quarter - 1)) % products.length];

					// 为每个产品类别创建季度数据
					for (int month = 0; month < 3; month++)
					{
						// 计算具体的年月日
						Date orderDate = createDate(year, quarter, month + 1);

						// 生成销售数据（带有一定的随机性）
						double baseAmount = getBaseAmount(category);
						double salesAmount = baseAmount * (0.8 + Math.random() * 0.4); // 80%-120%的变动
						int quantity = (int) (salesAmount / (100 + Math.random() * 900));

						YearQuarterData data = new YearQuarterData(
							category,
							product,
							orderDate,
							salesAmount,
							quantity
						);
						dataList.add(data);
					}
				}
			}
		}

		return dataList;
	}

	/**
	 * 创建指定年份、季度、月份的日期
	 */
	private static Date createDate(int year, int quarter, int month)
	{
		Calendar cal = Calendar.getInstance();
		cal.set(Calendar.YEAR, year);
		cal.set(Calendar.MONTH, (quarter - 1) * 3 + month - 1);
		cal.set(Calendar.DAY_OF_MONTH, 15); // 每月的15号
		cal.set(Calendar.HOUR_OF_DAY, 10);
		cal.set(Calendar.MINUTE, 0);
		cal.set(Calendar.SECOND, 0);
		cal.set(Calendar.MILLISECOND, 0);
		return cal.getTime();
	}

	/**
	 * 根据产品类别获取基础销售额
	 */
	private static double getBaseAmount(String category)
	{
		switch (category)
		{
			case "电子产品":
				return 1000 + Math.random() * 500;
			case "服装鞋帽":
				return 500 + Math.random() * 300;
			case "食品饮料":
				return 200 + Math.random() * 200;
			default:
				return 300 + Math.random() * 200;
		}
	}

	/**
	 * 重复字符（兼容Java 8）
	 */
	private static String repeat(char ch, int count)
	{
		StringBuilder sb = new StringBuilder(count);
		for (int i = 0; i < count; i++)
		{
			sb.append(ch);
		}
		return sb.toString();
	}
}