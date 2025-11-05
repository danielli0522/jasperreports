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
import java.util.Optional;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import javax.xml.stream.events.XMLEvent;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRTemplate;
import net.sf.jasperreports.engine.JasperReportsContext;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.ReportLoader;
import net.sf.jasperreports.rdl.model.RdlReport;

/**
 * ReportLoader implementation for RDL (Report Definition Language) files.
 * This loader detects RDL XML format and converts it to JasperDesign.
 *
 * @author JasperReports RDL Import Extension
 */
public class RdlReportLoader implements ReportLoader
{
	private static final Log log = LogFactory.getLog(RdlReportLoader.class);

	private static final RdlReportLoader INSTANCE = new RdlReportLoader();

	// RDL root element name
	private static final String RDL_ROOT_ELEMENT = "Report";

	// RDL namespace (can be one of several versions)
	private static final String RDL_NAMESPACE_PREFIX = "http://schemas.microsoft.com/sqlserver/reporting/";

	public static RdlReportLoader instance()
	{
		return INSTANCE;
	}

	@Override
	public Optional<JasperDesign> loadReport(JasperReportsContext context, byte[] data) throws JRException
	{
		boolean detectedRdl = detectRdlXML(data);
		if (detectedRdl)
		{
			if (log.isDebugEnabled())
			{
				log.debug("Detected RDL format, converting to JasperDesign");
			}

			// Parse RDL
			RdlReport rdlReport = RdlXmlParser.getInstance().parse(data);

			// Convert to JasperDesign
			RdlToJasperConverter converter = new RdlToJasperConverter();
			JasperDesign jasperDesign = converter.convert(rdlReport);

			return Optional.of(jasperDesign);
		}
		return Optional.empty();
	}

	@Override
	public Optional<JRTemplate> loadTemplate(JasperReportsContext context, byte[] data)
	{
		// RDL doesn't support templates in the same way as JRXML
		return Optional.empty();
	}

	/**
	 * Detect if the XML data is an RDL file by checking for the Report root element
	 * and RDL namespace.
	 *
	 * @param data the XML data
	 * @return true if RDL format detected, false otherwise
	 */
	protected boolean detectRdlXML(byte[] data)
	{
		ByteArrayInputStream dataStream = new ByteArrayInputStream(data);

		XMLInputFactory inputFactory = XMLInputFactory.newInstance();
		inputFactory.setProperty(XMLInputFactory.IS_NAMESPACE_AWARE, Boolean.TRUE);
		inputFactory.setProperty(XMLInputFactory.IS_REPLACING_ENTITY_REFERENCES, Boolean.FALSE);
		inputFactory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);

		try
		{
			XMLStreamReader reader = inputFactory.createXMLStreamReader(dataStream);

			boolean foundRoot = false;
			boolean ended = false;
			read:
			while (!ended && reader.hasNext())
			{
				reader.next();
				switch (reader.getEventType())
				{
				case XMLEvent.START_ELEMENT:
					String localName = reader.getLocalName();
					String namespaceURI = reader.getNamespaceURI();

					// Check if this is an RDL Report element
					if (RDL_ROOT_ELEMENT.equals(localName)
							&& namespaceURI != null
							&& namespaceURI.startsWith(RDL_NAMESPACE_PREFIX))
					{
						foundRoot = true;
					}
					break read;
				}
			}
			return foundRoot;
		}
		catch (XMLStreamException e)
		{
			if (log.isDebugEnabled())
			{
				log.debug("Failed to detect RDL format: " + e.getMessage());
			}
			return false;
		}
	}
}
