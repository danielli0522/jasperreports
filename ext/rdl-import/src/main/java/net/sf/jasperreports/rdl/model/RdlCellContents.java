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
 * Represents cell contents in RDL Tablix.
 */
public class RdlCellContents
{
	@JacksonXmlProperty(localName = "Textbox")
	private RdlTextbox textbox;

	@JacksonXmlProperty(localName = "RowSpan")
	private Integer rowSpan;

	@JacksonXmlProperty(localName = "ColSpan")
	private Integer colSpan;

	public RdlTextbox getTextbox()
	{
		return textbox;
	}

	public void setTextbox(RdlTextbox textbox)
	{
		this.textbox = textbox;
	}

	public Integer getRowSpan()
	{
		return rowSpan;
	}

	public void setRowSpan(Integer rowSpan)
	{
		this.rowSpan = rowSpan;
	}

	public Integer getColSpan()
	{
		return colSpan;
	}

	public void setColSpan(Integer colSpan)
	{
		this.colSpan = colSpan;
	}
}
