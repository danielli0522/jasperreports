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
import java.util.List;

import net.sf.jasperreports.rdl.model.RdlReport;
import net.sf.jasperreports.rdl.model.RdlTablix;

/**
 * Test for parsing RDL files with Tablix elements.
 */
public class TablixParseTest
{
	public static void main(String[] args)
	{
		try
		{
			testParseTablixReport();
			System.out.println("\n✓ All tests passed!");
		}
		catch (Exception e)
		{
			System.err.println("✗ Test failed: " + e.getMessage());
			e.printStackTrace();
			System.exit(1);
		}
	}

	public static void testParseTablixReport() throws Exception
	{
		System.out.println("=== Testing Tablix Parsing ===\n");

		// Load the RDLX file with Tablix
		try (InputStream input = TablixParseTest.class.getResourceAsStream("/交叉报表2.rdlx"))
		{
			if (input == null)
			{
				throw new Exception("Cannot find test file: 交叉报表2.rdlx");
			}

			// Parse the RDL XML
			RdlXmlParser parser = RdlXmlParser.getInstance();
			RdlReport report = parser.parse(input);

			// Verify basic report structure
			if (report == null)
			{
				throw new AssertionError("Report should not be null");
			}
			if (report.getBody() == null)
			{
				throw new AssertionError("Report body should not be null");
			}
			if (report.getBody().getReportItems() == null)
			{
				throw new AssertionError("Report items should not be null");
			}

			// Verify Tablix elements
			List<RdlTablix> tablixList = report.getBody().getReportItems().getTablix();
			if (tablixList == null)
			{
				throw new AssertionError("Tablix list should not be null");
			}
			if (tablixList.isEmpty())
			{
				throw new AssertionError("Tablix list should not be empty");
			}

			// Get the first Tablix
			RdlTablix tablix = tablixList.get(0);
			if (tablix == null)
			{
				throw new AssertionError("First Tablix should not be null");
			}
			if (!"矩表1".equals(tablix.getName()))
			{
				throw new AssertionError("Tablix name should be '矩表1', but was: " + tablix.getName());
			}

			// Verify Tablix corner
			if (tablix.getTablixCorner() == null)
			{
				throw new AssertionError("Tablix corner should not be null");
			}
			if (tablix.getTablixCorner().getTablixCornerRows() == null)
			{
				throw new AssertionError("Tablix corner rows should not be null");
			}

			// Verify Tablix body
			if (tablix.getTablixBody() == null)
			{
				throw new AssertionError("Tablix body should not be null");
			}
			if (tablix.getTablixBody().getTablixColumns() == null)
			{
				throw new AssertionError("Tablix columns should not be null");
			}
			if (tablix.getTablixBody().getTablixRows() == null)
			{
				throw new AssertionError("Tablix rows should not be null");
			}

			// Verify Tablix hierarchies
			if (tablix.getTablixColumnHierarchy() == null)
			{
				throw new AssertionError("Column hierarchy should not be null");
			}
			if (tablix.getTablixRowHierarchy() == null)
			{
				throw new AssertionError("Row hierarchy should not be null");
			}

			// Verify DataSetName
			if (tablix.getDataSetName() == null)
			{
				throw new AssertionError("DataSetName should not be null");
			}
			if (!"【运营】2024全年可售货量统计".equals(tablix.getDataSetName()))
			{
				throw new AssertionError("DataSetName should be '【运营】2024全年可售货量统计', but was: " + tablix.getDataSetName());
			}

			// Print test results
			System.out.println("✓ Tablix parsing test passed!");
			System.out.println("  - Tablix name: " + tablix.getName());
			System.out.println("  - DataSet name: " + tablix.getDataSetName());
			System.out.println("  - Has corner: " + (tablix.getTablixCorner() != null));
			System.out.println("  - Has body: " + (tablix.getTablixBody() != null));
			System.out.println("  - Has column hierarchy: " + (tablix.getTablixColumnHierarchy() != null));
			System.out.println("  - Has row hierarchy: " + (tablix.getTablixRowHierarchy() != null));

			// Print column count if available
			if (tablix.getTablixBody().getTablixColumns() != null &&
				tablix.getTablixBody().getTablixColumns().getTablixColumn() != null)
			{
				int columnCount = tablix.getTablixBody().getTablixColumns().getTablixColumn().size();
				System.out.println("  - Column count: " + columnCount);
			}

			// Print row count if available
			if (tablix.getTablixBody().getTablixRows() != null &&
				tablix.getTablixBody().getTablixRows().getTablixRow() != null)
			{
				int rowCount = tablix.getTablixBody().getTablixRows().getTablixRow().size();
				System.out.println("  - Row count: " + rowCount);
			}
		}
	}
}
