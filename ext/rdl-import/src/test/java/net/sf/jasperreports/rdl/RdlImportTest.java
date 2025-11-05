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

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.engine.xml.JRXmlWriter;

/**
 * Test class demonstrating RDL import functionality.
 * This example shows how to load an RDL file and convert it to JRXML.
 *
 * @author JasperReports RDL Import Extension
 */
public class RdlImportTest
{
	/**
	 * Main method to test RDL import.
	 * Loads a sample RDL file and converts it to JRXML format.
	 *
	 * @param args command line arguments (not used)
	 */
	public static void main(String[] args)
	{
		try
		{
			System.out.println("=== JasperReports RDL Import Test ===\n");

			// Load RDL file using JRXmlLoader
			// The RdlReportLoader will be automatically discovered and used
			System.out.println("Loading RDL file...");
			InputStream rdlStream = RdlImportTest.class.getResourceAsStream("/sample-orders-report.rdl");

			if (rdlStream == null)
			{
				System.err.println("ERROR: Sample RDL file not found!");
				return;
			}

			JasperDesign jasperDesign = JRXmlLoader.load(rdlStream);

			System.out.println("SUCCESS: RDL file loaded and converted to JasperDesign!");
			System.out.println("\nReport Details:");
			System.out.println("  Name: " + jasperDesign.getName());
			System.out.println("  Page Width: " + jasperDesign.getPageWidth());
			System.out.println("  Page Height: " + jasperDesign.getPageHeight());
			System.out.println("  Field Count: " + jasperDesign.getFields().length);

			if (jasperDesign.getFields().length > 0)
			{
				System.out.println("\nFields:");
				for (int i = 0; i < jasperDesign.getFields().length; i++)
				{
					System.out.println("    " + (i + 1) + ". " + jasperDesign.getFields()[i].getName()
							+ " (" + jasperDesign.getFields()[i].getValueClass().getSimpleName() + ")");
				}
			}

			// Save as JRXML
			String outputPath = "sample-orders-converted.jrxml";
			System.out.println("\nSaving converted report to: " + outputPath);
			JRXmlWriter.writeReport(jasperDesign, outputPath, "UTF-8");

			System.out.println("SUCCESS: JRXML file saved!");
			System.out.println("\nYou can now open the file in JasperSoft Studio or use it with JasperReports.");

		}
		catch (JRException e)
		{
			System.err.println("ERROR: Failed to load or convert RDL file");
			e.printStackTrace();
		}
	}
}
