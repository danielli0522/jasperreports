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

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.base.JRBoxPen;
import net.sf.jasperreports.engine.design.JRDesignBand;
import net.sf.jasperreports.engine.design.JRDesignExpression;
import net.sf.jasperreports.engine.design.JRDesignField;
import net.sf.jasperreports.engine.design.JRDesignQuery;
import net.sf.jasperreports.engine.design.JRDesignSection;
import net.sf.jasperreports.engine.design.JRDesignStaticText;
import net.sf.jasperreports.engine.design.JRDesignTextField;
import net.sf.jasperreports.engine.design.JRDesignImage;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.type.HorizontalTextAlignEnum;
import net.sf.jasperreports.engine.type.VerticalTextAlignEnum;
import net.sf.jasperreports.engine.JRLineBox;
import net.sf.jasperreports.engine.type.ScaleImageEnum;
import net.sf.jasperreports.rdl.model.*;

/**
 * Converter from RDL (Report Definition Language) to JasperDesign.
 * Handles the transformation of RDL report structure to JRXML format.
 *
 * @author JasperReports RDL Import Extension
 */
public class RdlToJasperConverter
{
	// Pattern to match RDL field expressions like =Fields!FieldName.Value
	private static final Pattern FIELD_EXPRESSION_PATTERN =
		Pattern.compile("=Fields!([\\w]+)\\.Value", Pattern.CASE_INSENSITIVE);

	private final ExpressionTranslator exprTranslator = new ExpressionTranslator();

	/**
	 * Convert RDL report to JasperDesign.
	 *
	 * @param rdlReport the RDL report object
	 * @return JasperDesign object
	 * @throws JRException if conversion fails
	 */
	public JasperDesign convert(RdlReport rdlReport) throws JRException
	{
		JasperDesign jasperDesign = new JasperDesign();
		jasperDesign.setName("RDL_Import");

		// Convert page dimensions
		convertPageDimensions(rdlReport, jasperDesign);

		// Convert fields from DataSet
		convertFields(rdlReport, jasperDesign);

		// Convert body to detail band
		convertBody(rdlReport, jasperDesign);

		return jasperDesign;
	}

	/**
	 * Convert RDL page dimensions to JasperDesign.
	 */
	private void convertPageDimensions(RdlReport rdlReport, JasperDesign jasperDesign)
	{
		// Default page size: Letter (8.5 x 11 inches = 612 x 792 points)
		int pageWidth = 612;
		int pageHeight = 792;

		// Parse page dimensions if available
		if (rdlReport.getPage() != null)
		{
			RdlPage page = rdlReport.getPage();
			if (page.getPageWidth() != null)
			{
				pageWidth = convertDimensionToPixels(page.getPageWidth());
			}
			if (page.getPageHeight() != null)
			{
				pageHeight = convertDimensionToPixels(page.getPageHeight());
			}
		}
		else if (rdlReport.getWidth() != null)
		{
			pageWidth = convertDimensionToPixels(rdlReport.getWidth());
		}

		jasperDesign.setPageWidth(pageWidth);
		jasperDesign.setPageHeight(pageHeight);
		jasperDesign.setColumnWidth(pageWidth - 40); // Default margins
		jasperDesign.setLeftMargin(20);
		jasperDesign.setRightMargin(20);
		jasperDesign.setTopMargin(20);
		jasperDesign.setBottomMargin(20);
	}

	/**
	 * Convert RDL fields to JasperDesign fields.
	 */
	private void convertFields(RdlReport rdlReport, JasperDesign jasperDesign) throws JRException
	{
		if (rdlReport.getDataSets() == null || rdlReport.getDataSets().getDataSet() == null)
		{
			return;
		}

		List<RdlDataSet> dataSets = rdlReport.getDataSets().getDataSet();
		if (dataSets.isEmpty())
		{
			return;
		}

		// Use the first dataset (main dataset)
		RdlDataSet dataSet = dataSets.get(0);
		if (dataSet.getFields() == null || dataSet.getFields().getField() == null)
		{
			return;
		}

		// Convert each field
		for (RdlField rdlField : dataSet.getFields().getField())
		{
			JRDesignField jrField = new JRDesignField();

			// Convert field name to Java Bean naming convention (first letter lowercase)
			String fieldName = rdlField.getName();
			String beanFieldName = fieldName.substring(0, 1).toLowerCase() + fieldName.substring(1);
			jrField.setName(beanFieldName);

			// Map RDL type to Java class
			Class<?> fieldClass = mapRdlTypeToJavaClass(rdlField.getTypeName());
			jrField.setValueClass(fieldClass);

			jasperDesign.addField(jrField);
		}

		// Skip setting query; demo uses bean data source. Setting SQL here
		// would require a SQL query executer and a JDBC connection.
	}

