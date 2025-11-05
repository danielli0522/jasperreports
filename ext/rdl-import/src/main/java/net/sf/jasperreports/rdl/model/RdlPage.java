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
package net.sf.jasperreports.rdl.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;

/**
 * Represents page properties in an RDL report.
 */
public class RdlPage
{
	@JacksonXmlProperty(localName = "PageHeight")
	private String pageHeight;

	@JacksonXmlProperty(localName = "PageWidth")
	private String pageWidth;

	public String getPageHeight()
	{
		return pageHeight;
	}

	public void setPageHeight(String pageHeight)
	{
		this.pageHeight = pageHeight;
	}

	public String getPageWidth()
	{
		return pageWidth;
	}

	public void setPageWidth(String pageWidth)
	{
		this.pageWidth = pageWidth;
	}
}
