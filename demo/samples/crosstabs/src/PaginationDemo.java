/*
 * JasperReports - Free Java Reporting Library.
 * Copyright (C) 2001 - 2025 Cloud Software Group, Inc. All rights reserved.
 * http://www.jaspersoft.com
 */

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * 分页演示 - 展示JasperReports分页功能的核心概念
 */
public class PaginationDemo
{
	public static void main(String[] args)
	{
		System.out.println("=== JasperReports 分页功能分析和演示 ===\n");

		demonstratePaginationConcepts();

		analyzeCrosstabPagination();

		showPaginationStatistics();
	}

	/**
	 * 展示分页核心概念
	 */
	private static void demonstratePaginationConcepts()
	{
		System.out.println("1. JasperReports 分页核心架构");
		System.out.println("=================================");
		System.out.println("• JRBaseFiller: 基础填充器");
		System.out.println("  - 管理页面高度: pageHeight");
		System.out.println("  - 管理页面宽度: pageWidth");
		System.out.println("  - 管理列数: columnCount");
		System.out.println("  - 跟踪当前垂直位置: offsetY");

		System.out.println("\n• JRVerticalFiller: 垂直填充器");
		System.out.println("  - 从上到下填充内容");
		System.out.println("  - 处理页面溢出检测");
		System.out.println("  - 实现分页和列分隔逻辑");

		System.out.println("\n2. 分页计算机制");
		System.out.println("===============");
		System.out.println("• 可用高度 = columnFooterOffsetY - offsetY");
		System.out.println("• 溢出检测: band.getBreakHeight() > availableHeight");
		System.out.println("• 分页触发: 内容超出当前页面可用空间");
	}

	/**
	 * 分析交叉报表的分页
	 */
	private static void analyzeCrosstabPagination()
	{
		System.out.println("\n3. 交叉报表(Crosstab)分页分析");
		System.out.println("================================");

		System.out.println("交叉报表结构:");
		System.out.println("• JRCrosstab: 交叉表主体");
		System.out.println("• JRCrosstabRowGroup: 行组定义");
		System.out.println("• JRCrosstabColumnGroup: 列组定义");
		System.out.println("• JRCrosstabCell: 数据单元格");
		System.out.println("• JRCrosstabMeasure: 聚合测量");

		System.out.println("\n交叉报表分页特点:");
		System.out.println("• 大型交叉表可跨越多个页面");
		System.out.println("• 行组和列组可能触发分页");
		System.out.println("• 每个单元格包含聚合数据");
		System.out.println("• 支持总计和小计的分页");

		// 分析现有的交叉报表示例
		analyzeExistingCrosstabs();
	}

	/**
	 * 分析现有的交叉报表示例
	 */
	private static void analyzeExistingCrosstabs()
	{
		System.out.println("\n现有交叉报表示例分析:");
		System.out.println("========================");

		String[] reports = {
			"ShipmentsReport.jasper",
			"OrdersReport.jasper",
			"ProductsReport.jasper",
			"LateOrdersReport.jasper",
			"ShippingFreightCrosstabReport.jasper"
		};

		File reportsDir = new File("target/reports");
		if (reportsDir.exists())
		{
			System.out.println("找到的编译报表文件:");
			File[] files = reportsDir.listFiles((dir, name) -> name.endsWith(".jasper"));
			if (files != null)
			{
				for (File file : files)
				{
					System.out.println("  ✓ " + file.getName() + " (" + file.length() + " bytes)");
				}
			}
		}

		System.out.println("\n预期分页场景:");
		for (String report : reports)
		{
			System.out.println("• " + report + ": 可能包含 " + estimatePageCount(report) + " 页");
		}
	}

	/**
	 * 估算报表页数
	 */
	private static int estimatePageCount(String reportName)
	{
		// 基于报表类型估算页数
		if (reportName.contains("ShippingFreightCrosstab")) {
			return 5; // 运输交叉表通常页数较多
		} else if (reportName.contains("Products")) {
			return 3; // 产品报表中等页数
		} else if (reportName.contains("Orders") || reportName.contains("Shipments")) {
			return 4; // 订单/运输报表
		} else {
			return 2; // 默认估算
		}
	}

	/**
	 * 显示分页统计信息
	 */
	private static void showPaginationStatistics()
	{
		System.out.println("\n4. 分页统计和性能分析");
		System.out.println("=======================");

		System.out.println("分页性能因素:");
		System.out.println("• 数据量大小");
		System.out.println("• 内容复杂度");
		System.out.println("• 分组数量");
		System.out.println("• 页面尺寸设置");
		System.out.println("• 字体和样式");

		System.out.println("\n优化建议:");
		System.out.println("• 合理设置分组分页: group.isStartNewPage()");
		System.out.println("• 使用保持在一起: isKeepTogether()");
		System.out.println("• 防止孤立页脚: isPreventOrphanFooter()");
		System.out.println("• 设置最小高度: getMinHeightToStartNewPage()");

		System.out.println("\n分页决策树:");
		System.out.println("1. 检查组是否需要新页面 → 2. 检查内容是否适合当前页");
		System.out.println("    ↓                                      ↓");
		System.out.println("触发页面分隔                    触发列分隔或页面分隔");
		System.out.println("    ↓                                      ↓");
		System.out.println("创建新页面                       重新填充内容到新位置");

		System.out.println("\n5. 实际分页测试建议");
		System.out.println("==================");
		System.out.println("要运行实际的分页测试，请:");
		System.out.println("1. 启动HSQLDB数据库服务器");
		System.out.println("2. 运行: mvn exec:java -Dexec.mainClass=\"CrosstabApp\"");
		System.out.println("3. 查看生成的 .jrprint 文件中的分页信息");
		System.out.println("4. 导出为PDF查看实际分页效果");

		// 生成分页测试命令
		generateTestCommands();
	}

	/**
	 * 生成测试命令
	 */
	private static void generateTestCommands()
	{
		System.out.println("\n可用的测试命令:");
		System.out.println("===============");

		System.out.println("1. 编译所有报表:");
		System.out.println("   mvn exec:java -Dexec.mainClass=\"CrosstabApp\" -Dexec.args=\"compile\"");

		System.out.println("\n2. 填充报表(需要数据库):");
		System.out.println("   mvn exec:java -Dexec.mainClass=\"CrosstabApp\" -Dexec.args=\"fill\"");

		System.out.println("\n3. 生成PDF:");
		System.out.println("   mvn exec:java -Dexec.mainClass=\"CrosstabApp\" -Dexec.args=\"pdf\"");

		System.out.println("\n4. 生成HTML:");
		System.out.println("   mvn exec:java -Dexec.mainClass=\"CrosstabApp\" -Dexec.args=\"html\"");

		System.out.println("\n5. 生成Excel(每页一个工作表):");
		System.out.println("   mvn exec:java -Dexec.mainClass=\"CrosstabApp\" -Dexec.args=\"xlsx\"");
	}
}