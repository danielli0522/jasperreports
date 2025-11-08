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
 * Represents an RDL Textbox element.
 */
public class RdlTextbox
{
	@JacksonXmlProperty(isAttribute = true, localName = "Name")
	private String name;

	@JacksonXmlProperty(localName = "Paragraphs")
	private RdlParagraphs paragraphs;

	@JacksonXmlProperty(localName = "Top")
	private String top;

	@JacksonXmlProperty(localName = "Left")
	private String left;

	@JacksonXmlProperty(localName = "Height")
	private String height;

	@JacksonXmlProperty(localName = "Width")
	private String width;

	@JacksonXmlProperty(localName = "Value")
	private String value;

	@JacksonXmlProperty(localName = "CanGrow")
	private String canGrow;

	public String getName()
	{
		return name;
	}

	public void setName(String name)
	{
		this.name = name;
	}

	public RdlParagraphs getParagraphs()
	{
		return paragraphs;
	}

	public void setParagraphs(RdlParagraphs paragraphs)
	{
		this.paragraphs = paragraphs;
	}

	public String getTop()
	{
		return top;
	}

	public void setTop(String top)
	{
		this.top = top;
	}

	public String getLeft()
	{
		return left;
	}

	public void setLeft(String left)
	{
		this.left = left;
	}

	public String getHeight()
	{
		return height;
	}

	public void setHeight(String height)
	{
		this.height = height;
	}

	public String getWidth()
	{
		return width;
	}

	public void setWidth(String width)
	{
		this.width = width;
	}

	public String getValue()
	{
		return value;
	}

	public void setValue(String value)
	{
		this.value = value;
	}

	public String getCanGrow()
	{
		return canGrow;
	}

	public void setCanGrow(String canGrow)
	{
		this.canGrow = canGrow;
	}
}
