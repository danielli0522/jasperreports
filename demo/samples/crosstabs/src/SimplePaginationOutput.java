/*
 * JasperReports - Free Java Reporting Library.
 * Copyright (C) 2001 - 2025 Cloud Software Group, Inc. All rights reserved.
 * http://www.jaspersoft.com
 */

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.util.JRLoader;

/**
 * 简单分页输出测试 - 使用空数据源生成报表以查看分页结构
 */
public class SimplePaginationOutput
{

	/**
	 * 主方法
	 */
	public static void main(String[] args)
	{
		try
		{
			SimplePaginationOutput output = new SimplePaginationOutput();

			System.out.println("=== JasperReports 分页输出测试 ===\n");

			output.generatePaginationOutput();
		}
		catch (Exception e)
		{
			e.printStackTrace();
		}
	}

	/**
	 * 生成分页输出
	 */
	public void generatePaginationOutput() throws JRException
	{
		// 创建空数据源 - 只生成报表结构，不需要真实数据
		JREmptyDataSource emptyDataSource = new JREmptyDataSource(50); // 50条空记录

		Map<String, Object> parameters = new HashMap<>();

		String[] reportFiles = {
			"target/reports/ShipmentsReport.jasper",
			"target/reports/OrdersReport.jasper",
			"target/reports/ProductsReport.jasper",
			"target/reports/LateOrdersReport.jasper",
			"target/reports/ShippingFreightCrosstabReport.jasper"
		};

		System.out.println("正在生成分页输出文件...\n");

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
						emptyDataSource
					);

					long fillTime = System.currentTimeMillis() - start;

					// 分析分页
					analyzePagination(jasperPrint, file.getName(), fillTime);

					// 生成输出文件
					generateOutputFiles(jasperPrint, file.getName());

				}
				catch (Exception e)
				{
					System.err.println("  错误: " + e.getMessage());
				}
			}
			else
			{
				System.out.println("文件不存在: " + reportFile);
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
			for (int i = 0; i < Math.min(pageCount, 3); i++)
			{
				System.out.println("    第 " + (i + 1) + " 页: " +
					jasperPrint.getPages().get(i).getElements().size() +
					" 个元素");
			}

			if (pageCount > 3)
			{
				System.out.println("    ... (还有 " + (pageCount - 3) + " 页)");
			}

			// 分页分析
			System.out.println("  分页分析:");
			if (pageCount == 1)
			{
				System.out.println("    - 空数据源适合单页显示");
			}
			else
			{
				System.out.println("    - 即使是空数据源也产生了多页，说明报表结构较大");
				System.out.println("    - 实际数据填充时页数可能会更多");
			}
		}

		System.out.println();
	}

	/**
	 * 生成输出文件
	 */
	private void generateOutputFiles(JasperPrint jasperPrint, String reportName) throws JRException
	{
		String baseName = reportName.replace(".jasper", "");

		try
		{
			// 生成XML文件 (显示完整结构)
			String xmlFileName = "target/" + baseName + "_structure.xml";
			JasperExportManager.exportReportToXmlFile(jasperPrint, xmlFileName, false);
			File xmlFile = new File(xmlFileName);
			if (xmlFile.exists())
			{
				System.out.println("  ✓ 生成XML结构文件: " + xmlFile.getName() + " (" + xmlFile.length() + " bytes)");
			}

			// 生成HTML文件
			String htmlFileName = "target/" + baseName + "_preview.html";
			JasperExportManager.exportReportToHtmlFile(jasperPrint, htmlFileName);
			File htmlFile = new File(htmlFileName);
			if (htmlFile.exists())
			{
				System.out.println("  ✓ 生成HTML预览文件: " + htmlFile.getName() + " (" + htmlFile.length() + " bytes)");
			}

			// 如果有多页，生成PDF来显示实际分页效果
			if (jasperPrint.getPages().size() > 1)
			{
				String pdfFileName = "target/" + baseName + "_pagination.pdf";
				JasperExportManager.exportReportToPdfFile(jasperPrint, pdfFileName);
				File pdfFile = new File(pdfFileName);
				if (pdfFile.exists())
				{
					System.out.println("  ✓ 生成PDF分页文件: " + pdfFile.getName() + " (" + pdfFile.length() + " bytes)");
				}
			}

		}
		catch (Exception e)
		{
			System.err.println("  生成输出文件时出错: " + e.getMessage());
		}

		System.out.println();
	}
}