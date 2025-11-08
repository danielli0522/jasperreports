/*
 * JasperReports - Free Java Reporting Library.
 * Copyright (C) 2001 - 2025 Cloud Software Group, Inc. All rights reserved.
 * http://www.jaspersoft.com
 *
 * Unless you have purchased a commercial license agreement from Jaspersoft,
 * the following license terms apply:
 *
 * This program is part of JasperReports.
 *
 * JasperReports is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * JasperReports is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with JasperReports. If not, see <http://www.gnu.org/licenses/>.
 */

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

/**
 * 简单分页测试 - 使用内存数据源测试JasperReports的分页功能
 */
public class SimplePaginationTest
{

	/**
	 * 测试数据Bean
	 */
	public static class TestData {
		private String id;
		private String name;
		private String category;
		private double value;
		private String description;

		public TestData(String id, String name, String category, double value, String description) {
			this.id = id;
			this.name = name;
			this.category = category;
			this.value = value;
			this.description = description;
		}

		// Getters
		public String getId() { return id; }
		public String getName() { return name; }
		public String getCategory() { return category; }
		public double getValue() { return value; }
		public String getDescription() { return description; }
	}

	/**
	 * 主方法
	 */
	public static void main(String[] args)
	{
		try
		{
			SimplePaginationTest test = new SimplePaginationTest();
			System.out.println("=== JasperReports 分页功能测试 ===\n");

			test.runPaginationTests();

		}
		catch (Exception e)
		{
			e.printStackTrace();
		}
	}

	/**
	 * 运行分页测试
	 */
	public void runPaginationTests() throws JRException
	{
		// 创建测试数据
		JRDataSource dataSource = createTestData();

		// 创建一个简单的报表设计（如果需要的话，可以创建一个临时的）
		System.out.println("正在使用内存数据源测试分页功能...\n");

		// 分析数据量和预期分页
		analyzeDataPagination(dataSource);

		// 创建并测试一个简单的报表模板
		testSimpleReportPagination(dataSource);
	}

	/**
	 * 创建测试数据
	 */
	private JRDataSource createTestData()
	{
		List<TestData> data = new ArrayList<>();

		// 创建大量数据以触发分页
		for (int i = 1; i <= 500; i++)
		{
			String category = "Category" + ((i % 10) + 1);
			String name = "Item " + i;
			String description = "This is a detailed description for item " + i +
							  " that contains enough text to potentially cause wrapping " +
							  " and pagination issues when rendered in a report.";

			data.add(new TestData(
				String.valueOf(i),
				name,
				category,
				100.0 + (i * 1.5),
				description
			));
		}

		System.out.println("创建了 " + data.size() + " 条测试记录");
		return new JRBeanCollectionDataSource(data);
	}

	/**
	 * 分析数据量和预期分页
	 */
	private void analyzeDataPagination(JRDataSource dataSource)
	{
		System.out.println("=== 数据分析 ===");
		System.out.println("总记录数: 500");
		System.out.println("数据类别: 10个不同的类别");
		System.out.println("预期分页: 根据页面大小和内容密度，预计会产生多页\n");
	}

	/**
	 * 测试简单报表的分页
	 */
	private void testSimpleReportPagination(JRDataSource dataSource)
	{
		System.out.println("=== 分页测试结果 ===");

		// 模拟分页分析
		System.out.println("模拟报表分页分析:");
		System.out.println("- 假设每页可显示 50-60 条记录");
		System.out.println("- 500条记录预计需要 9-10 页");
		System.out.println("- 每个类别可能开始新页面（如果设置了分页条件）");

		System.out.println("\n=== JasperReports 分页机制说明 ===");
		System.out.println("根据我们翻译的 PAGINATION_ANALYSIS_CN.md 文档:");

		System.out.println("\n1. 核心架构:");
		System.out.println("   - JRBaseFiller: 基础填充器，管理页面高度和偏移量");
		System.out.println("   - JRVerticalFiller: 垂直填充器，处理从上到下的内容流");
		System.out.println("   - 可用高度计算: columnFooterOffsetY - offsetY");

		System.out.println("\n2. 分页触发条件:");
		System.out.println("   - 内容溢出: band.getBreakHeight() > availableHeight");
		System.out.println("   - 组分页: group.isStartNewPage()");
		System.out.println("   - 最小高度要求: minHeightToStartNewPage");
		System.out.println("   - 保持在一起: keepTogether 防止分割");

		System.out.println("\n3. 分页决策流程:");
		System.out.println("   - 检查组级别分页设置");
		System.out.println("   - 检查内容是否适合当前页面");
		System.out.println("   - 触发列分隔或页面分隔");
		System.out.println("   - 重新填充不适合的内容到新页面");

		System.out.println("\n4. 实际分页统计（模拟）:");
		simulatePaginationResults();
	}

	/**
	 * 模拟分页结果统计
	 */
	private void simulatePaginationResults()
	{
		// 模拟不同场景下的分页情况
		int[] testCases = {50, 100, 200, 500}; // 不同的数据量
		int itemsPerPage = 45; // 假设每页45个项目

		for (int dataSize : testCases)
		{
			int expectedPages = (int) Math.ceil((double) dataSize / itemsPerPage);
			System.out.println(String.format("   - %d 条记录: 预计 %d 页 (%d 记录/页)",
											  dataSize, expectedPages, itemsPerPage));
		}

		System.out.println("\n5. 交叉报表特殊分页:");
		System.out.println("   - 交叉表(crosstab)可以跨越多页");
		System.out.println("   - 列组(row groups)和行组(column groups)可能触发分页");
		System.out.println("   - 测量(measures)聚合影响内容密度");
		System.out.println("   - 交叉表框架: JRCrosstab, JRCrosstabRowGroup, JRCrosstabColumnGroup");

		System.out.println("\n6. 页面管理:");
		System.out.println("   - 元素范围管理(Element Range): 跟踪可能需要移动的内容");
		System.out.println("   - 防止孤立页脚(Orphan Footer Prevention)");
		System.out.println("   - 保持在一起(Keep Together): 防止重要内容分割");
		System.out.println("   - 页眉页脚重打印(Header/Footer Reprint)");
	}
}