import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 生成年份-季度交叉报表的HTML演示文件
 * 避免复杂的JasperReports依赖，直接生成HTML
 */
public class GenerateYearQuarterHTML
{
	public static void main(String[] args)
	{
		try
		{
			// 生成数据
			List<YearQuarterData> dataList = createTestData();

			// 聚合数据
			Map<String, Map<String, Map<String, Double>>> aggregatedData = aggregateData(dataList);

			// 生成HTML文件
			String htmlContent = generateHTMLContent(aggregatedData);

			// 写入文件
			File htmlFile = new File("target/reports/year_quarter_crosstab_output.html");
			htmlFile.getParentFile().mkdirs();

			try (FileWriter writer = new FileWriter(htmlFile))
			{
				writer.write(htmlContent);
			}

			System.out.println("HTML交叉报表生成成功");
			System.out.println("文件位置: " + htmlFile.getAbsolutePath());
			System.out.println("数据记录: " + dataList.size() + " 条");
			System.out.println("可在浏览器中打开查看");

		}
		catch (Exception e)
		{
			System.err.println("生成HTML文件失败: " + e.getMessage());
			e.printStackTrace();
		}
	}

	/**
	 * 聚合数据：按年份、季度、产品类别聚合销售额
	 */
	private static Map<String, Map<String, Map<String, Double>>> aggregateData(List<YearQuarterData> dataList)
	{
		Map<String, Map<String, Map<String, Double>>> data = new HashMap<>();

		for (YearQuarterData record : dataList)
		{
			String year = String.valueOf(record.getYear());
			String quarter = record.getQuarterName();
			String category = record.getProductCategory();
			double amount = record.getSalesAmount();

			// 初始化结构
			data.putIfAbsent(year, new HashMap<>());
			data.get(year).putIfAbsent(quarter, new HashMap<>());

			// 聚合金额
			double currentAmount = data.get(year).get(quarter).getOrDefault(category, 0.0);
			data.get(year).get(quarter).put(category, currentAmount + amount);
		}

		return data;
	}

