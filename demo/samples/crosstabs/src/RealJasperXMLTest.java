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
 * 真正使用JRXML模板生成年份-季度交叉报表的测试类
 */
public class RealJasperXMLTest
{
	public static void main(String[] args)
	{
		try
		{
			testRealJasperXMLGeneration();
			System.out.println("\n✓ 真正的JRXML报表生成成功！");
		}
		catch (Exception e)
		{
			System.err.println("✗ JRXML报表生成失败: " + e.getMessage());
			e.printStackTrace();
			System.exit(1);
		}
	}

	public static void testRealJasperXMLGeneration() throws Exception
	{
		// Step 1: 准备测试数据（包含Q1数据乘以10倍的逻辑）
		List<YearQuarterData> dataList = createTestDataWithQ1Multiplier();

		// Step 2: 编译修复后的JRXML文件
		String jrxmlPath = "reports/YearQuarterCrosstabReportFixed.jrxml";
		String jasperPath = "target/reports/YearQuarterCrosstabReportFixed.jasper";

		// 确保目录存在
		File targetDir = new File("target/reports");
		if (!targetDir.exists()) {
			targetDir.mkdirs();
		}

		System.out.println("正在编译JRXML文件: " + jrxmlPath);
		JasperCompileManager.compileReportToFile(jrxmlPath, jasperPath);
		System.out.println("JRXML编译完成");

		// Step 3: 加载编译后的报表
		JasperReport jasperReport = (JasperReport) JRLoader.loadObject(new File(jasperPath));

		// Step 4: 填充报表数据
		Map<String, Object> parameters = new HashMap<>();
		JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(dataList);

		System.out.println("正在填充报表数据...");
		JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);
		System.out.println("报表数据填充完成");

		// Step 5: 保存输出文件
		// 保存JasperPrint对象
		File jrprintFile = new File(targetDir, "real_jasper_output.jrprint");
		JRSaver.saveObject(jasperPrint, jrprintFile.getAbsolutePath());

		// 生成HTML文件（真正基于JRXML）
		File htmlFile = new File(targetDir, "real_jasper_output.html");
		JasperExportManager.exportReportToHtmlFile(jasperPrint, htmlFile.getAbsolutePath());

		// 生成PDF文件（真正基于JRXML）
		File pdfFile = new File(targetDir, "real_jasper_output.pdf");
		JasperExportManager.exportReportToPdfFile(jasperPrint, pdfFile.getAbsolutePath());

		// 显示结果
		System.out.println("✅ 真正的JRXML交叉报表生成成功");
		System.out.println("📊 数据: " + dataList.size() + " 条记录 (2023-2025年，Q1数据×10)");
		System.out.println("📄 生成文件:");
		System.out.println("   - " + htmlFile.getName() + " (HTML - 基于JRXML)");
		System.out.println("   - " + pdfFile.getName() + " (PDF - 基于JRXML)");
		System.out.println("   - " + jrprintFile.getName() + " (JRPrint)");
		System.out.println("🔗 JRXML文件中的修改（如'总计-动'）将会反映在输出中");
	}

	/**
	 * 创建测试数据，Q1数据乘以10倍
	 */
	private static List<YearQuarterData> createTestDataWithQ1Multiplier()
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
						double salesAmount = baseAmount * (0.8 + Math.random() * 0.4);

						// Q1数据乘以10倍
						if (quarter == 1) {
							salesAmount = salesAmount * 10;
						}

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
		cal.set(Calendar.DAY_OF_MONTH, 15);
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
}