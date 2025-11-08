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

import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.engine.util.JRSaver;
import net.sf.jasperreports.engine.JasperExportManager;

/**
 * Test to fill the shipping crosstab report using pre-compiled jasper file.
 */
public class ShippingCrosstabFillTest
{
	public static class ShippingData
	{
		private String country;
		private Integer freight;
		private String orderDate;
		private String freightRange;

		public ShippingData(String country, Integer freight, String orderDate)
		{
			this.country = country;
			this.freight = freight;
			this.orderDate = orderDate;

			// Calculate freight range
			if (freight < 100)
			{
				this.freightRange = "0-100";
			}
			else if (freight < 200)
			{
				this.freightRange = "100-200";
			}
			else if (freight < 300)
			{
				this.freightRange = "200-300";
			}
			else if (freight < 400)
			{
				this.freightRange = "300-400";
			}
			else
			{
				this.freightRange = "400+";
			}
		}

		public String getCountry() { return country; }
		public void setCountry(String country) { this.country = country; }

		public Integer getFreight() { return freight; }
		public void setFreight(Integer freight) { this.freight = freight; }

		public String getOrderDate() { return orderDate; }
		public void setOrderDate(String orderDate) { this.orderDate = orderDate; }

		public String getFreightRange() { return freightRange; }
		public void setFreightRange(String freightRange) { this.freightRange = freightRange; }
	}

	public static void main(String[] args)
	{
		try
		{
			testShippingCrosstabFill();
			System.out.println("\n✓ Shipping crosstab fill test passed!");
		}
		catch (Exception e)
		{
			System.err.println("✗ Shipping crosstab fill test failed: " + e.getMessage());
			e.printStackTrace();
			System.exit(1);
		}
	}

	public static void testShippingCrosstabFill() throws Exception
	{
		System.out.println("=== Shipping Freight Crosstab Fill Test ===\n");

		// Step 1: Prepare data
		System.out.println("Step 1: Preparing shipping data...");
		List<ShippingData> dataList = new ArrayList<>();
		dataList.add(new ShippingData("美国", 150, "2024-01-15"));
		dataList.add(new ShippingData("美国", 250, "2024-02-10"));
		dataList.add(new ShippingData("美国", 320, "2024-03-05"));
		dataList.add(new ShippingData("英国", 180, "2024-01-20"));
		dataList.add(new ShippingData("英国", 320, "2024-02-05"));
		dataList.add(new ShippingData("德国", 95, "2024-01-10"));
		dataList.add(new ShippingData("德国", 280, "2024-02-15"));

		System.out.println("  Total records: " + dataList.size());
		System.out.println("  Data breakdown:");
		for (ShippingData data : dataList)
		{
			System.out.println("    " + data.getCountry() + " | " + data.getFreight() + " | " + data.getOrderDate() + " | Range: " + data.getFreightRange());
		}

		// Step 2: Load pre-compiled jasper file
		System.out.println("\nStep 2: Loading pre-compiled jasper file...");
		String jasperPath = "../../temp/ShippingFreightCrosstabReport.jasper";
		File jasperFile = new File(jasperPath);
		if (!jasperFile.exists())
		{
			throw new Exception("Jasper file not found: " + jasperFile.getAbsolutePath());
		}

		JasperReport jasperReport = (JasperReport) JRLoader.loadObject(jasperFile);
		System.out.println("  ✓ Jasper file loaded successfully");

		// Step 3: Fill report
		System.out.println("\nStep 3: Filling report with data...");
		Map<String, Object> parameters = new HashMap<>();
		JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(dataList);

		JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);
		System.out.println("  ✓ Report filled successfully");
		System.out.println("  Pages generated: " + jasperPrint.getPages().size());

		// Step 4: Save outputs
		System.out.println("\nStep 4: Saving outputs...");
		File tempDir = new File("../../temp");

		File jrprintFile = new File(tempDir, "shipping_freight_crosstab_output.jrprint");
		JRSaver.saveObject(jasperPrint, jrprintFile.getAbsolutePath());
		System.out.println("  ✓ JasperPrint saved: " + jrprintFile.getAbsolutePath());

		// Skip PDF export to avoid dependency issues
		// File pdfFile = new File(tempDir, "shipping_freight_crosstab_output.pdf");
		// JasperExportManager.exportReportToPdfFile(jasperPrint, pdfFile.getAbsolutePath());
		// System.out.println("  ✓ PDF exported: " + pdfFile.getAbsolutePath());

		// Summary
		System.out.println("\n" + "=".repeat(70));
		System.out.println("CROSSTAB REPORT SUMMARY");
		System.out.println("=".repeat(70));
		System.out.println("Input Data: 7 shipping records");
		System.out.println("Countries: 美国 (3), 英国 (2), 德国 (2)");
		System.out.println("Freight Ranges: 0-100 (1), 100-200 (2), 200-300 (2), 300-400 (2)");
		System.out.println("\nExpected Crosstab Output (row-to-column transformation):");
		System.out.println("国家  | 0-100 | 100-200 | 200-300 | 300-400 | 总计");
		System.out.println("------|-------|---------|---------|---------|-----");
		System.out.println("美国  |   0   |    1    |    1    |    1    |  3");
		System.out.println("英国  |   0   |    1    |    0    |    1    |  2");
		System.out.println("德国  |   1   |    0    |    1    |    0    |  2");
		System.out.println("------|-------|---------|---------|---------|-----");
		System.out.println("总计  |   1   |    2    |    2    |    2    |  7");
		System.out.println("\nOutput Files:");
		System.out.println("  - " + jrprintFile.getName() + " (" + jrprintFile.length() + " bytes)");
		System.out.println("\nThe .jrprint file contains the rendered crosstab report.");
		System.out.println("You can view it using JasperReports viewers or export it to PDF/HTML.");
		System.out.println("=".repeat(70));
	}
}
