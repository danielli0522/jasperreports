/*
 * JasperReports - Free Java Reporting Library.
 */
package net.sf.jasperreports.rdl.model;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;

/**
 * Minimal RDL Tablix model for skeleton mapping.
 */
public class RdlTablix {
    @JacksonXmlProperty(localName = "Name")
    private String name;

    @JacksonXmlProperty(localName = "Top")
    private String top;

    @JacksonXmlProperty(localName = "Left")
    private String left;

    @JacksonXmlProperty(localName = "Height")
    private String height;

    @JacksonXmlProperty(localName = "Width")
    private String width;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTop() { return top; }
    public void setTop(String top) { this.top = top; }
    public String getLeft() { return left; }
    public void setLeft(String left) { this.left = left; }
    public String getHeight() { return height; }
    public void setHeight(String height) { this.height = height; }
    public String getWidth() { return width; }
    public void setWidth(String width) { this.width = width; }
}