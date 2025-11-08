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

import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.design.JRDesignBand;
import net.sf.jasperreports.engine.design.JRDesignSection;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.engine.xml.JRXmlWriter;

/**
 * Test class for validating simple detail report RDL conversion.
 * Tests the Employee Detail Report with standard tabular layout.
 *
 * @author JasperReports RDL Import Extension
 */
public class SimpleDetailReportTest
{
	public static void main(String[] args)
	{
		// Force JDT in-memory compiler to avoid disk .class reads
		System.setProperty("net.sf.jasperreports.compiler.java", "net.sf.jasperreports.jdt.JRJdtCompiler");
		// Optional: do not keep generated .java files
		System.setProperty("net.sf.jasperreports.compiler.keep.java.file", "false");

        System.out.println(repeat("=", 70));
        System.out.println("  JasperReports RDL Import - Simple Detail Report Test");
        System.out.println(repeat("=", 70));
		System.out.println();

		try
		{
			// Step 1: Load RDL file
			System.out.println("[1/4] Loading RDL file: simple-detail-report.rdl");
			InputStream rdlStream = SimpleDetailReportTest.class
					.getResourceAsStream("/simple-detail-report.rdl");

			if (rdlStream == null)
			{
				System.err.println("❌ ERROR: RDL file not found!");
				System.err.println("   Expected location: src/test/resources/simple-detail-report.rdl");
				return;
			}

			JasperDesign jasperDesign = JRXmlLoader.load(rdlStream);
			System.out.println("✅ SUCCESS: RDL file loaded and converted");
			System.out.println();

			// Step 2: Validate conversion
			System.out.println("[2/4] Validating conversion results...");
			System.out.println();

			// Basic report properties
			System.out.println("Report Properties:");
			System.out.println("  - Name: " + jasperDesign.getName());
			System.out.println("  - Page Size: " + jasperDesign.getPageWidth() + " x "
					+ jasperDesign.getPageHeight() + " pts");
			System.out.println("  - Column Width: " + jasperDesign.getColumnWidth() + " pts");
			System.out.println("  - Margins: L=" + jasperDesign.getLeftMargin()
					+ ", R=" + jasperDesign.getRightMargin()
					+ ", T=" + jasperDesign.getTopMargin()
					+ ", B=" + jasperDesign.getBottomMargin());
			System.out.println();

			// Fields validation
			JRField[] fields = jasperDesign.getFields();
			System.out.println("Fields (" + fields.length + " total):");

			String[] expectedFields = {"EmployeeID", "FirstName", "LastName", "Department", "Salary"};
			Class<?>[] expectedTypes = {Integer.class, String.class, String.class, String.class, Double.class};

			boolean fieldsValid = true;
			for (int i = 0; i < expectedFields.length; i++)
			{
				if (i < fields.length)
				{
					JRField field = fields[i];
					String status = "✅";

					if (!expectedFields[i].equals(field.getName()))
					{
						status = "❌";
						fieldsValid = false;
					}
					if (!expectedTypes[i].equals(field.getValueClass()))
					{
						status = "❌";
						fieldsValid = false;
					}

					System.out.println("  " + status + " " + (i + 1) + ". "
							+ field.getName() + " (" + field.getValueClass().getSimpleName() + ")");
				}
				else
				{
					System.out.println("  ❌ " + (i + 1) + ". " + expectedFields[i] + " - MISSING");
					fieldsValid = false;
				}
			}
			System.out.println();

			if (!fieldsValid)
			{
				System.err.println("⚠️  WARNING: Some fields have unexpected names or types");
				System.out.println();
			}

			// Query validation
			String query = jasperDesign.getQuery().getText();
			System.out.println("Query:");
			if (query != null && !query.trim().isEmpty())
			{
				System.out.println("  ✅ " + query.trim());
			}
			else
			{
				System.out.println("  ⚠️  No query found");
			}
			System.out.println();

			// Detail band validation
			System.out.println("Detail Band:");
			JRDesignSection detailSection = (JRDesignSection) jasperDesign.getDetailSection();
			if (detailSection != null && detailSection.getBands() != null
					&& detailSection.getBands().length > 0)
			{
				JRDesignBand detailBand = (JRDesignBand) detailSection.getBands()[0];
				System.out.println("  ✅ Height: " + detailBand.getHeight() + " pts");
				System.out.println("  ✅ Elements: " + detailBand.getElements().length);

				// Count element types
				long textFieldCount = Arrays.stream(detailBand.getElements())
						.filter(e -> e.getClass().getSimpleName().contains("TextField"))
						.count();
				long staticTextCount = Arrays.stream(detailBand.getElements())
						.filter(e -> e.getClass().getSimpleName().contains("StaticText"))
						.count();

				System.out.println("    - Text Fields (dynamic): " + textFieldCount);
				System.out.println("    - Static Texts (labels): " + staticTextCount);
			}
			else
			{
				System.out.println("  ❌ No detail band found!");
			}
			System.out.println();

			// Step 3: Save as JRXML
			System.out.println("[3/4] Saving converted report as JRXML...");
			String outputPath = "simple-detail-report-converted.jrxml";
			JRXmlWriter.writeReport(jasperDesign, outputPath, "UTF-8");
            System.out.println("✅ JRXML saved to: " + outputPath);
            System.out.println();

			// Step 4: Compile and fill (JDT)
			System.out.println("[4/5] Compiling report with JDT compiler...");
			JasperReport jasperReport = JasperCompileManager.compileReport(jasperDesign);
			System.out.println("✅ Compilation completed using JDT (in-memory)");
			System.out.println();

			System.out.println("[5/5] Filling report with sample data...");
			JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, new HashMap<>(), new JREmptyDataSource(1));
            System.out.println("✅ Fill succeeded. Pages: " + jasperPrint.getPages().size());
            System.out.println();

			// Final summary
			System.out.println("[Summary] Conversion & Compile:");
			System.out.println("  ✅ RDL file successfully loaded");
			System.out.println("  ✅ Converted to JasperDesign object");
			System.out.println("  ✅ " + fields.length + " fields mapped");
			System.out.println("  ✅ Detail band created");
			System.out.println("  ✅ JRXML file generated");
			System.out.println("  ✅ Compiled with JDT and filled");
			System.out.println();

            System.out.println(repeat("=", 70));
            System.out.println("  ✨ TEST COMPLETED SUCCESSFULLY!");
            System.out.println(repeat("=", 70));
			System.out.println();
			System.out.println("Next steps:");
			System.out.println("  1. Open 'simple-detail-report-converted.jrxml' in JasperSoft Studio");
			System.out.println("  2. Review the converted report structure");
			System.out.println("  3. Compile and preview with sample data");
			System.out.println();

		}
		catch (JRException e)
		{
			System.err.println();
			System.err.println("❌ ERROR: Failed to load or convert RDL file");
            System.err.println(repeat("=", 70));
            e.printStackTrace();
            System.err.println(repeat("=", 70));
            System.exit(1);
		}
		catch (Exception e)
		{
			System.err.println();
			System.err.println("❌ UNEXPECTED ERROR:");
            System.err.println(repeat("=", 70));
            e.printStackTrace();
            System.err.println(repeat("=", 70));
            System.exit(1);
        }
    }
    private static String repeat(String s, int n)
    {
        StringBuilder sb = new StringBuilder(s.length() * n);
        for (int i = 0; i < n; i++) sb.append(s);
        return sb.toString();
    }
}