	/**
	 * Convert RDL body to JasperDesign bands (title, columnHeader, detail).
	 */
	private void convertBody(RdlReport rdlReport, JasperDesign jasperDesign) throws JRException
	{
		if (rdlReport.getBody() == null || rdlReport.getBody().getReportItems() == null)
		{
			return;
		}

		RdlReportItems reportItems = rdlReport.getBody().getReportItems();

		List<RdlTextbox> textboxes = reportItems.getTextbox() == null ? new ArrayList<>() : reportItems.getTextbox();
		List<RdlImage> images = reportItems.getImage() == null ? new ArrayList<>() : reportItems.getImage();
		List<RdlTablix> tablixes = reportItems.getTablix() == null ? new ArrayList<>() : reportItems.getTablix();

		// Classify textboxes into title, columnHeader, and detail
		List<RdlTextbox> titleElements = new ArrayList<>();
		List<RdlTextbox> columnHeaderElements = new ArrayList<>();
		List<RdlTextbox> detailElements = new ArrayList<>();

		for (RdlTextbox textbox : textboxes)
		{
			String value = extractTextboxValue(textbox);
			String name = textbox.getName();

			// Check if it's a field expression (detail element)
			Matcher matcher = FIELD_EXPRESSION_PATTERN.matcher(value == null ? "" : value);
			if (matcher.matches())
			{
				detailElements.add(textbox);
			}
			// Check if it's a column header (name contains "Header")
			else if (name != null && name.toLowerCase().contains("header"))
			{
				columnHeaderElements.add(textbox);
			}
			// Otherwise it's a title or static text
			else
			{
				titleElements.add(textbox);
			}
		}

		// Create title band if there are title elements or images
		if (!titleElements.isEmpty() || !images.isEmpty())
		{
			int titleHeight = Math.max(calculateBandHeight(titleElements), calculateImageBandHeight(images));
			JRDesignBand titleBand = new JRDesignBand();
			titleBand.setHeight(titleHeight);

			for (RdlTextbox textbox : titleElements)
			{
				convertTextboxToBand(textbox, titleBand, 0);
			}

			for (RdlImage image : images)
			{
				convertImageToBand(image, titleBand, 0);
			}

			jasperDesign.setTitle(titleBand);
		}

		// Create column header band if there are header elements
		if (!columnHeaderElements.isEmpty())
		{
			int headerHeight = calculateBandHeight(columnHeaderElements);
			JRDesignBand columnHeaderBand = new JRDesignBand();
			columnHeaderBand.setHeight(headerHeight);

			// Sort elements by X position and adjust them to be contiguous (no gaps)
			columnHeaderElements.sort((a, b) -> {
				int aX = convertDimensionToPixels(a.getLeft());
				int bX = convertDimensionToPixels(b.getLeft());
				return Integer.compare(aX, bX);
			});

			// Adjust Y coordinates relative to the band
			int minY = findMinY(columnHeaderElements);
			int currentX = 0;
			for (RdlTextbox textbox : columnHeaderElements)
			{
				convertTextboxToBandWithAdjustedX(textbox, columnHeaderBand, minY, currentX, true);
				currentX += convertDimensionToPixels(textbox.getWidth());
			}

			jasperDesign.setColumnHeader(columnHeaderBand);
		}

		// Create detail band if there are detail elements
		JRDesignBand detailBandForText = null;
		if (!detailElements.isEmpty())
		{
			int detailHeight = calculateBandHeight(detailElements);
			detailBandForText = new JRDesignBand();
			detailBandForText.setHeight(detailHeight);

			// Sort elements by X position and adjust them to be contiguous (no gaps)
			detailElements.sort((a, b) -> {
				int aX = convertDimensionToPixels(a.getLeft());
				int bX = convertDimensionToPixels(b.getLeft());
				return Integer.compare(aX, bX);
			});

			// Adjust Y coordinates relative to the band
			int minY = findMinY(detailElements);
			int currentX = 0;
			for (RdlTextbox textbox : detailElements)
			{
				convertTextboxToBandWithAdjustedX(textbox, detailBandForText, minY, currentX, true);
				currentX += convertDimensionToPixels(textbox.getWidth());
			}

			JRDesignSection detailSection = (JRDesignSection) jasperDesign.getDetailSection();
			detailSection.addBand(detailBandForText);
		}

		// Minimal tablix skeleton: add placeholders into detail section
		if (!tablixes.isEmpty())
		{
			JRDesignBand tablixBand = new JRDesignBand();
			// Rough default height; if multiple, compute max bottom
			int maxBottom = 0;
			for (RdlTablix t : tablixes)
			{
				int bottom = convertDimensionToPixels(t.getTop()) + convertDimensionToPixels(t.getHeight());
				maxBottom = Math.max(maxBottom, bottom);
			}
			tablixBand.setHeight(Math.max(80, maxBottom));

			for (RdlTablix tablix : tablixes)
			{
				JRDesignStaticText placeholder = new JRDesignStaticText();
				placeholder.setText("Tablix(" + (tablix.getName() != null ? tablix.getName() : "") + ")");
				placeholder.setX(convertDimensionToPixels(tablix.getLeft()));
				placeholder.setY(convertDimensionToPixels(tablix.getTop()));
				placeholder.setWidth(convertDimensionToPixels(tablix.getWidth()));
				placeholder.setHeight(convertDimensionToPixels(tablix.getHeight()));
				addBordersToElement(placeholder);
				tablixBand.addElement(placeholder);
			}

			JRDesignSection detailSection = (JRDesignSection) jasperDesign.getDetailSection();
			detailSection.addBand(tablixBand);
		}
	}

