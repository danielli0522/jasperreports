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
package net.sf.jasperreports.rdl;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

/**
 * RDL Report Renderer - 渲染转换后的RDL报表
 *
 * 这个类演示如何：
 * 1. 加载转换后的JRXML文件
 * 2. 编译成Jasper报表
 * 3. 使用模拟数据填充报表
 * 4. 导出为PDF/HTML等格式
 *
 * @author JasperReports RDL Import Extension
 */
public class RdlReportRenderer
{
	/**
	 * Employee数据Bean
	 */
	public static class Employee
	{
		private Integer employeeID;
		private String firstName;
		private String lastName;
		private String department;
		private Double salary;

		public Employee(Integer employeeID, String firstName, String lastName,
				String department, Double salary)
		{
			this.employeeID = employeeID;
			this.firstName = firstName;
			this.lastName = lastName;
			this.department = department;
			this.salary = salary;
		}

		public Integer getEmployeeID() { return employeeID; }
		public void setEmployeeID(Integer employeeID) { this.employeeID = employeeID; }

		public String getFirstName() { return firstName; }
		public void setFirstName(String firstName) { this.firstName = firstName; }

		public String getLastName() { return lastName; }
		public void setLastName(String lastName) { this.lastName = lastName; }

		public String getDepartment() { return department; }
		public void setDepartment(String department) { this.department = department; }

		public Double getSalary() { return salary; }
		public void setSalary(Double salary) { this.salary = salary; }
	}

	public static void main(String[] args)
	{
		System.out.println("======================================================================");
		System.out.println("  RDL Report Renderer - 渲染转换后的报表");
		System.out.println("======================================================================");
		System.out.println();

		try
		{
			String jrxmlFile = "simple-detail-report-converted.jrxml";
			String jasperFile = "simple-detail-report-converted.jasper";
			String pdfFile = "simple-detail-report-output.pdf";
			String htmlFile = "simple-detail-report-output.html";

			// Step 1: 编译JRXML文件
			System.out.println("[1/4] 编译JRXML文件...");
			long start = System.currentTimeMillis();
			JasperReport jasperReport = JasperCompileManager.compileReport(jrxmlFile);
			JasperCompileManager.compileReportToFile(jrxmlFile, jasperFile);
			System.out.println("✅ 编译完成，耗时: " + (System.currentTimeMillis() - start) + " ms");
			System.out.println("   输出: " + jasperFile);
			System.out.println();

			// Step 2: 准备测试数据
			System.out.println("[2/4] 准备测试数据...");
			List<Employee> employeeList = createSampleData();
			JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(employeeList);
			System.out.println("✅ 已创建 " + employeeList.size() + " 条员工记录");
			System.out.println();

			// Step 3: 填充报表数据
			System.out.println("[3/4] 填充报表数据...");
			start = System.currentTimeMillis();
			Map<String, Object> parameters = new HashMap<>();
			JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);
			System.out.println("✅ 填充完成，耗时: " + (System.currentTimeMillis() - start) + " ms");
			System.out.println("   页数: " + jasperPrint.getPages().size());
			System.out.println();

			// Step 4: 导出为各种格式
			System.out.println("[4/4] 导出报表...");

			// 导出HTML (PDF需要额外依赖)
			start = System.currentTimeMillis();
			JasperExportManager.exportReportToHtmlFile(jasperPrint, htmlFile);
			System.out.println("✅ HTML导出完成，耗时: " + (System.currentTimeMillis() - start) + " ms");
			System.out.println("   输出: " + htmlFile);
			System.out.println();

			// 总结
			System.out.println("======================================================================");
			System.out.println("  ✨ 渲染完成！");
			System.out.println("======================================================================");
			System.out.println();
			System.out.println("生成的文件：");
			System.out.println("  🌐 " + new File(htmlFile).getAbsolutePath());
			System.out.println();
			System.out.println("您可以使用以下命令打开文件：");
			System.out.println("  open " + htmlFile);
			System.out.println();
		}
		catch (JRException e)
		{
			System.err.println();
			System.err.println("❌ 渲染失败:");
			System.err.println("======================================================================");
			e.printStackTrace();
			System.err.println("======================================================================");
			System.exit(1);
		}
		catch (Exception e)
		{
			System.err.println();
			System.err.println("❌ 未预期的错误:");
			System.err.println("======================================================================");
			e.printStackTrace();
			System.err.println("======================================================================");
			System.exit(1);
		}
	}

	/**
	 * 创建示例员工数据
	 */
	private static List<Employee> createSampleData()
	{
		List<Employee> employees = new ArrayList<>();

		// Engineering Department
		employees.add(new Employee(1001, "张", "伟", "工程部", 85000.0));
		employees.add(new Employee(1002, "李", "娜", "工程部", 92000.0));
		employees.add(new Employee(1003, "王", "强", "工程部", 78000.0));
		employees.add(new Employee(1004, "刘", "芳", "工程部", 95000.0));

		// Sales Department
		employees.add(new Employee(2001, "陈", "静", "销售部", 72000.0));
		employees.add(new Employee(2002, "杨", "勇", "销售部", 68000.0));
		employees.add(new Employee(2003, "赵", "敏", "销售部", 75000.0));

		// Marketing Department
		employees.add(new Employee(3001, "孙", "丽", "市场部", 70000.0));
		employees.add(new Employee(3002, "周", "杰", "市场部", 73000.0));
		employees.add(new Employee(3003, "吴", "军", "市场部", 71000.0));

		// HR Department
		employees.add(new Employee(4001, "郑", "霞", "人力资源部", 65000.0));
		employees.add(new Employee(4002, "钱", "波", "人力资源部", 67000.0));

		// Finance Department
		employees.add(new Employee(5001, "冯", "琳", "财务部", 80000.0));
		employees.add(new Employee(5002, "卫", "涛", "财务部", 82000.0));
		employees.add(new Employee(5003, "蒋", "颖", "财务部", 78000.0));

		return employees;
	}
}
