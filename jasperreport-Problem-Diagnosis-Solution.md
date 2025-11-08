# JasperReports Problem Diagnosis & Solution Guide

## Document Information
- **Project**: JasperReports
- **Document Type**: Problem Diagnosis & Solution Guide
- **Focus Areas**: Report Filling Process, HTML Export Process, Common Issues
- **Last Updated**: 2025-11-08

---

## Table of Contents
1. [Report Filling Problems](#1-report-filling-problems)
2. [HTML Export Problems](#2-html-export-problems)
3. [Performance Problems](#3-performance-problems)
4. [Common Configuration Issues](#4-common-configuration-issues)
5. [Debugging Techniques](#5-debugging-techniques)

---

## 1. Report Filling Problems

### Problem 1.1: OutOfMemoryError During Large Report Filling

**Symptom:**
```
java.lang.OutOfMemoryError: Java heap space
    at net.sf.jasperreports.engine.fill.JRVerticalFiller.fillReportContent()
```

**Root Cause:**
- Report generates too many pages without virtualization
- All JasperPrint pages kept in memory simultaneously
- Large detail sections with high record count

**Diagnosis Steps:**
```java
// Check current memory usage during fill
Runtime runtime = Runtime.getRuntime();
long usedMemory = runtime.totalMemory() - runtime.freeMemory();
System.out.println("Memory used: " + (usedMemory / 1024 / 1024) + " MB");

// Check if virtualizer is configured
if (jasperPrint.getVirtualizer() == null) {
    System.out.println("WARNING: No virtualizer configured!");
}
```

**Solution A: Enable File Virtualizer**
```java
import net.sf.jasperreports.engine.fill.JRFileVirtualizer;

// Create file virtualizer with 100 page cache
JRFileVirtualizer virtualizer = new JRFileVirtualizer(100, "temp");

// Configure fill parameters
Map<String, Object> parameters = new HashMap<>();
parameters.put(JRParameter.REPORT_VIRTUALIZER, virtualizer);

// Fill report with virtualization
JasperPrint jasperPrint = JasperFillManager.fillReport(
    jasperReport, parameters, dataSource
);

// Clean up
virtualizer.cleanup();
```

**Solution B: Use Gzip Virtualizer for Memory Efficiency**
```java
import net.sf.jasperreports.engine.fill.JRGzipVirtualizer;

// Create Gzip virtualizer with 50 page cache
JRGzipVirtualizer virtualizer = new JRGzipVirtualizer(50);

parameters.put(JRParameter.REPORT_VIRTUALIZER, virtualizer);

// After export, cleanup
virtualizer.cleanup();
```

**Configuration in JRXML:**
```xml
<property name="net.sf.jasperreports.export.pdf.size.page.to.device" value="true"/>
<property name="net.sf.jasperreports.awt.ignore.missing.font" value="true"/>
```

**Prevention:**
- Always use virtualizer for reports > 100 pages
- Set appropriate JVM heap size: `-Xmx2g -Xms512m`
- Monitor memory usage in production

---

### Problem 1.2: Infinite Loop in Detail Band

**Symptom:**
```
Report generation hangs indefinitely
CPU usage at 100%
No error message thrown
```

**Root Cause:**
- Detail band with `whenNoDataType="AllSectionsNoDetail"` causing endless loop
- Bug in JRBaseFiller.java line 1127: `isInfiniteLoopThrown` flag not properly set
- Print when detail overflow logic error

**Diagnosis Steps:**
```bash
# Check if process is in infinite loop
jstack <PID> | grep "JRVerticalFiller.fillDetail"

# Look for repetitive stack traces
# Expected output if stuck:
#   at net.sf.jasperreports.engine.fill.JRVerticalFiller.fillDetail(JRVerticalFiller.java:xxx)
#   at net.sf.jasperreports.engine.fill.JRBaseFiller.fillReportContent(JRBaseFiller.java:xxx)
```

**Code Location:**
`/core/src/main/java/net/sf/jasperreports/engine/fill/JRBaseFiller.java:1127`

**Solution A: Fix Band Height Configuration**
```xml
<!-- Ensure detail band has proper height -->
<detail>
    <band height="20" splitType="Stretch">
        <!-- Must have actual content that takes space -->
        <textField>
            <reportElement x="0" y="0" width="200" height="20"/>
            <textFieldExpression><![CDATA[$F{fieldName}]]></textFieldExpression>
        </textField>
    </band>
</detail>
```

**Solution B: Set Timeout for Fill Operation**
```java
import java.util.concurrent.*;

public JasperPrint fillReportWithTimeout(JasperReport report,
                                          Map<String, Object> params,
                                          JRDataSource dataSource,
                                          long timeoutSeconds) throws Exception {
    ExecutorService executor = Executors.newSingleThreadExecutor();

    Future<JasperPrint> future = executor.submit(() -> {
        return JasperFillManager.fillReport(report, params, dataSource);
    });

    try {
        return future.get(timeoutSeconds, TimeUnit.SECONDS);
    } catch (TimeoutException e) {
        future.cancel(true);
        throw new RuntimeException("Report fill timeout after " + timeoutSeconds + "s");
    } finally {
        executor.shutdown();
    }
}
```

**Solution C: Enable Print When Detail Overflow Debugging**
```xml
<property name="net.sf.jasperreports.print.keep.full.text" value="true"/>
<property name="net.sf.jasperreports.export.pdf.force.linebreak.policy" value="false"/>
```

**Prevention:**
- Validate JRXML before deployment
- Test with various data sizes (0 records, 1 record, 1000+ records)
- Use unit tests to catch infinite loops

---

### Problem 1.3: Group Rupture Detection Failure

**Symptom:**
```
Group headers not appearing when group value changes
Group footers appear in wrong positions
Data from different groups mixed together
```

**Root Cause:**
- Incorrect group expression comparison
- Null handling in group expression
- Dual estimation logic failure in JRCalculator

**Diagnosis Steps:**
```java
// Add logging to track group changes
public class DebugCalculator extends JRCalculator {
    @Override
    protected void calculateVariables() throws JRException {
        super.calculateVariables();

        // Log group values
        for (JRGroup group : jasperReport.getGroups()) {
            Object oldValue = getOldValue(group.getName());
            Object newValue = getValue(group.getName());

            if (!Objects.equals(oldValue, newValue)) {
                System.out.println("Group change detected: " + group.getName());
                System.out.println("  Old: " + oldValue);
                System.out.println("  New: " + newValue);
            }
        }
    }
}
```

**Solution A: Fix Null Handling in Group Expression**
```xml
<!-- WRONG: Null not handled -->
<groupExpression><![CDATA[$F{category}]]></groupExpression>

<!-- CORRECT: Null safe comparison -->
<groupExpression><![CDATA[$F{category} != null ? $F{category} : "NULL"]]></groupExpression>
```

**Solution B: Use String Comparison for Numeric Groups**
```xml
<!-- For numeric fields that might have precision issues -->
<groupExpression><![CDATA[String.valueOf($F{amount})]]></groupExpression>
```

**Solution C: Force Group Rupture Check**
```java
// Set property to enable stricter group checking
parameters.put("net.sf.jasperreports.group.check.all.expressions", Boolean.TRUE);
```

**Code Reference:**
`/core/src/main/java/net/sf/jasperreports/engine/fill/JRCalculator.java` - `estimateGroupRuptures()` method

---

### Problem 1.4: Variables Not Calculating Correctly

**Symptom:**
```
SUM variables show 0 or wrong totals
COUNT variables incorrect
Variables in group footer don't match detail records
```

**Root Cause:**
- Wrong calculation type (e.g., using `Nothing` instead of `Sum`)
- Incorrect reset type (e.g., `Report` instead of `Group`)
- Variable evaluation time mismatch
- Circular variable dependencies

**Diagnosis:**
```xml
<!-- Check variable configuration -->
<variable name="totalAmount" class="java.math.BigDecimal" calculation="Sum">
    <variableExpression><![CDATA[$F{amount}]]></variableExpression>
    <initialValueExpression><![CDATA[new BigDecimal(0)]]></initialValueExpression>
</variable>

<!-- Common mistakes to check:
1. Missing calculation attribute
2. Missing initialValueExpression for Sum/Count
3. Wrong resetType
4. evaluationTime="Auto" when should be "Now"
-->
```

**Solution A: Fix Variable Configuration**
```xml
<!-- CORRECT configuration for sum by group -->
<variable name="groupTotal" class="java.math.BigDecimal"
          calculation="Sum" resetType="Group" resetGroup="CategoryGroup">
    <variableExpression><![CDATA[$F{amount}]]></variableExpression>
    <initialValueExpression><![CDATA[BigDecimal.ZERO]]></initialValueExpression>
</variable>

<!-- CORRECT configuration for count -->
<variable name="recordCount" class="java.lang.Integer"
          calculation="Count" resetType="Group" resetGroup="CategoryGroup">
    <variableExpression><![CDATA[1]]></variableExpression>
    <initialValueExpression><![CDATA[0]]></initialValueExpression>
</variable>
```

**Solution B: Add Debug Text Fields**
```xml
<textField>
    <reportElement x="0" y="0" width="200" height="20"/>
    <textFieldExpression><![CDATA[
        "DEBUG: " + $V{variableName} +
        " | Count: " + $V{REPORT_COUNT} +
        " | Page: " + $V{PAGE_NUMBER}
    ]]></textFieldExpression>
</textField>
```

**Solution C: Use NOW/OLD Values Correctly**
```java
// In custom scriptlet or expression
// Access variable history for debugging
Object nowValue = calculator.getValue("variableName");
Object oldValue = calculator.getOldValue("variableName");
Object estimatedValue = calculator.getEstimatedValue("variableName");

System.out.println("NOW: " + nowValue);
System.out.println("OLD: " + oldValue);
System.out.println("ESTIMATED: " + estimatedValue);
```

---

## 2. HTML Export Problems

### Problem 2.1: Images Not Displaying in HTML Output

**Symptom:**
```html
<img src="data:image/png;base64," alt=""/>  <!-- Empty base64 -->
<img src="broken.png" alt=""/>               <!-- 404 error -->
```

**Root Cause:**
- Image expression returns null
- Image path resolution failure
- Base64 encoding error
- MIME type mismatch

**Diagnosis:**
```java
// Enable HTML export debugging
HtmlExporter exporter = new HtmlExporter();

// Check image handler configuration
exporter.setParameter(JRHtmlExporterParameter.IS_USING_IMAGES_TO_ALIGN, Boolean.FALSE);
exporter.setParameter(JRHtmlExporterParameter.IMAGES_URI, "images/");

// Log image processing
exporter.setParameter(JRHtmlExporterParameter.IMAGE_HANDLER,
    new WebHtmlResourceHandler("images/{0}") {
        @Override
        public void handleResource(String id, byte[] data) {
            System.out.println("Processing image: " + id + ", size: " + data.length);
            super.handleResource(id, data);
        }
    });
```

**Solution A: Use Base64 Embedded Images**
```java
import net.sf.jasperreports.engine.export.HtmlExporter;
import net.sf.jasperreports.export.*;

HtmlExporter exporter = new HtmlExporter();

SimpleHtmlExporterOutput output = new SimpleHtmlExporterOutput("report.html");

// Enable base64 image embedding
SimpleHtmlReportConfiguration configuration = new SimpleHtmlReportConfiguration();
configuration.setEmbedImage(true);  // Images as data:image/png;base64,...

exporter.setConfiguration(configuration);
exporter.setExporterOutput(output);
exporter.exportReport();
```

**Solution B: External Image Files with Custom Handler**
```java
import net.sf.jasperreports.web.util.*;

// Custom image handler
HtmlResourceHandler imageHandler = new FileHtmlResourceHandler(
    new File("output/images/{0}"),
    "images/{0}"
);

SimpleHtmlExporterOutput output = new SimpleHtmlExporterOutput("report.html");
output.setImageHandler(imageHandler);

exporter.setExporterOutput(output);
```

**Solution C: Fix Image Expression in JRXML**
```xml
<!-- WRONG: Might return null -->
<imageExpression><![CDATA[$F{imagePath}]]></imageExpression>

<!-- CORRECT: Null-safe with fallback -->
<imageExpression><![CDATA[
    $F{imagePath} != null && new File($F{imagePath}).exists()
        ? $F{imagePath}
        : "images/placeholder.png"
]]></imageExpression>

<!-- For database BLOB images -->
<imageExpression class="java.io.InputStream"><![CDATA[
    $F{imageBlob} != null
        ? new ByteArrayInputStream($F{imageBlob})
        : null
]]></imageExpression>
```

**Code Reference:**
`/core/src/main/java/net/sf/jasperreports/engine/export/HtmlExporter.java:2847` - `writeImage()` method

---

### Problem 2.2: HTML Table Layout Broken

**Symptom:**
```
Elements overlapping in HTML
Column widths incorrect
Cell borders misaligned
Content overflowing cells
```

**Root Cause:**
- Tabulator grid calculation error
- Float/rounding errors in xCuts/yCuts
- Missing colspan/rowspan attributes
- CSS box model conflicts

**Diagnosis:**
```java
// Enable tabulator debugging
public class DebugTabulator extends Tabulator {
    @Override
    protected void tabulate() {
        super.tabulate();

        // Log grid structure
        System.out.println("X cuts: " + Arrays.toString(xCuts));
        System.out.println("Y cuts: " + Arrays.toString(yCuts));
        System.out.println("Table cells: " + table.getCells().size());

        // Check for overlapping cells
        for (Cell cell : table.getCells()) {
            System.out.println(String.format(
                "Cell[%d,%d] span[%d,%d] element=%s",
                cell.getX(), cell.getY(),
                cell.getColSpan(), cell.getRowSpan(),
                cell.getElement().getClass().getSimpleName()
            ));
        }
    }
}
```

**Solution A: Fix Element Positioning in JRXML**
```xml
<!-- Ensure elements are properly aligned on grid -->
<textField>
    <!-- X and Y should align with column boundaries -->
    <!-- Width should be exact sum of column widths -->
    <reportElement x="0" y="0" width="200" height="20"/>
    <textFieldExpression><![CDATA[$F{data}]]></textFieldExpression>
</textField>

<!-- Use band heights that are multiples of base unit -->
<band height="20">  <!-- Good: multiple of 10 -->
<band height="23">  <!-- Avoid: odd heights cause alignment issues -->
```

**Solution B: Configure HTML Export for Better Layout**
```java
SimpleHtmlReportConfiguration config = new SimpleHtmlReportConfiguration();

// Use proportional column widths
config.setProportionalColumnWidths(true);

// Disable pixel perfect mode for better browser compatibility
config.setIgnorePageMargins(false);

// Use CSS for layout instead of tables
config.setUseCssWhenAvailable(true);

// Wrap break elements properly
config.setWrapBreakWord(true);

exporter.setConfiguration(config);
```

**Solution C: Fix CSS Conflicts**
```html
<style type="text/css">
/* Reset box model */
* {
    box-sizing: border-box;
    margin: 0;
    padding: 0;
}

/* Fix table layout */
table {
    border-collapse: collapse;
    table-layout: fixed;  /* Enforce column widths */
    width: 100%;
}

td {
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;  /* Prevent content overflow */
}

/* Ensure images don't break layout */
img {
    max-width: 100%;
    height: auto;
}
</style>
```

**Code Reference:**
`/core/src/main/java/net/sf/jasperreports/engine/export/tabulator/Tabulator.java` - `layoutElements()` method

---

### Problem 2.3: Special Characters Not Rendering Correctly

**Symptom:**
```html
<!-- Chinese characters show as ??? -->
<td>???</td>

<!-- HTML entities not escaped -->
<td><script>alert('xss')</script></td>
```

**Root Cause:**
- Missing charset declaration
- HTML not properly escaped
- Font not supporting character set
- Encoding mismatch between Java and HTML

**Solution A: Set Proper Character Encoding**
```java
SimpleHtmlExporterOutput output = new SimpleHtmlExporterOutput("report.html");
output.setEncoding("UTF-8");

SimpleHtmlReportConfiguration config = new SimpleHtmlReportConfiguration();
config.setHtmlHeader(
    "<!DOCTYPE html>\n" +
    "<html>\n" +
    "<head>\n" +
    "  <meta charset=\"UTF-8\">\n" +
    "  <meta http-equiv=\"Content-Type\" content=\"text/html; charset=UTF-8\">\n" +
    "</head>\n" +
    "<body>\n"
);
config.setHtmlFooter("</body>\n</html>");

exporter.setConfiguration(config);
exporter.setExporterOutput(output);
```

**Solution B: Escape HTML in Expressions**
```xml
<!-- Use markup="none" to auto-escape HTML -->
<textField>
    <reportElement x="0" y="0" width="200" height="20"/>
    <textElement markup="none"/>  <!-- Auto-escape HTML entities -->
    <textFieldExpression><![CDATA[$F{userInput}]]></textFieldExpression>
</textField>

<!-- Or manually escape in expression -->
<textFieldExpression><![CDATA[
    org.apache.commons.text.StringEscapeUtils.escapeHtml4($F{userInput})
]]></textFieldExpression>
```

**Solution C: Configure Font for Character Support**
```xml
<style name="DefaultStyle" isDefault="true">
    <font fontName="SimSun" pdfFontName="STSong-Light"
          pdfEncoding="UniGB-UCS2-H" isPdfEmbedded="true"/>
</style>

<textField>
    <reportElement style="DefaultStyle" x="0" y="0" width="200" height="20"/>
    <textFieldExpression><![CDATA[$F{chineseText}]]></textFieldExpression>
</textField>
```

---

## 3. Performance Problems

### Problem 3.1: Slow Report Filling (>30 seconds)

**Symptom:**
```
Report with 1000 records takes 2+ minutes to fill
CPU usage at 100% during fill
Memory usage constantly growing
```

**Root Cause:**
- Complex expressions evaluated repeatedly
- Subreports in detail band
- Large images loaded for every record
- No database query optimization
- Unnecessary variable calculations

**Performance Profiling:**
```java
import net.sf.jasperreports.engine.fill.JRFillListener;

public class PerformanceListener implements JRFillListener {
    private long startTime;
    private int detailCount = 0;

    @Override
    public void beforePageCreated(JRFillContext fillContext) {
        startTime = System.currentTimeMillis();
    }

    @Override
    public void afterPageCreated(JRFillContext fillContext) {
        long elapsed = System.currentTimeMillis() - startTime;
        System.out.println("Page filled in: " + elapsed + "ms");
    }

    @Override
    public void beforeDetailEvaluated(JRFillContext fillContext) {
        detailCount++;
        if (detailCount % 100 == 0) {
            System.out.println("Processed " + detailCount + " detail records");
        }
    }
}

// Use the listener
JRFillManager fillManager = new JRFillManager();
fillManager.addFillListener(new PerformanceListener());
```

**Solution A: Optimize Database Query**
```java
// SLOW: Load all data at once
Connection conn = DriverManager.getConnection(url);
Statement stmt = conn.createStatement();
ResultSet rs = stmt.executeQuery("SELECT * FROM orders");  // Loads everything

// FAST: Use forward-only cursor
Statement stmt = conn.createStatement(
    ResultSet.TYPE_FORWARD_ONLY,
    ResultSet.CONCUR_READ_ONLY
);
stmt.setFetchSize(100);  // Fetch in batches
ResultSet rs = stmt.executeQuery("SELECT * FROM orders");

JRResultSetDataSource dataSource = new JRResultSetDataSource(rs);
```

**Solution B: Cache Complex Expressions**
```xml
<!-- SLOW: Complex expression in detail -->
<textField>
    <textFieldExpression><![CDATA[
        $F{firstName} + " " + $F{lastName} + " (" +
        new SimpleDateFormat("yyyy-MM-dd").format($F{birthDate}) + ")"
    ]]></textFieldExpression>
</textField>

<!-- FAST: Compute once in variable -->
<variable name="fullNameFormatted" class="java.lang.String">
    <variableExpression><![CDATA[
        $F{firstName} + " " + $F{lastName} + " (" +
        new SimpleDateFormat("yyyy-MM-dd").format($F{birthDate}) + ")"
    ]]></variableExpression>
</variable>

<textField>
    <textFieldExpression><![CDATA[$V{fullNameFormatted}]]></textFieldExpression>
</textField>
```

**Solution C: Avoid Subreports in Detail Band**
```xml
<!-- SLOW: Subreport for every detail record -->
<detail>
    <band height="50">
        <subreport>
            <reportElement x="0" y="0" width="500" height="50"/>
            <dataSourceExpression><![CDATA[getOrderItems($F{orderId})]]></dataSourceExpression>
            <subreportExpression><![CDATA["OrderItems.jasper"]]></subreportExpression>
        </subreport>
    </band>
</detail>

<!-- FAST: Flatten data with SQL JOIN -->
<queryString>
    <![CDATA[
        SELECT o.*, oi.item_name, oi.quantity, oi.price
        FROM orders o
        LEFT JOIN order_items oi ON o.id = oi.order_id
        ORDER BY o.id, oi.id
    ]]>
</queryString>

<group name="OrderGroup">
    <groupExpression><![CDATA[$F{orderId}]]></groupExpression>
    <groupHeader>
        <band height="30">
            <textField>
                <reportElement x="0" y="0" width="200" height="20"/>
                <textFieldExpression><![CDATA["Order: " + $F{orderId}]]></textFieldExpression>
            </textField>
        </band>
    </groupHeader>
</group>

<detail>
    <band height="20">
        <textField>
            <reportElement x="20" y="0" width="100" height="20"/>
            <textFieldExpression><![CDATA[$F{itemName}]]></textFieldExpression>
        </textField>
    </band>
</detail>
```

**Solution D: Use Async Export for Web Applications**
```java
import java.util.concurrent.*;

public class AsyncReportService {
    private ExecutorService executor = Executors.newFixedThreadPool(5);

    public Future<File> generateReportAsync(JasperReport report,
                                             Map<String, Object> params,
                                             JRDataSource dataSource) {
        return executor.submit(() -> {
            // Fill report in background thread
            JasperPrint print = JasperFillManager.fillReport(
                report, params, dataSource
            );

            // Export to file
            File outputFile = File.createTempFile("report_", ".pdf");
            JasperExportManager.exportReportToPdfFile(print, outputFile.getPath());

            return outputFile;
        });
    }

    public void shutdown() {
        executor.shutdown();
    }
}

// Usage in servlet/controller
Future<File> reportFuture = reportService.generateReportAsync(report, params, ds);

// Return immediately with job ID to user
String jobId = UUID.randomUUID().toString();
jobCache.put(jobId, reportFuture);

// User polls for completion or use WebSocket for notification
```

---

### Problem 3.2: High Memory Usage Leading to GC Thrashing

**Symptom:**
```
Frequent full GC pauses
Application unresponsive
OutOfMemoryError: GC overhead limit exceeded
```

**Memory Profiling:**
```bash
# Start JVM with GC logging
java -Xmx2g -Xms512m \
     -XX:+PrintGCDetails \
     -XX:+PrintGCTimeStamps \
     -XX:+PrintGCDateStamps \
     -Xloggc:gc.log \
     -XX:+UseG1GC \
     -jar jasper-app.jar

# Analyze GC log for patterns
grep "Full GC" gc.log | wc -l  # Count full GCs
```

**Solution A: Configure Virtualization Properly**
```java
import net.sf.jasperreports.engine.fill.*;

// For reports < 100 pages: Use Gzip virtualizer
JRGzipVirtualizer virtualizer = new JRGzipVirtualizer(50);

// For reports 100-1000 pages: Use File virtualizer
JRFileVirtualizer virtualizer = new JRFileVirtualizer(100, "temp");

// For reports > 1000 pages: Use Swap file virtualizer
JRSwapFileVirtualizer virtualizer = new JRSwapFileVirtualizer(
    100,                      // Max pages in memory
    new JRSwapFile(".", 1024, 1024)  // Swap file config
);

parameters.put(JRParameter.REPORT_VIRTUALIZER, virtualizer);

// IMPORTANT: Always cleanup after export
try {
    JasperPrint print = JasperFillManager.fillReport(report, parameters, ds);
    JasperExportManager.exportReportToPdfFile(print, "output.pdf");
} finally {
    virtualizer.cleanup();
}
```

**Solution B: Stream Export for Large Reports**
```java
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.export.*;

// Don't create JasperPrint object, stream directly
JRXlsxExporter exporter = new JRXlsxExporter();

// Use streaming output
OutputStream outputStream = new FileOutputStream("large_report.xlsx");
SimpleOutputStreamExporterOutput output = new SimpleOutputStreamExporterOutput(outputStream);

// Configure for streaming
SimpleXlsxReportConfiguration config = new SimpleXlsxReportConfiguration();
config.setOnePagePerSheet(false);
config.setDetectCellType(true);

exporter.setConfiguration(config);
exporter.setExporterOutput(output);

// Set input as report source, not JasperPrint
exporter.setExporterInput(SimpleExporterInput.getInstance(
    Collections.singletonList(new SimpleJasperReportSource(report, params, dataSource))
));

exporter.exportReport();
outputStream.close();
```

**Solution C: Use Pagination for Web Display**
```java
// Generate report with page range
parameters.put(JRParameter.PAGE_NUMBER, 1);
parameters.put(JRParameter.PAGE_END, 10);  // Only fill pages 1-10

JasperPrint print = JasperFillManager.fillReport(report, parameters, dataSource);

// Export only requested pages
JRPdfExporter exporter = new JRPdfExporter();
exporter.setExporterInput(new SimpleExporterInput(print));

SimplePdfExporterConfiguration config = new SimplePdfExporterConfiguration();
config.setPageIndex(0);  // Start page (0-based)
config.setPageEnd(9);    // End page (0-based)

exporter.setConfiguration(config);
exporter.exportReport();
```

---

## 4. Common Configuration Issues

### Problem 4.1: Fonts Not Found or Rendering Incorrectly

**Symptom:**
```
PDF shows wrong font (substitute font used)
Characters appear as boxes (□□□)
Warning: Font 'Arial' not found
```

**Solution A: Use Font Extensions**
```xml
<!-- Create jasperreports_extension.properties in src/main/resources -->
<!-- File: src/main/resources/jasperreports_extension.properties -->
net.sf.jasperreports.extensions.RegistryFactoryClass=net.sf.jasperreports.engine.fonts.SimpleFontExtensionsRegistryFactory
net.sf.jasperreports.extension.simple.font.families.file=fonts.xml

<!-- File: src/main/resources/fonts.xml -->
<?xml version="1.0" encoding="UTF-8"?>
<fontFamilies>
    <fontFamily name="SimSun">
        <normal>fonts/simsun.ttf</normal>
        <bold>fonts/simsunb.ttf</bold>
        <pdfEncoding>Identity-H</pdfEncoding>
        <pdfEmbedded>true</pdfEmbedded>
    </fontFamily>

    <fontFamily name="Arial">
        <normal>fonts/arial.ttf</normal>
        <bold>fonts/arialbd.ttf</bold>
        <italic>fonts/ariali.ttf</italic>
        <boldItalic>fonts/arialbi.ttf</boldItalic>
        <pdfEncoding>Cp1252</pdfEncoding>
        <pdfEmbedded>true</pdfEmbedded>
    </fontFamily>
</fontFamilies>
```

**Solution B: Programmatic Font Registration**
```java
import net.sf.jasperreports.engine.fonts.*;

// Register font at runtime
SimpleFontFace fontFace = new SimpleFontFace(null);
fontFace.setTtf("fonts/custom.ttf");
fontFace.setPdfEncoding("Identity-H");
fontFace.setPdfEmbedded(true);

SimpleFontFamily fontFamily = new SimpleFontFamily();
fontFamily.setName("CustomFont");
fontFamily.setNormal(fontFace);

FontUtil.registerFontFamily(fontFamily);
```

**Solution C: Fallback Font Configuration**
```xml
<style name="DefaultStyle" isDefault="true">
    <font fontName="DejaVu Sans" pdfFontName="DejaVuSans.ttf"
          pdfEncoding="Identity-H" isPdfEmbedded="true"/>
</style>

<!-- DejaVu fonts included in jasperreports-fonts JAR -->
<dependency>
    <groupId>net.sf.jasperreports</groupId>
    <artifactId>jasperreports-fonts</artifactId>
    <version>6.20.0</version>
</dependency>
```

---

### Problem 4.2: Database Connection Issues

**Symptom:**
```
java.sql.SQLException: Connection timeout
org.springframework.jdbc.CannotGetJdbcConnectionException
Too many connections error
```

**Solution A: Use Connection Pooling**
```java
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

// Configure HikariCP connection pool
HikariConfig config = new HikariConfig();
config.setJdbcUrl("jdbc:mysql://localhost:3306/db");
config.setUsername("user");
config.setPassword("password");
config.setMaximumPoolSize(10);
config.setMinimumIdle(2);
config.setConnectionTimeout(30000);
config.setIdleTimeout(600000);
config.setMaxLifetime(1800000);

HikariDataSource dataSource = new HikariDataSource(config);

// Use connection from pool
Connection conn = dataSource.getConnection();
try {
    JRResultSetDataSource jrDataSource = new JRResultSetDataSource(
        conn.createStatement().executeQuery("SELECT * FROM orders")
    );

    JasperPrint print = JasperFillManager.fillReport(report, params, jrDataSource);
} finally {
    conn.close();  // Returns to pool
}
```

**Solution B: Pass DataSource Instead of Connection**
```java
import javax.sql.DataSource;

// Pass DataSource as parameter (JasperReports manages connection)
parameters.put(JRParameter.REPORT_CONNECTION, null);  // Don't pass connection
parameters.put(JRParameter.REPORT_DATA_SOURCE, dataSource);  // Pass DataSource

// Or let JasperReports query database
parameters.put("userId", 123);

// JRXML uses parameterized query
<queryString>
    <![CDATA[SELECT * FROM orders WHERE user_id = $P{userId}]]>
</queryString>

JasperPrint print = JasperFillManager.fillReport(
    jasperReport,
    parameters
    // Note: No data source passed, JasperReports queries DB
);
```

**Solution C: Close Connections Properly in Custom Data Source**
```java
public class CustomJRDataSource implements JRDataSource {
    private ResultSet resultSet;
    private Connection connection;

    public CustomJRDataSource(Connection conn, String query) throws SQLException {
        this.connection = conn;
        Statement stmt = conn.createStatement(
            ResultSet.TYPE_FORWARD_ONLY,
            ResultSet.CONCUR_READ_ONLY
        );
        stmt.setFetchSize(100);
        this.resultSet = stmt.executeQuery(query);
    }

    @Override
    public boolean next() throws JRException {
        try {
            return resultSet.next();
        } catch (SQLException e) {
            throw new JRException("Error moving to next record", e);
        }
    }

    @Override
    public Object getFieldValue(JRField field) throws JRException {
        try {
            return resultSet.getObject(field.getName());
        } catch (SQLException e) {
            throw new JRException("Error getting field value: " + field.getName(), e);
        }
    }

    // IMPORTANT: Provide cleanup method
    public void close() {
        try {
            if (resultSet != null) resultSet.close();
            if (connection != null) connection.close();
        } catch (SQLException e) {
            // Log error
        }
    }
}

// Usage with proper cleanup
CustomJRDataSource dataSource = new CustomJRDataSource(conn, query);
try {
    JasperPrint print = JasperFillManager.fillReport(report, params, dataSource);
    JasperExportManager.exportReportToPdfFile(print, "output.pdf");
} finally {
    dataSource.close();  // Always close
}
```

---

## 5. Debugging Techniques

### 5.1 Enable JasperReports Debug Logging

**Configuration with Log4j 2:**
```xml
<!-- File: src/main/resources/log4j2.xml -->
<?xml version="1.0" encoding="UTF-8"?>
<Configuration status="WARN">
    <Appenders>
        <Console name="Console" target="SYSTEM_OUT">
            <PatternLayout pattern="%d{HH:mm:ss.SSS} [%t] %-5level %logger{36} - %msg%n"/>
        </Console>
        <File name="JasperDebug" fileName="logs/jasper-debug.log">
            <PatternLayout pattern="%d{yyyy-MM-dd HH:mm:ss.SSS} [%t] %-5level %logger{36} - %msg%n"/>
        </File>
    </Appenders>
    <Loggers>
        <!-- JasperReports core debugging -->
        <Logger name="net.sf.jasperreports.engine" level="debug" additivity="false">
            <AppenderRef ref="Console"/>
            <AppenderRef ref="JasperDebug"/>
        </Logger>

        <!-- Fill process debugging -->
        <Logger name="net.sf.jasperreports.engine.fill" level="trace" additivity="false">
            <AppenderRef ref="JasperDebug"/>
        </Logger>

        <!-- Export debugging -->
        <Logger name="net.sf.jasperreports.engine.export" level="debug" additivity="false">
            <AppenderRef ref="JasperDebug"/>
        </Logger>

        <!-- SQL query logging -->
        <Logger name="net.sf.jasperreports.engine.query" level="debug" additivity="false">
            <AppenderRef ref="JasperDebug"/>
        </Logger>

        <Root level="info">
            <AppenderRef ref="Console"/>
        </Root>
    </Loggers>
</Configuration>
```

---

### 5.2 Custom Fill Listener for Debugging

```java
import net.sf.jasperreports.engine.fill.*;
import net.sf.jasperreports.engine.*;

public class DetailedFillListener extends JRFillListenerAdapter {
    private int pageCount = 0;
    private int detailCount = 0;
    private long startTime;
    private Map<String, Long> bandTimes = new HashMap<>();

    @Override
    public void beforeReportFill(JRFillContext fillContext) {
        startTime = System.currentTimeMillis();
        System.out.println("=== Report Fill Started ===");
        System.out.println("Report: " + fillContext.getJasperReport().getName());
    }

    @Override
    public void afterReportFill(JRFillContext fillContext) {
        long elapsed = System.currentTimeMillis() - startTime;
        System.out.println("=== Report Fill Completed ===");
        System.out.println("Total time: " + elapsed + "ms");
        System.out.println("Pages generated: " + pageCount);
        System.out.println("Detail records: " + detailCount);
        System.out.println("\nBand timing breakdown:");
        bandTimes.forEach((band, time) -> {
            System.out.println("  " + band + ": " + time + "ms");
        });
    }

    @Override
    public void beforePageCreated(JRFillContext fillContext) {
        pageCount++;
        System.out.println("Creating page #" + pageCount);
    }

    @Override
    public void beforeDetailEvaluated(JRFillContext fillContext) {
        detailCount++;
    }

    @Override
    public void beforeBandFill(String bandName) {
        bandTimes.putIfAbsent(bandName, 0L);
        long start = System.currentTimeMillis();
        bandTimes.put(bandName + "_start", start);
    }

    @Override
    public void afterBandFill(String bandName) {
        long start = bandTimes.get(bandName + "_start");
        long elapsed = System.currentTimeMillis() - start;
        long total = bandTimes.get(bandName);
        bandTimes.put(bandName, total + elapsed);
    }
}

// Usage
JRFillManager fillManager = new JRFillManager();
fillManager.addFillListener(new DetailedFillListener());
```

---

### 5.3 Dump Report Structure for Analysis

```java
import net.sf.jasperreports.engine.*;
import java.io.*;

public class ReportStructureAnalyzer {

    public static void analyzeJasperReport(JasperReport report, PrintWriter out) {
        out.println("=== Report Structure Analysis ===");
        out.println("Report Name: " + report.getName());
        out.println("Page Size: " + report.getPageWidth() + " x " + report.getPageHeight());
        out.println("Orientation: " + report.getOrientation());
        out.println("Column Count: " + report.getColumnCount());
        out.println();

        // Fields
        out.println("--- Fields ---");
        for (JRField field : report.getFields()) {
            out.println("  " + field.getName() + " : " + field.getValueClassName());
        }
        out.println();

        // Variables
        out.println("--- Variables ---");
        for (JRVariable var : report.getVariables()) {
            out.println("  " + var.getName() + " : " + var.getValueClassName() +
                       " [calc=" + var.getCalculation() + ", reset=" + var.getResetType() + "]");
        }
        out.println();

        // Groups
        out.println("--- Groups ---");
        for (JRGroup group : report.getGroups()) {
            out.println("  " + group.getName());
            out.println("    Expression: " + group.getExpression().getText());
            out.println("    Header height: " +
                       (group.getGroupHeader() != null ? group.getGroupHeader().getHeight() : 0));
            out.println("    Footer height: " +
                       (group.getGroupFooter() != null ? group.getGroupFooter().getHeight() : 0));
        }
        out.println();

        // Bands
        out.println("--- Bands ---");
        analyzeBand("Title", report.getTitle(), out);
        analyzeBand("Page Header", report.getPageHeader(), out);
        analyzeBand("Column Header", report.getColumnHeader(), out);
        analyzeBand("Detail", report.getDetailSection(), out);
        analyzeBand("Column Footer", report.getColumnFooter(), out);
        analyzeBand("Page Footer", report.getPageFooter(), out);
        analyzeBand("Summary", report.getSummary(), out);
    }

    private static void analyzeBand(String name, JRBand band, PrintWriter out) {
        if (band == null) return;

        out.println("  " + name + " [height=" + band.getHeight() +
                   ", splitType=" + band.getSplitType() + "]");

        JRElement[] elements = band.getElements();
        out.println("    Elements: " + elements.length);
        for (JRElement element : elements) {
            out.println("      " + element.getClass().getSimpleName() +
                       " at (" + element.getX() + "," + element.getY() + ") " +
                       "size (" + element.getWidth() + "x" + element.getHeight() + ")");
        }
    }

    public static void analyzeJasperPrint(JasperPrint print, PrintWriter out) {
        out.println("=== JasperPrint Analysis ===");
        out.println("Pages: " + print.getPages().size());
        out.println("Page Size: " + print.getPageWidth() + " x " + print.getPageHeight());
        out.println("Orientation: " + print.getOrientation());
        out.println();

        // Analyze first page elements
        if (!print.getPages().isEmpty()) {
            JRPrintPage firstPage = print.getPages().get(0);
            out.println("First page elements: " + firstPage.getElements().size());

            Map<String, Integer> elementTypeCounts = new HashMap<>();
            for (JRPrintElement element : firstPage.getElements()) {
                String type = element.getClass().getSimpleName();
                elementTypeCounts.put(type, elementTypeCounts.getOrDefault(type, 0) + 1);
            }

            out.println("Element type breakdown:");
            elementTypeCounts.forEach((type, count) -> {
                out.println("  " + type + ": " + count);
            });
        }
    }

    public static void main(String[] args) throws Exception {
        // Load compiled report
        JasperReport report = (JasperReport) JRLoader.loadObject(
            new File("report.jasper")
        );

        // Analyze structure
        PrintWriter out = new PrintWriter(new FileWriter("report_analysis.txt"));
        analyzeJasperReport(report, out);

        // Fill and analyze result
        JasperPrint print = JasperFillManager.fillReport(
            report, new HashMap<>(), new JREmptyDataSource()
        );
        analyzeJasperPrint(print, out);

        out.close();
        System.out.println("Analysis written to report_analysis.txt");
    }
}
```

---

### 5.4 Validate JRXML Before Compilation

```java
import net.sf.jasperreports.engine.design.*;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import java.io.File;
import java.util.*;

public class JRXMLValidator {

    public static List<String> validateJRXML(File jrxmlFile) {
        List<String> errors = new ArrayList<>();

        try {
            // Load design
            JasperDesign design = JRXmlLoader.load(jrxmlFile);

            // Validate page size
            if (design.getPageWidth() <= 0 || design.getPageHeight() <= 0) {
                errors.add("ERROR: Invalid page dimensions");
            }

            // Validate fields
            for (JRField field : design.getFields()) {
                if (field.getName() == null || field.getName().isEmpty()) {
                    errors.add("ERROR: Field with no name");
                }
                if (field.getValueClassName() == null) {
                    errors.add("ERROR: Field " + field.getName() + " has no class");
                }
            }

            // Validate variables
            for (JRVariable var : design.getVariables()) {
                if (var.getCalculation() != CalculationEnum.NOTHING &&
                    var.getInitialValueExpression() == null) {
                    errors.add("WARNING: Variable " + var.getName() +
                              " has calculation but no initial value");
                }
            }

            // Validate groups
            for (JRGroup group : design.getGroups()) {
                if (group.getExpression() == null) {
                    errors.add("ERROR: Group " + group.getName() + " has no expression");
                }
            }

            // Validate elements in bands
            validateBandElements(design.getTitle(), "Title", errors);
            validateBandElements(design.getPageHeader(), "PageHeader", errors);
            validateBandElements(design.getColumnHeader(), "ColumnHeader", errors);
            validateBandElements(design.getDetailSection(), "Detail", errors);
            validateBandElements(design.getColumnFooter(), "ColumnFooter", errors);
            validateBandElements(design.getPageFooter(), "PageFooter", errors);
            validateBandElements(design.getSummary(), "Summary", errors);

            // Check for common mistakes
            checkCommonMistakes(design, errors);

        } catch (Exception e) {
            errors.add("FATAL: Failed to load JRXML: " + e.getMessage());
        }

        return errors;
    }

    private static void validateBandElements(JRBand band, String bandName,
                                             List<String> errors) {
        if (band == null) return;

        for (JRElement element : band.getElements()) {
            // Check element bounds
            if (element.getX() < 0 || element.getY() < 0) {
                errors.add("ERROR: " + bandName + " has element with negative position");
            }

            if (element.getWidth() <= 0 || element.getHeight() <= 0) {
                errors.add("ERROR: " + bandName + " has element with invalid size");
            }

            // Check text fields
            if (element instanceof JRDesignTextField) {
                JRDesignTextField textField = (JRDesignTextField) element;
                if (textField.getExpression() == null) {
                    errors.add("ERROR: " + bandName + " has text field with no expression");
                }
            }

            // Check images
            if (element instanceof JRDesignImage) {
                JRDesignImage image = (JRDesignImage) element;
                if (image.getExpression() == null) {
                    errors.add("ERROR: " + bandName + " has image with no expression");
                }
            }
        }
    }

    private static void checkCommonMistakes(JasperDesign design, List<String> errors) {
        // Check for subreport in detail with high record count
        JRBand detail = design.getDetailSection() != null ?
                       design.getDetailSection().getBands()[0] : null;
        if (detail != null) {
            for (JRElement element : detail.getElements()) {
                if (element instanceof JRDesignSubreport) {
                    errors.add("WARNING: Subreport in detail band may cause performance issues");
                }
            }
        }

        // Check for complex expressions that should be variables
        // (This would require more sophisticated analysis)

        // Check for missing fonts
        // (Would need to check system fonts vs. report fonts)
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java JRXMLValidator <jrxml-file>");
            return;
        }

        File jrxmlFile = new File(args[0]);
        List<String> errors = validateJRXML(jrxmlFile);

        if (errors.isEmpty()) {
            System.out.println("✓ JRXML validation passed");
        } else {
            System.out.println("✗ JRXML validation found issues:");
            for (String error : errors) {
                System.out.println("  " + error);
            }
        }
    }
}
```

---

## Summary

This guide covers the most common problems encountered when working with JasperReports, specifically focusing on:

1. **Report Filling Issues**: Memory management, infinite loops, group handling, variable calculation
2. **HTML Export Issues**: Image rendering, table layout, character encoding
3. **Performance Optimization**: Slow fills, memory usage, database queries
4. **Configuration Problems**: Fonts, database connections
5. **Debugging Techniques**: Logging, listeners, structure analysis, validation

### Key Recommendations

1. **Always use virtualization** for reports with > 100 pages
2. **Test reports with edge cases**: 0 records, 1 record, 10,000+ records
3. **Enable debug logging** during development
4. **Validate JRXML** before deployment
5. **Use connection pooling** for database reports
6. **Optimize SQL queries** instead of using complex expressions
7. **Avoid subreports in detail bands** when possible
8. **Configure proper character encoding** for international support
9. **Implement timeout mechanisms** to prevent infinite loops
10. **Monitor memory and performance** in production

### Additional Resources

- **JasperReports API Documentation**: https://jasperreports.sourceforge.net/api/
- **JasperReports Community Forum**: https://community.jaspersoft.com/
- **Source Code**: https://github.com/TIBCOSoftware/jasperreports

---

**End of Document**
