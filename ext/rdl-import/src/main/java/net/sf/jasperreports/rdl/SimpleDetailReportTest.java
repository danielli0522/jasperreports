package net.sf.jasperreports.rdl;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.design.JasperDesign;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * Demo entry: Parse RDL, convert to JasperDesign, compile and export PDF.
 */
public class SimpleDetailReportTest {
    public static void main(String[] args) throws Exception {
        // Force JDT in-memory compiler to avoid temp .class file I/O
        System.setProperty("net.sf.jasperreports.compiler.java", "net.sf.jasperreports.jdt.JRJdtCompiler");
        System.setProperty("net.sf.jasperreports.compiler.keep.java.file", "false");

        java.io.File logFile = new java.io.File("target/demo-run.log");
        if (logFile.getParentFile() != null) {
            logFile.getParentFile().mkdirs();
        }
        try {
        java.io.InputStream rdlStream;
        if (args != null && args.length > 0) {
            rdlStream = Files.newInputStream(Paths.get(args[0]));
        } else {
            rdlStream = SimpleDetailReportTest.class.getResourceAsStream("/sample-orders-report.rdl");
            if (rdlStream == null) {
                // Fallback to common filesystem locations when running from repo root
                java.nio.file.Path p1 = java.nio.file.Paths.get("src/test/resources/sample-orders-report.rdl");
                java.nio.file.Path p2 = java.nio.file.Paths.get("ext/rdl-import/src/test/resources/sample-orders-report.rdl");
                if (java.nio.file.Files.exists(p1)) {
                    rdlStream = java.nio.file.Files.newInputStream(p1);
                } else if (java.nio.file.Files.exists(p2)) {
                    rdlStream = java.nio.file.Files.newInputStream(p2);
                } else {
                    throw new IllegalStateException("sample-orders-report.rdl not found on classpath or filesystem");
                }
            }
        }

        System.out.println("[Demo] Start parse RDL...");
        appendLog(logFile, "[Demo] Start parse RDL...\n");
        // Parse RDL
        net.sf.jasperreports.rdl.model.RdlReport rdlReport = RdlXmlParser.getInstance()
                .parse(rdlStream);
        System.out.println("[Demo] Parsed RDL.");
        appendLog(logFile, "[Demo] Parsed RDL.\n");

        // Convert to JasperDesign
        RdlToJasperConverter converter = new RdlToJasperConverter();
        System.out.println("[Demo] Converting to JasperDesign...");
        appendLog(logFile, "[Demo] Converting to JasperDesign...\n");
        JasperDesign design = converter.convert(rdlReport);
        System.out.println("[Demo] Converted JasperDesign: page "+design.getPageWidth()+"x"+design.getPageHeight());
        appendLog(logFile, "[Demo] Converted JasperDesign: page "+design.getPageWidth()+"x"+design.getPageHeight()+"\n");

        // Configure images to avoid network dependency during fill
        dumpElements("Before config", design);
        configureImagesOffline(design);
        dumpElements("After config", design);

        // Compile
        System.out.println("[Demo] Compiling report...");
        appendLog(logFile, "[Demo] Compiling report...\n");
        JasperReport jasperReport = JasperCompileManager.compileReport(design);
        System.out.println("[Demo] Compiled.");
        appendLog(logFile, "[Demo] Compiled.\n");

        // Sample data aligned to report fields
        List<Order> data = Arrays.asList(
                new Order(1001, "Alice", "Johnson", "Engineering", 120000.0),
                new Order(1002, "Bob", "Williams", "Sales", 95000.0),
                new Order(1003, "Charlie", "Brown", "HR", 88000.0)
        );
        JRBeanCollectionDataSource ds = new JRBeanCollectionDataSource(data);

        // Fill and export
        System.out.println("[Demo] Filling report...");
        appendLog(logFile, "[Demo] Filling report...\n");
        JasperPrint print = JasperFillManager.fillReport(jasperReport, new HashMap<>(), ds);
        System.out.println("[Demo] Filled. Pages=" + print.getPages().size());
        appendLog(logFile, "[Demo] Filled.\n");
        java.io.File outFile = new java.io.File("target/simple-detail-report.pdf");
        outFile.getParentFile().mkdirs();
        System.out.println("[Demo] Exporting to PDF...");
        appendLog(logFile, "[Demo] Exporting to PDF...\n");
        try {
            JasperExportManager.exportReportToPdfFile(print, outFile.getPath());
            System.out.println("[Demo] Exported PDF.");
            appendLog(logFile, "[Demo] Exported PDF.\n");

            System.out.println("PDF exported: " + outFile.getAbsolutePath());
            appendLog(logFile, "PDF exported: " + outFile.getAbsolutePath()+"\n");
        } catch (net.sf.jasperreports.engine.JRRuntimeException pdfMissing) {
            // Graceful fallback when jasperreports-pdf extension is not on classpath
            System.out.println("[Demo] PDF extension missing; saving JRPrint instead.");
            appendLog(logFile, "[Demo] PDF extension missing; saving JRPrint instead.\n");
            net.sf.jasperreports.engine.util.JRSaver.saveObject(print, "target/simple-detail-report.jrprint");
            System.out.println("[Demo] Saved JRPrint.");
            appendLog(logFile, "[Demo] Saved JRPrint.\n");
        }
        } catch (Throwable t) {
            t.printStackTrace(System.out);
            appendLog(logFile, "[Demo] ERROR: "+ String.valueOf(t)+"\n");
            java.io.StringWriter sw = new java.io.StringWriter();
            t.printStackTrace(new java.io.PrintWriter(sw));
            appendLog(logFile, sw.toString());
            throw t;
        }
    }

