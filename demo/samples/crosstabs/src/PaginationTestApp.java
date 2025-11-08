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
import java.util.HashMap;
import java.util.Map;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.sql.SQLException;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.util.JRLoader;

/**
 * 分页测试应用 - 专门用于测试和分析JasperReports的分页功能
 */
public class PaginationTestApp
{

	/**
	 * 主方法
	 */
	public static void main(String[] args)
	{
		try
		{
			PaginationTestApp app = new PaginationTestApp();

			System.out.println("=== JasperReports 交叉报表示例分页测试 ===\n");

			// 初始化测试数据
			app.initTestData();

			// 编译报表
			app.compileReports();

			// 填充报表并分析分页
			app.fillAndAnalyzePagination();

		}
		catch (Exception e)
		{
			e.printStackTrace();
		}
	}

	/**
	 * 初始化测试数据
	 */
	public void initTestData() throws SQLException
	{
		System.out.println("正在初始化测试数据...");

		try (Connection conn = getTestConnection())
		{
			Statement stmt = conn.createStatement();

			// 创建测试表
			stmt.execute("CREATE TABLE IF NOT EXISTS shipments (" +
				"id INTEGER PRIMARY KEY, " +
				"ship_name VARCHAR(100), " +
				"freight DECIMAL(10,2), " +
				"order_date DATE, " +
				"destination VARCHAR(50))");

			stmt.execute("CREATE TABLE IF NOT EXISTS orders (" +
				"id INTEGER PRIMARY KEY, " +
				"order_id INTEGER, " +
				"product VARCHAR(100), " +
				"quantity INTEGER, " +
				"price DECIMAL(10,2), " +
				"customer VARCHAR(50), " +
				"order_date DATE)");

			// 清空现有数据
			stmt.execute("DELETE FROM shipments");
			stmt.execute("DELETE FROM orders");

			// 插入大量测试数据以触发分页
			for (int i = 1; i <= 100; i++)
			{
				// 插入运输数据
				stmt.execute(String.format(
					"INSERT INTO shipments VALUES (%d, 'Ship %s', %.2f, DATE('2023-%02d-01'), 'City %s')",
					i, i, 1000.0 + (i * 50), (i % 12) + 1, "Destination" + i
				));
			}

			for (int i = 1; i <= 200; i++)
			{
				// 插入订单数据
				stmt.execute(String.format(
					"INSERT INTO orders VALUES (%d, %d, 'Product %s', %d, %.2f, 'Customer %s', DATE('2023-%02d-15'))",
					i, i, (i % 10) + 1, (i % 20) + 1, 50.0 + (i * 5), "Customer" + (i % 15) + 1, (i % 12) + 1
				));
			}

			System.out.println("测试数据初始化完成：100条运输记录，200条订单记录\n");
		}
	}

	/**
	 * 编译报表
	 */
	public void compileReports() throws JRException
	{
		System.out.println("正在编译报表设计文件...");

		String[] reports = {
			"reports/ShipmentsReport.jrxml",
			"reports/OrdersReport.jrxml",
			"reports/ProductsReport.jrxml",
			"reports/LateOrdersReport.jrxml"
		};

		for (String reportFile : reports)
		{
			File file = new File(reportFile);
			if (file.exists())
			{
				long start = System.currentTimeMillis();
				JasperCompileManager.compileReportToFile(reportFile);
				long time = System.currentTimeMillis() - start;
				System.out.println("  编译完成: " + file.getName() + " (" + time + "ms)");
			}
			else
			{
				System.out.println("  文件不存在: " + reportFile);
			}
		}

		System.out.println("报表编译完成\n");
	}

	/**
	 * 填充报表并分析分页
	 */
	public void fillAndAnalyzePagination() throws JRException
	{
		System.out.println("正在填充报表并分析分页...\n");

		String[] reportFiles = {
			"target/reports/ShipmentsReport.jasper",
			"target/reports/OrdersReport.jasper",
			"target/reports/ProductsReport.jasper",
			"target/reports/LateOrdersReport.jasper"
		};

		Map<String, Object> parameters = new HashMap<>();

		for (String reportFile : reportFiles)
		{
			File file = new File(reportFile);
			if (file.exists())
			{
				System.out.println("=== 处理报表: " + file.getName() + " ===");

				try
				{
					long start = System.currentTimeMillis();

					// 填充报表
					JasperPrint jasperPrint = JasperFillManager.fillReport(
						reportFile,
						parameters,
						getTestConnection()
					);

					long fillTime = System.currentTimeMillis() - start;

					// 分析分页信息
					analyzePagination(jasperPrint, file.getName(), fillTime);

				}
				catch (Exception e)
				{
					System.err.println("  错误: " + e.getMessage());
				}
			}
		}
	}

	/**
	 * 分析分页信息
	 */
	private void analyzePagination(JasperPrint jasperPrint, String reportName, long fillTime)
	{
		int pageCount = jasperPrint.getPages().size();
		int pageWidth = jasperPrint.getPageWidth();
		int pageHeight = jasperPrint.getPageHeight();

		System.out.println("  报表名称: " + reportName);
		System.out.println("  填充时间: " + fillTime + "ms");
		System.out.println("  页面尺寸: " + pageWidth + " x " + pageHeight + " 像素");
		System.out.println("  总页数: " + pageCount);

		if (pageCount > 0)
		{
			System.out.println("  页面详情:");
			for (int i = 0; i < Math.min(pageCount, 5); i++) // 只显示前5页的详情
			{
				System.out.println("    第 " + (i + 1) + " 页: " +
					jasperPrint.getPages().get(i).getElements().size() +
					" 个元素");
			}

			if (pageCount > 5)
			{
				System.out.println("    ... (还有 " + (pageCount - 5) + " 页)");
			}

			// 分析分页原因
			System.out.println("  分页分析:");
			if (pageCount == 1)
			{
				System.out.println("    - 报表内容适合单页，未触发分页");
			}
			else if (pageCount > 1 && pageCount <= 3)
			{
				System.out.println("    - 报表内容适中，产生了合理的分页");
			}
			else
			{
				System.out.println("    - 报表内容较多，产生了多个分页");
				System.out.println("    - 平均每页包含约 " + (jasperPrint.getPages().get(0).getElements().size()) + " 个元素");
			}
		}

		System.out.println();
	}

	/**
	 * 获取测试数据库连接
	 */
	private Connection getTestConnection() throws SQLException
	{
		try
		{
			// 使用内存中的HSQLDB数据库
			return DriverManager.getConnection("jdbc:hsqldb:mem:testdb", "sa", "");
		}
		catch (Exception e)
		{
			throw new SQLException("无法创建测试数据库连接: " + e.getMessage(), e);
		}
	}
}