	/**
	 * 生成HTML内容
	 */
	private static String generateHTMLContent(Map<String, Map<String, Map<String, Double>>> data)
	{
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

		StringBuilder html = new StringBuilder();
		html.append("<!DOCTYPE html>\n");
		html.append("<html lang=\"zh-CN\">\n");
		html.append("<head>\n");
		html.append("    <meta charset=\"UTF-8\">\n");
		html.append("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
		html.append("    <title>年份-季度交叉报表</title>\n");
		html.append("    <style>\n");
		html.append(getCSS());
		html.append("    </style>\n");
		html.append("</head>\n");
		html.append("<body>\n");
		html.append("    <div class=\"container\">\n");
		html.append("        <h1>产品销售年度季度交叉报表</h1>\n");
		html.append("        <p class=\"subtitle\">年份作为主列，季度作为子列的两层表头结构</p>\n");
		html.append("        <p class=\"timestamp\">生成时间: ").append(sdf.format(new Date())).append("</p>\n");

		// 生成交叉报表表格
		html.append(generateCrosstabTable(data));

		html.append("        <div class=\"summary\">\n");
		html.append("            <h3>报表摘要</h3>\n");
		html.append(generateSummary(data));
		html.append("        </div>\n");
		html.append("    </div>\n");
		html.append("</body>\n");
		html.append("</html>\n");

		return html.toString();
	}

	/**
	 * 生成交叉报表表格
	 */
	private static String generateCrosstabTable(Map<String, Map<String, Map<String, Double>>> data)
	{
		StringBuilder table = new StringBuilder();

		// 定义产品类别和季度
		String[] categories = {"电子产品", "服装鞋帽", "食品饮料"};
		String[] quarters = {"Q1", "Q2", "Q3", "Q4"};

		// 获取所有年份并排序
		List<String> years = new ArrayList<>(data.keySet());
		years.sort(String::compareTo);

		table.append("        <div class=\"table-container\">\n");
		table.append("            <table class=\"crosstab\">\n");

		// 表头
		table.append("                <thead>\n");
		table.append("                    <tr>\n");
		table.append("                        <th class=\"corner\">产品类别</th>\n");

		// 每年的表头
		for (String year : years)
		{
			table.append("                        <th colspan=\"5\" class=\"year-header\">").append(year).append("年</th>\n");
		}
		table.append("                        <th class=\"grand-total\">总计</th>\n");
		table.append("                    </tr>\n");

		// 季度表头
		table.append("                    <tr>\n");
		table.append("                        <th class=\"corner\"></th>\n");

		for (String year : years)
		{
			for (String quarter : quarters)
			{
				table.append("                        <th class=\"quarter-header\">").append(quarter).append("</th>\n");
			}
			table.append("                        <th class=\"year-total\">").append(year).append("总计</th>\n");
		}
		table.append("                        <th class=\"grand-total\"></th>\n");
		table.append("                    </tr>\n");
		table.append("                </thead>\n");

		// 表体
		table.append("                <tbody>\n");

		// 计算每类产品的年度总计
		Map<String, Map<String, Double>> categoryYearTotals = new HashMap<>();
		for (String category : categories) {
			Map<String, Double> yearTotals = new HashMap<>();
			for (String year : years) {
				double yearTotal = 0;
				for (String quarter : quarters) {
					double amount = data.getOrDefault(year, new HashMap<>())
							.getOrDefault(quarter, new HashMap<>())
							.getOrDefault(category, 0.0);

					// Q1数据乘以10倍
					if ("Q1".equals(quarter)) {
						amount = amount * 10;
					}

					yearTotal += amount;
				}
				yearTotals.put(year, yearTotal);
			}
			categoryYearTotals.put(category, yearTotals);
		}

		for (String category : categories)
		{
			table.append("                    <tr>\n");
			table.append("                        <td class=\"category-header\">").append(category).append("</td>\n");

			// 每年的数据
			Map<String, Double> yearTotals = categoryYearTotals.get(category);
			double grandTotal = 0;

			for (String year : years)
			{
				double yearTotal = 0;

				for (String quarter : quarters)
				{
					double amount = data.getOrDefault(year, new HashMap<>())
							.getOrDefault(quarter, new HashMap<>())
							.getOrDefault(category, 0.0);

					// Q1数据乘以10倍
					if ("Q1".equals(quarter)) {
						amount = amount * 10;
					}

					table.append("                        <td class=\"data-cell\">")
						  .append(formatAmount(amount))
						  .append("</td>\n");

					yearTotal += amount;
				}

				table.append("                        <td class=\"year-total-cell\">")
				  .append(formatAmount(yearTotal))
				  .append("</td>\n");

				grandTotal += yearTotal;
			}

			// 总计列
			table.append("                        <td class=\"grand-total-cell\">")
			  .append(formatAmount(grandTotal))
			  .append("</td>\n");

			table.append("                    </tr>\n");
		}

		// 总计行
		table.append("                    <tr class=\"total-row\">\n");
		table.append("                        <td class=\"total-header\">总计</td>\n");

		for (String year : years)
		{
			for (String quarter : quarters)
			{
				double quarterTotal = 0;
				Map<String, Double> quarterData = data.getOrDefault(year, new HashMap<>())
						.getOrDefault(quarter, new HashMap<>());
				for (Double amount : quarterData.values()) {
					quarterTotal += amount;
				}

				// Q1总计数据乘以10倍
				if ("Q1".equals(quarter)) {
					quarterTotal = quarterTotal * 10;
				}

				table.append("                        <td class=\"total-cell\">")
				  .append(formatAmount(quarterTotal))
				  .append("</td>\n");
			}

			double yearTotal = 0;
			for (String category : categories) {
				yearTotal += categoryYearTotals.get(category).get(year);
			}
			table.append("                        <td class=\"total-cell\">")
			  .append(formatAmount(yearTotal))
			  .append("</td>\n");
		}

		// 总计行总计
		double totalTotal = 0;
		for (Map<String, Map<String, Double>> yearMap : data.values()) {
			for (Map.Entry<String, Map<String, Double>> quarterEntry : yearMap.entrySet()) {
				String quarter = quarterEntry.getKey();
				Map<String, Double> quarterMap = quarterEntry.getValue();
				for (Double amount : quarterMap.values()) {
					// Q1数据乘以10倍
					if ("Q1".equals(quarter)) {
						totalTotal += amount * 10;
					} else {
						totalTotal += amount;
					}
				}
			}
		}

		table.append("                        <td class=\"grand-total-cell\">")
		  .append(formatAmount(totalTotal))
		  .append("</td>\n");

		table.append("                    </tr>\n");
		table.append("                </tbody>\n");
		table.append("            </table>\n");
		table.append("        </div>\n");

		return table.toString();
	}

	/**
	 * 生成汇总信息
	 */
	private static String generateSummary(Map<String, Map<String, Map<String, Double>>> data)
	{
		StringBuilder summary = new StringBuilder();

		summary.append("<div class=\"summary-grid\">\n");
		summary.append("    <div class=\"summary-item\">\n");
		summary.append("        <strong>数据年份范围:</strong> 2023-2025年\n");
		summary.append("    </div>\n");
		summary.append("    <div class=\"summary-item\">\n");
		summary.append("        <strong>产品类别:</strong> 电子产品、服装鞋帽、食品饮料\n");
		summary.append("    </div>\n");
		summary.append("    <div class=\"summary-item\">\n");
		summary.append("        <strong>季度分布:</strong> Q1-Q4固定季度\n");
		summary.append("    </div>\n");
		summary.append("    <div class=\"summary-item\">\n");
		summary.append("        <strong>报表结构:</strong> 年份动态主列 + 季度固定子列\n");
		summary.append("    </div>\n");
		summary.append("</div>\n");

		return summary.toString();
	}

	/**
	 * CSS样式
	 */
	private static String getCSS()
	{
		return "body {\n" +
			"\tfont-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;\n" +
			"\tmargin: 20px;\n" +
			"\tpadding: 20px;\n" +
			"\tbackground-color: #f5f5f5;\n" +
			"}\n" +
			".container {\n" +
			"\tmax-width: 1200px;\n" +
			"\tmargin: 0 auto;\n" +
			"\tbackground: white;\n" +
			"\tpadding: 30px;\n" +
			"\tborder-radius: 10px;\n" +
			"\tbox-shadow: 0 4px 6px rgba(0,0,0,0.1);\n" +
			"}\n" +
			"h1 {\n" +
			"\tcolor: #333;\n" +
			"\ttext-align: center;\n" +
			"\tmargin-bottom: 10px;\n" +
			"}\n" +
			".subtitle {\n" +
			"\ttext-align: center;\n" +
			"\tcolor: #666;\n" +
			"\tmargin-bottom: 5px;\n" +
			"}\n" +
			".timestamp {\n" +
			"\ttext-align: center;\n" +
			"\tcolor: #999;\n" +
			"\tfont-size: 12px;\n" +
			"\tmargin-bottom: 30px;\n" +
			"}\n" +
			".table-container {\n" +
			"\toverflow-x: auto;\n" +
			"\tmargin: 20px 0;\n" +
			"}\n" +
			".crosstab {\n" +
			"\twidth: 100%;\n" +
			"\tborder-collapse: collapse;\n" +
			"\tfont-size: 14px;\n" +
			"\tbox-shadow: 0 2px 4px rgba(0,0,0,0.1);\n" +
			"}\n" +
			".crosstab th, .crosstab td {\n" +
			"\tborder: 1px solid #ddd;\n" +
			"\tpadding: 8px 12px;\n" +
			"\ttext-align: center;\n" +
			"\tvertical-align: middle;\n" +
			"}\n" +
			".corner {\n" +
			"\tbackground-color: #f0f0f0;\n" +
			"\tfont-weight: bold;\n" +
			"}\n" +
			".year-header {\n" +
			"\tbackground-color: #e3f2fd;\n" +
			"\tfont-weight: bold;\n" +
			"\tborder-bottom: 2px solid #2196f3;\n" +
			"}\n" +
			".quarter-header {\n" +
			"\tbackground-color: #f3e5f5;\n" +
			"\tfont-weight: bold;\n" +
			"}\n" +
			".category-header {\n" +
			"\tbackground-color: #e8f5e8;\n" +
			"\tfont-weight: bold;\n" +
			"\ttext-align: left;\n" +
			"}\n" +
			".data-cell {\n" +
			"\tbackground-color: white;\n" +
			"}\n" +
			".year-total-cell {\n" +
			"\tbackground-color: #fff3e0;\n" +
			"\tfont-weight: bold;\n" +
			"\tborder-left: 2px solid #ff9800;\n" +
			"}\n" +
			".year-total {\n" +
			"\tbackground-color: #ffe0b2;\n" +
			"\tfont-weight: bold;\n" +
			"}\n" +
			".grand-total-cell {\n" +
			"\tbackground-color: #ffebee;\n" +
			"\tfont-weight: bold;\n" +
			"\tborder-left: 2px solid #f44336;\n" +
			"}\n" +
			".grand-total {\n" +
			"\tbackground-color: #ffcdd2;\n" +
			"\tfont-weight: bold;\n" +
			"}\n" +
			".total-row {\n" +
			"\tbackground-color: #f5f5f5;\n" +
			"}\n" +
			".total-header {\n" +
			"\tbackground-color: #e0e0e0;\n" +
			"\tfont-weight: bold;\n" +
			"\ttext-align: left;\n" +
			"}\n" +
			".total-cell {\n" +
			"\tbackground-color: #f9f9f9;\n" +
			"\tfont-weight: bold;\n" +
			"}\n" +
			".summary {\n" +
			"\tmargin-top: 30px;\n" +
			"\tpadding: 20px;\n" +
			"\tbackground-color: #fafafa;\n" +
			"\tborder-radius: 8px;\n" +
			"\tborder: 1px solid #e0e0e0;\n" +
			"}\n" +
			".summary h3 {\n" +
			"\tcolor: #333;\n" +
			"\tmargin-bottom: 15px;\n" +
			"}\n" +
			".summary-grid {\n" +
			"\tdisplay: grid;\n" +
			"\tgrid-template-columns: repeat(auto-fit, minmax(200px, 1fr));\n" +
			"\tgap: 10px;\n" +
			"}\n" +
			".summary-item {\n" +
			"\tpadding: 10px;\n" +
			"\tbackground-color: white;\n" +
			"\tborder-radius: 5px;\n" +
			"\tborder: 1px solid #e0e0e0;\n" +
			"}\n";
	}

	/**
	 * 格式化金额
	 */
	private static String formatAmount(double amount)
	{
		return String.format("%,.0f", amount);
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
			"智能手机", "笔记本电脑", "平板电脑",
			"运动鞋", "休闲装", "羽绒服",
			"零食", "饮料", "保健品"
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

						// 生成销售数据
						double baseAmount = getBaseAmount(category);
						double salesAmount = baseAmount * (0.8 + Math.random() * 0.4);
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