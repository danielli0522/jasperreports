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
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

/**
 * Represents a simplified RDL Report structure.
 * This model focuses on basic detail reports with text boxes and data binding.
 *
 * @author JasperReports RDL Import Extension
 */
@JacksonXmlRootElement(localName = "Report", namespace = "http://schemas.microsoft.com/sqlserver/reporting/2016/01/reportdefinition")
public class RdlReport
{
	@JacksonXmlProperty(localName = "Name", namespace = "http://schemas.datadynamics.com/reporting/2005/02/reportdefinition")
	private String name;

	@JacksonXmlProperty(localName = "DataSets")
	private RdlDataSets dataSets;

	@JacksonXmlProperty(localName = "Body")
	private RdlBody body;

	@JacksonXmlProperty(localName = "Width")
	private String width;

	@JacksonXmlProperty(localName = "Page")
	private RdlPage page;

	public String getName()
	{
		return name;
	}

	public void setName(String name)
	{
		this.name = name;
	}

	public RdlDataSets getDataSets()
	{
		return dataSets;
	}

	public void setDataSets(RdlDataSets dataSets)
	{
		this.dataSets = dataSets;
	}

	public RdlBody getBody()
	{
		return body;
	}

	public void setBody(RdlBody body)
	{
		this.body = body;
	}

	public String getWidth()
	{
		return width;
	}

	public void setWidth(String width)
	{
		this.width = width;
	}

	public RdlPage getPage()
	{
		return page;
	}

	public void setPage(RdlPage page)
	{
		this.page = page;
	}
}
