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

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.rdl.model.RdlReport;

/**
 * Parser for RDL (Report Definition Language) XML files.
 * Uses Jackson XML to deserialize RDL XML into Java objects.
 *
 * @author JasperReports RDL Import Extension
 */
public class RdlXmlParser
{
	private static final RdlXmlParser INSTANCE = new RdlXmlParser();

	private final XmlMapper xmlMapper;

	private RdlXmlParser()
	{
		this.xmlMapper = new XmlMapper();
		// Configure XML mapper to ignore unknown properties
		xmlMapper.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
	}

	public static RdlXmlParser getInstance()
	{
		return INSTANCE;
	}

	/**
	 * Parse RDL XML from byte array.
	 *
	 * @param data the RDL XML data as byte array
	 * @return parsed RdlReport object
	 * @throws JRException if parsing fails
	 */
	public RdlReport parse(byte[] data) throws JRException
	{
		try
		{
			ByteArrayInputStream inputStream = new ByteArrayInputStream(data);
			return parse(inputStream);
		}
		catch (Exception e)
		{
			throw new JRException("Failed to parse RDL XML", e);
		}
	}

	/**
	 * Parse RDL XML from input stream.
	 *
	 * @param inputStream the RDL XML input stream
	 * @return parsed RdlReport object
	 * @throws JRException if parsing fails
	 */
	public RdlReport parse(InputStream inputStream) throws JRException
	{
		try
		{
			return xmlMapper.readValue(inputStream, RdlReport.class);
		}
		catch (Exception e)
		{
			throw new JRException("Failed to parse RDL XML", e);
		}
	}
}
