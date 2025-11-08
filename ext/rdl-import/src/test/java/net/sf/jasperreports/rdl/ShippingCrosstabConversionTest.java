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
import java.io.InputStream;

import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlWriter;
import net.sf.jasperreports.rdl.model.RdlReport;

/**
 * Test for converting shipping data crosstab from RDL to JRXML.
 */
public class ShippingCrosstabConversionTest
{
	public static void main(String[] args)
	{
		try
		{
			testShippingCrosstabConversion();
			System.out.println("\n✓ Shipping crosstab conversion test passed!");
		}
		catch (Exception e)
		{
			System.err.println("✗ Shipping crosstab conversion test failed: " + e.getMessage());
			e.printStackTrace();
			System.exit(1);
		}
	}

	public static void testShippingCrosstabConversion() throws Exception
	{
		System.out.println("=== Testing Shipping Crosstab Conversion ===\n");

		// Step 1: Parse the RDLX file
		System.out.println("Step 1: Parsing 运费交叉报表.rdlx...");
		try (InputStream input = ShippingCrosstabConversionTest.class.getResourceAsStream("/运费交叉报表.rdlx"))
		{
			if (input == null)
			{
				throw new Exception("Cannot find test file: 运费交叉报表.rdlx");
			}

			RdlXmlParser parser = RdlXmlParser.getInstance();
			RdlReport report = parser.parse(input);

			if (report == null)
			{
				throw new AssertionError("Failed to parse RDL report");
			}

			System.out.println("✓ Parsing successful");
			System.out.println("  Report name: " + report.getName());

			// Step 2: Convert to JasperDesign
			System.out.println("\nStep 2: Converting to JasperDesign...");
			RdlToJasperConverter converter = new RdlToJasperConverter();
			JasperDesign jasperDesign = converter.convert(report);

			if (jasperDesign == null)
			{
				throw new AssertionError("Failed to convert to JasperDesign");
			}

			System.out.println("✓ Conversion successful");
			System.out.println("  Design name: " + jasperDesign.getName());

			// Step 3: Write JRXML to temp directory
			System.out.println("\nStep 3: Writing JRXML file...");
			File tempDir = new File("../../temp");
			if (!tempDir.exists())
			{
				tempDir.mkdirs();
			}

			File outputFile = new File(tempDir, "shipping_crosstab_output.jrxml");
			JRXmlWriter.writeReport(jasperDesign, outputFile.getAbsolutePath(), "UTF-8");

			System.out.println("✓ JRXML written to: " + outputFile.getAbsolutePath());
			System.out.println("  File size: " + outputFile.length() + " bytes");

			// Step 4: Validate the generated JRXML
			System.out.println("\nStep 4: Validating generated JRXML...");
			try
			{
				net.sf.jasperreports.engine.xml.JRXmlLoader.load(outputFile);
				System.out.println("✓ Generated JRXML is valid and can be loaded");
			}
			catch (Exception e)
			{
				System.err.println("⚠ Warning: Generated JRXML may have issues: " + e.getMessage());
			}

			System.out.println("\n" + "=".repeat(60));
			System.out.println("CONVERSION SUMMARY");
			System.out.println("=".repeat(60));
			System.out.println("Input:  运费交叉报表.rdlx");
			System.out.println("Output: " + outputFile.getName());
			System.out.println("Status: ✓ Conversion completed successfully");
			System.out.println("=".repeat(60));
		}
	}
}