    private static void appendLog(java.io.File f, String msg) {
        try {
            java.nio.file.Files.write(f.toPath(), msg.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Exception ignore) {}
    }

    public static class Order {
        private Integer employeeID;
        private String firstName;
        private String lastName;
        private String department;
        private Double salary;

        public Order() {}
        public Order(Integer employeeID, String firstName, String lastName, String department, Double salary) {
            this.employeeID = employeeID;
            this.firstName = firstName;
            this.lastName = lastName;
            this.department = department;
            this.salary = salary;
        }
        public Integer getEmployeeID() { return employeeID; }
        public void setEmployeeID(Integer employeeID) { this.employeeID = employeeID; }
        public String getFirstName() { return firstName; }
        public void setFirstName(String firstName) { this.firstName = firstName; }
        public String getLastName() { return lastName; }
        public void setLastName(String lastName) { this.lastName = lastName; }
        public String getDepartment() { return department; }
        public void setDepartment(String department) { this.department = department; }
        public Double getSalary() { return salary; }
        public void setSalary(Double salary) { this.salary = salary; }
    }

    // Utility: configure image elements to not fail on network errors
    private static void configureImagesOffline(JasperDesign design) {
        // Title/Summary/Background are bands; Detail is a section
        configureBand(design.getTitle());
        configureBand(design.getPageHeader());
        configureBand(design.getColumnHeader());
        configureSection(design.getDetailSection());
        configureBand(design.getColumnFooter());
        configureBand(design.getPageFooter());
        configureBand(design.getLastPageFooter());
        configureBand(design.getSummary());
        configureBand(design.getBackground());
        // Optional: No Data band
        configureBand(design.getNoData());
    }

    private static void configureSection(net.sf.jasperreports.engine.JRSection section) {
        if (section == null) return;
        net.sf.jasperreports.engine.JRBand[] bands = section.getBands();
        if (bands == null) return;
        for (net.sf.jasperreports.engine.JRBand band : bands) {
            if (band == null) continue;
            configureBand(band);
        }
    }

    private static void configureBand(net.sf.jasperreports.engine.JRBand band) {
        if (band == null) return;
        for (net.sf.jasperreports.engine.JRElement e : band.getElements()) {
            if (e instanceof net.sf.jasperreports.engine.JRImage) {
                ((net.sf.jasperreports.engine.JRImage) e).setOnErrorType(net.sf.jasperreports.engine.type.OnErrorTypeEnum.BLANK);
            }
            if (e instanceof net.sf.jasperreports.engine.JRElementGroup) {
                configureGroup((net.sf.jasperreports.engine.JRElementGroup) e);
            }
        }
    }

    private static void dumpElements(String tag, JasperDesign design) {
        StringBuilder sb = new StringBuilder();
        sb.append("[Demo] ").append(tag).append(" elements:\n");
        logBand(sb, "Title", design.getTitle());
        logBand(sb, "PageHeader", design.getPageHeader());
        logBand(sb, "ColumnHeader", design.getColumnHeader());
        logSection(sb, "Detail", design.getDetailSection());
        logBand(sb, "ColumnFooter", design.getColumnFooter());
        logBand(sb, "PageFooter", design.getPageFooter());
        logBand(sb, "LastPageFooter", design.getLastPageFooter());
        logBand(sb, "Summary", design.getSummary());
        logBand(sb, "Background", design.getBackground());
        System.out.print(sb.toString());
        appendLog(new java.io.File("target/demo-run.log"), sb.toString());
    }

    private static void logSection(StringBuilder sb, String name, net.sf.jasperreports.engine.JRSection section) {
        if (section == null) return;
        net.sf.jasperreports.engine.JRBand[] bands = section.getBands();
        if (bands == null) return;
        for (int i = 0; i < bands.length; i++) {
            net.sf.jasperreports.engine.JRBand band = bands[i];
            if (band == null) continue;
            sb.append("  ").append(name).append("["+i+"]:");
            for (net.sf.jasperreports.engine.JRElement e : band.getElements()) {
                sb.append(" ").append(e.getClass().getSimpleName());
            }
            sb.append("\n");
        }
    }

    private static void logBand(StringBuilder sb, String name, net.sf.jasperreports.engine.JRBand band) {
        if (band == null) return;
        sb.append("  ").append(name).append(":");
        for (net.sf.jasperreports.engine.JRElement e : band.getElements()) {
            sb.append(" ").append(e.getClass().getSimpleName());
        }
        sb.append("\n");
    }

    private static void configureGroup(net.sf.jasperreports.engine.JRElementGroup group) {
        for (net.sf.jasperreports.engine.JRChild child : group.getChildren()) {
            if (child instanceof net.sf.jasperreports.engine.JRImage) {
                ((net.sf.jasperreports.engine.JRImage) child).setOnErrorType(net.sf.jasperreports.engine.type.OnErrorTypeEnum.BLANK);
            }
            if (child instanceof net.sf.jasperreports.engine.JRElementGroup) {
                configureGroup((net.sf.jasperreports.engine.JRElementGroup) child);
            }
        }
    }

    // no-op; removal methods replaced by onError handling configuration
}