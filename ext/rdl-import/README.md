# JasperReports RDL Import Extension

This extension provides support for importing RDL (Report Definition Language) files into JasperReports and converting them to JRXML format.

## Overview

RDL (Report Definition Language) is Microsoft's XML-based report definition format used in SQL Server Reporting Services (SSRS). This extension allows you to:

- Load RDL files directly using JasperReports API
- Convert RDL reports to JRXML format
- Support for basic detail reports with text boxes and data binding

## Features

**Currently Supported:**
- ✅ Basic report structure (Page size, dimensions)
- ✅ DataSet and Field definitions
- ✅ SQL Query definitions
- ✅ Textbox elements (both static and data-bound)
- ✅ Field expressions (`=Fields!FieldName.Value`)
- ✅ Position and size conversion (inches, cm, mm, pt)
- ✅ Data type mapping (String, Integer, Decimal, DateTime, etc.)

**Not Yet Supported:**
- ❌ Complex report items (Tables, Matrix, Charts)
- ❌ Groups and sorting
- ❌ Parameters
- ❌ Subreports
- ❌ Advanced styling and formatting

## Usage

### Automatic Detection

The RDL loader is automatically registered with JasperReports. Simply use the standard `JRXmlLoader` API:

```java
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;

// Load RDL file - automatically detected and converted
JasperDesign design = JRXmlLoader.load("myreport.rdl");

// Or from InputStream
InputStream rdlStream = new FileInputStream("myreport.rdl");
JasperDesign design = JRXmlLoader.load(rdlStream);
```

### Converting RDL to JRXML

```java
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.engine.xml.JRXmlWriter;

// Load RDL file
JasperDesign design = JRXmlLoader.load("input.rdl");

// Save as JRXML
JRXmlWriter.writeReport(design, "output.jrxml", "UTF-8");
```

### Running the Test

A test class is provided to demonstrate the functionality:

```bash
cd ext/rdl-import
mvn clean compile
mvn exec:java -Dexec.mainClass="net.sf.jasperreports.rdl.RdlImportTest"
```

This will:
1. Load the sample RDL file (`sample-orders-report.rdl`)
2. Convert it to JasperDesign
3. Save the result as `sample-orders-converted.jrxml`

## RDL to JRXML Mapping

| RDL Element | JRXML Element | Notes |
|-------------|---------------|-------|
| `<Report>` | `<jasperReport>` | Root element |
| `<DataSet><Fields><Field>` | `<field>` | Field definitions |
| `<Query><CommandText>` | `<queryString>` | SQL query |
| `<Body><ReportItems>` | `<detail><band>` | Detail band |
| `<Textbox>` (with expression) | `<textField>` | Dynamic content |
| `<Textbox>` (static) | `<staticText>` | Static content |
| `=Fields!Name.Value` | `$F{Name}` | Field expression |
| Page dimensions | pageWidth, pageHeight | Converted to points |

## Dimension Conversion

RDL dimensions are automatically converted to JasperReports points (72 DPI):

- `1in` → 72 points
- `1cm` → ~28.35 points
- `1mm` → ~2.835 points
- `1pt` → 1 point

## Type Mapping

| RDL Type | Java Class |
|----------|------------|
| System.String | java.lang.String |
| System.Int32 | java.lang.Integer |
| System.Int64 | java.lang.Long |
| System.Decimal | java.lang.Double |
| System.Float | java.lang.Float |
| System.Boolean | java.lang.Boolean |
| System.DateTime | java.util.Date |

## Sample RDL File

A sample RDL file is included at `src/test/resources/sample-orders-report.rdl`. This demonstrates:

- Field definitions (OrderID, CustomerName, OrderDate, TotalAmount)
- SQL query definition
- Static text headers
- Data-bound textboxes with field expressions

## Building

The extension is built as part of the JasperReports build process:

```bash
# From the JasperReports root directory
mvn clean install -pl ext/rdl-import
```

Or build the entire project:

```bash
mvn clean install
```

## Dependencies

- JasperReports Core
- Jackson XML (for RDL parsing)
- Jackson Databind

## Architecture

The extension consists of:

1. **Model Classes** (`net.sf.jasperreports.rdl.model.*`)
   - Java objects representing RDL structure
   - Annotated with Jackson XML annotations

2. **RdlXmlParser**
   - Parses RDL XML into Java objects using Jackson

3. **RdlToJasperConverter**
   - Converts RDL object model to JasperDesign
   - Handles dimension conversion, type mapping, expression transformation

4. **RdlReportLoader** (implements `ReportLoader`)
   - Detects RDL format by checking root element and namespace
   - Integrates with JasperReports extension system

5. **RdlExtensionsRegistryFactory**
   - Registers the RdlReportLoader with JasperReports

## Limitations

This is a **basic implementation** focused on simple detail reports. Complex RDL features are not yet supported. For full SSRS compatibility, significant additional development would be required.

## Future Enhancements

Potential improvements:
- Table/Tablix support
- Group and sorting
- Parameters and filters
- Subreports
- Charts and images
- Advanced styling (fonts, colors, borders)
- Conditional formatting
- Page headers and footers

## License

This extension is part of JasperReports and follows the same license (LGPL v3).

## Contributing

Contributions are welcome! To extend the functionality:

1. Add new model classes in `model/` package for additional RDL elements
2. Update `RdlToJasperConverter` with conversion logic
3. Add tests and sample RDL files
4. Update this README with new features

---

**Author:** JasperReports RDL Import Extension
**Version:** 1.0
**Date:** 2025