	/**
	 * Calculate band height from a list of textboxes.
	 */
	private int calculateBandHeight(List<RdlTextbox> textboxes)
	{
		int maxHeight = 0;
		int minY = findMinY(textboxes);

		for (RdlTextbox textbox : textboxes)
		{
			int y = convertDimensionToPixels(textbox.getTop());
			int h = convertDimensionToPixels(textbox.getHeight());
			maxHeight = Math.max(maxHeight, (y - minY) + h);
		}

		return maxHeight + 10; // Add margin for safety
	}

	/**
	 * Find minimum Y coordinate from a list of textboxes.
	 */
	private int findMinY(List<RdlTextbox> textboxes)
	{
		int minY = Integer.MAX_VALUE;
		for (RdlTextbox textbox : textboxes)
		{
			int y = convertDimensionToPixels(textbox.getTop());
			minY = Math.min(minY, y);
		}
		return minY == Integer.MAX_VALUE ? 0 : minY;
	}

	/**
	 * Convert textbox and add to band with Y offset adjustment.
	 */
	private void convertTextboxToBand(RdlTextbox rdlTextbox, JRDesignBand band, int yOffset) throws JRException
	{
		convertTextboxToBand(rdlTextbox, band, yOffset, false);
	}

	/**
	 * Convert textbox and add to band with adjusted X coordinate (for contiguous table cells).
	 */
	private void convertTextboxToBandWithAdjustedX(RdlTextbox rdlTextbox, JRDesignBand band, int yOffset, int adjustedX, boolean addBorders) throws JRException
	{
		// Extract value from paragraphs/textRuns
		String value = extractTextboxValue(rdlTextbox);
		if (value == null)
		{
			return;
		}

		boolean isExpression = value.trim().startsWith("=");

		// Convert position and size with Y offset and adjusted X
		int x = adjustedX;  // Use the adjusted X position instead of original
		int y = convertDimensionToPixels(rdlTextbox.getTop()) - yOffset;
		int width = convertDimensionToPixels(rdlTextbox.getWidth());
		int height = convertDimensionToPixels(rdlTextbox.getHeight());

		if (isExpression)
		{
			// Create text field for dynamic content
			JRDesignTextField textField = new JRDesignTextField();
			textField.setX(x);
			textField.setY(y);
			textField.setWidth(width);
			textField.setHeight(height);

			JRDesignExpression expression = exprTranslator.translate(value);
			textField.setExpression(expression);

			// Set default alignment
			textField.setHorizontalTextAlign(HorizontalTextAlignEnum.LEFT);
			textField.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);

			// Add borders if requested
			if (addBorders)
			{
				addBordersToElement(textField);
			}

			band.addElement(textField);
		}
		else
		{
			// Create static text for fixed content
			JRDesignStaticText staticText = new JRDesignStaticText();
			staticText.setX(x);
			staticText.setY(y);
			staticText.setWidth(width);
			staticText.setHeight(height);
			staticText.setText(value);

			// Set default alignment
			staticText.setHorizontalTextAlign(HorizontalTextAlignEnum.LEFT);
			staticText.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);

