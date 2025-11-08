import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.util.JRSaver;
import net.sf.jasperreports.engine.JasperExportManager;

/**
 * Demonstrates crosstab rendering with shipping freight data.
 * This test creates a row-to-column transformation showing order counts by country and freight range.
 */
public class ShippingCrosstabTest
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
			testShippingCrosstab();
			System.out.println("\n✓ Shipping crosstab rendering test passed!");
		}
		catch (Exception e)
		{
			System.err.println("✗ Shipping crosstab rendering test failed: " + e.getMessage());
			e.printStackTrace();
			System.exit(1);
		}
	}

	public static void testShippingCrosstab() throws Exception
	{
		System.out.println("=== Shipping Freight Crosstab Renderer ===\n");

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

		// Step 2: Load compiled jasper file
		System.out.println("\nStep 2: Loading compiled jasper file...");
		String jasperPath = "target/reports/ShippingFreightCrosstabReport.jasper";
		File jasperFile = new File(jasperPath);
		if (!jasperFile.exists())
		{
			throw new Exception("Jasper file not found: " + jasperFile.getAbsolutePath() + ". Please run 'mvn clean compile' first.");
		}

		JasperReport jasperReport = (JasperReport) net.sf.jasperreports.engine.util.JRLoader.loadObject(jasperFile);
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
		File outputDir = new File("target/reports");
		if (!outputDir.exists())
		{
			outputDir.mkdirs();
		}

		File jrprintFile = new File(outputDir, "shipping_freight_crosstab_output.jrprint");
		JRSaver.saveObject(jasperPrint, jrprintFile.getAbsolutePath());
		System.out.println("  ✓ JasperPrint saved: " + jrprintFile.getAbsolutePath());

		File pdfFile = new File(outputDir, "shipping_freight_crosstab_output.pdf");
		JasperExportManager.exportReportToPdfFile(jasperPrint, pdfFile.getAbsolutePath());
		System.out.println("  ✓ PDF exported: " + pdfFile.getAbsolutePath());

		// Summary
        System.out.println("\n" + repeat('=', 60));
        System.out.println("CROSSTAB REPORT SUMMARY");
        System.out.println(repeat('=', 60));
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
		System.out.println("  - " + jrprintFile.getName());
		System.out.println("  - " + pdfFile.getName());
        System.out.println(repeat('=', 60));
        }

        // JDK8 兼容的字符重复工具方法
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