			// Add borders if requested
			if (addBorders)
			{
				addBordersToElement(staticText);
			}

			band.addElement(staticText);
		}
	}

	/**
	 * Convert textbox and add to band with Y offset adjustment and optional borders.
	 */
	private void convertTextboxToBand(RdlTextbox rdlTextbox, JRDesignBand band, int yOffset, boolean addBorders) throws JRException
	{
		// Extract value from paragraphs/textRuns
		String value = extractTextboxValue(rdlTextbox);
		if (value == null)
		{
			return;
		}

		boolean isExpression = value.trim().startsWith("=");

		// Convert position and size with Y offset
		int x = convertDimensionToPixels(rdlTextbox.getLeft());
		int y = convertDimensionToPixels(rdlTextbox.getTop()) - yOffset;
		int width = convertDimensionToPixels(rdlTextbox.getWidth());
		int height = convertDimensionToPixels(rdlTextbox.getHeight());

		if (isExpression)
		{
			// Create text field for dynamic content
			JRDesignTextField textField = new JRDesignTextField();
			textField.setX(x);
			textField.setY(y);
			textField.setWidth(width);
			textField.setHeight(height);

			JRDesignExpression expression = exprTranslator.translate(value);
			textField.setExpression(expression);

			// Set default alignment
			textField.setHorizontalTextAlign(HorizontalTextAlignEnum.LEFT);
			textField.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);

			// Add borders if requested
			if (addBorders)
			{
				addBordersToElement(textField);
			}

			band.addElement(textField);
		}
		else
		{
			// Create static text for fixed content
			JRDesignStaticText staticText = new JRDesignStaticText();
			staticText.setX(x);
			staticText.setY(y);
			staticText.setWidth(width);
			staticText.setHeight(height);
			staticText.setText(value);

			// Set default alignment
			staticText.setHorizontalTextAlign(HorizontalTextAlignEnum.LEFT);
			staticText.setVerticalTextAlign(VerticalTextAlignEnum.MIDDLE);

			// Add borders if requested
			if (addBorders)
			{
				addBordersToElement(staticText);
			}

			band.addElement(staticText);
		}
	}

	/**
	 * Add borders to a text element (static text or text field).
	 * For table-style borders, we only set top and left borders on each cell.
	 * The bottom border is set on detail elements, and right border on the last element.
	 */
	private void addBordersToElement(JRDesignTextField textField)
	{
		JRLineBox box = textField.getLineBox();
		// All cells get top and left borders
		box.getTopPen().setLineWidth(0.5f);
		box.getLeftPen().setLineWidth(0.5f);
		// Detail cells also get bottom border (since they repeat)
		box.getBottomPen().setLineWidth(0.5f);
		// Right border will be added only to the rightmost element
		box.getRightPen().setLineWidth(0.5f);
	}

	/**
	 * Add borders to a static text element (for column headers).
	 * For table-style borders, we only set top and left borders on each cell.
	 */
	private void addBordersToElement(JRDesignStaticText staticText)
	{
		JRLineBox box = staticText.getLineBox();
		// All cells get top and left borders
		box.getTopPen().setLineWidth(0.5f);
		box.getLeftPen().setLineWidth(0.5f);
		// Column header also gets bottom border to separate from detail
		box.getBottomPen().setLineWidth(0.5f);
		// Right border on all elements to close the table
		box.getRightPen().setLineWidth(0.5f);
	}


	/**
	 * Convert image element to band.
	 */
	private void convertImageToBand(RdlImage image, JRDesignBand band, int yOffset) throws JRException
	{
		JRDesignImage jrImage = new JRDesignImage(null);
		jrImage.setX(convertDimensionToPixels(image.getLeft()));
		jrImage.setY(convertDimensionToPixels(image.getTop()) - yOffset);
		jrImage.setWidth(convertDimensionToPixels(image.getWidth()));
		jrImage.setHeight(convertDimensionToPixels(image.getHeight()));

		// Sizing mapping
		String sizing = image.getSizing() != null ? image.getSizing().toLowerCase() : "autosize";
		switch (sizing) {
			case "fit":
				jrImage.setScaleImage(ScaleImageEnum.FILL_FRAME);
				break;
			case "fitproportional":
				jrImage.setScaleImage(ScaleImageEnum.RETAIN_SHAPE);
				break;
			case "clip":
				jrImage.setScaleImage(ScaleImageEnum.CLIP);
				break;
			default:
				jrImage.setScaleImage(ScaleImageEnum.RETAIN_SHAPE);
		}

		String value = image.getValue();
		if (value != null && value.trim().startsWith("="))
		{
			JRDesignExpression expr = exprTranslator.translate(value);
			jrImage.setExpression(expr);
		}
		else if (value != null)
		{
			// Treat as external resource path literal
			JRDesignExpression expr = new JRDesignExpression();
			expr.setText("\"" + value + "\"");
			jrImage.setExpression(expr);
		}

		band.addElement(jrImage);
	}

	private int calculateImageBandHeight(List<RdlImage> images)
	{
		int maxBottom = 0;
		for (RdlImage img : images)
		{
			int bottom = convertDimensionToPixels(img.getTop()) + convertDimensionToPixels(img.getHeight());
			maxBottom = Math.max(maxBottom, bottom);
		}
		return maxBottom;
	}


	/**
	 * Extract text value from RDL textbox paragraphs.
	 */
	private String extractTextboxValue(RdlTextbox textbox)
	{
		if (textbox.getParagraphs() == null || textbox.getParagraphs().getParagraph() == null)
		{
			return null;
		}

		List<RdlParagraph> paragraphs = textbox.getParagraphs().getParagraph();
		if (paragraphs.isEmpty())
		{
			return null;
		}

		// Get first paragraph's first text run
		RdlParagraph paragraph = paragraphs.get(0);
		if (paragraph.getTextRuns() == null || paragraph.getTextRuns().getTextRun() == null)
		{
			return null;
		}

		List<RdlTextRun> textRuns = paragraph.getTextRuns().getTextRun();
		if (textRuns.isEmpty())
		{
			return null;
		}

		return textRuns.get(0).getValue();
	}

	/**
	 * Convert RDL dimension string (e.g., "1in", "2.5cm", "100pt") to pixels.
	 * RDL uses 96 DPI as standard.
	 */
	private int convertDimensionToPixels(String dimension)
	{
		if (dimension == null || dimension.trim().isEmpty())
		{
			return 0;
		}

		dimension = dimension.trim();

		try
		{
			// Extract numeric value and unit
			Pattern pattern = Pattern.compile("([\\d.]+)\\s*(in|cm|mm|pt|px)?");
			Matcher matcher = pattern.matcher(dimension);

			if (matcher.matches())
			{
				double value = Double.parseDouble(matcher.group(1));
				String unit = matcher.group(2);

				if (unit == null || unit.equals("px"))
				{
					return (int) Math.round(value);
				}
				else if (unit.equals("in"))
				{
					return (int) Math.round(value * 72); // 72 points per inch
				}
				else if (unit.equals("cm"))
				{
					return (int) Math.round(value * 28.35); // ~28.35 points per cm
				}
				else if (unit.equals("mm"))
				{
					return (int) Math.round(value * 2.835); // ~2.835 points per mm
				}
				else if (unit.equals("pt"))
				{
					return (int) Math.round(value);
				}
			}
		}
		catch (Exception e)
		{
			// Return default if parsing fails
		}

		return 100; // Default fallback
	}

	/**
	 * Map RDL type name to Java class.
	 */
	private Class<?> mapRdlTypeToJavaClass(String typeName)
	{
		if (typeName == null)
		{
			return String.class;
		}

		// Remove namespace prefix if present
		if (typeName.contains("."))
		{
			typeName = typeName.substring(typeName.lastIndexOf('.') + 1);
		}

		switch (typeName.toLowerCase())
		{
			case "string":
				return String.class;
			case "int32":
			case "int":
			case "integer":
				return Integer.class;
			case "int64":
			case "long":
				return Long.class;
			case "decimal":
			case "double":
				return Double.class;
			case "float":
			case "single":
				return Float.class;
			case "boolean":
			case "bool":
				return Boolean.class;
			case "datetime":
			case "date":
				return java.util.Date.class;
			default:
				return String.class;
		}
	}
}
