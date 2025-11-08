import java.io.File;
import java.util.HashMap;
import java.util.Map;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.query.JRXPathQueryExecuterFactory;

public class CompanyApp {

    public static void main(String[] args) {
        try {
            System.out.println("===========================================");
            System.out.println("  公司组织架构树状报表生成示例");
            System.out.println("  公司 → 部门 → 员工 → 项目 (4层)");
            System.out.println("===========================================\n");

            // 1. 编译所有报表
            compileReports();

            // 2. 加载XML数据
            Document document = loadXmlData();

            // 3. 填充报表
            JasperPrint jasperPrint = fillReport(document);

            // 4. 导出PDF
            exportPdf(jasperPrint);

            System.out.println("\n✓ 报表生成完成!");
            System.out.println("输出文件: target/reports/CompanyReport.pdf");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void compileReports() throws JRException {
        System.out.println("步骤1: 编译报表模板...");
        String[] reports = {
            "ProjectReport",
            "EmployeeReport",
            "DepartmentReport",
            "CompanyReport"
        };

        for (String report : reports) {
            long start = System.currentTimeMillis();
            String jrxmlFile = "reports/" + report + ".jrxml";
            String jasperFile = "target/reports/" + report + ".jasper";

            JasperCompileManager.compileReportToFile(jrxmlFile, jasperFile);
            System.out.println("  ✓ " + report + " 编译完成 (" +
                (System.currentTimeMillis() - start) + "ms)");
        }
    }

    private static Document loadXmlData() throws Exception {
        System.out.println("\n步骤2: 加载XML数据...");
        long start = System.currentTimeMillis();

        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        DocumentBuilder builder = factory.newDocumentBuilder();
        Document document = builder.parse(new File("data/company.xml"));

        System.out.println("  ✓ XML数据加载完成 (" +
            (System.currentTimeMillis() - start) + "ms)");
        return document;
    }

    private static JasperPrint fillReport(Document document) throws JRException {
        System.out.println("\n步骤3: 填充报表数据...");
        long start = System.currentTimeMillis();

        Map<String, Object> parameters = new HashMap<>();
        parameters.put(JRXPathQueryExecuterFactory.PARAMETER_XML_DATA_DOCUMENT, document);
        parameters.put(JRXPathQueryExecuterFactory.XML_DATE_PATTERN, "yyyy-MM-dd");
        parameters.put(JRXPathQueryExecuterFactory.XML_NUMBER_PATTERN, "#,##0.00");
        parameters.put(JRXPathQueryExecuterFactory.XML_LOCALE, java.util.Locale.CHINA);

        JasperPrint jasperPrint = JasperFillManager.fillReport(
            "target/reports/CompanyReport.jasper",
            parameters
        );

        System.out.println("  ✓ 报表填充完成 (" +
            (System.currentTimeMillis() - start) + "ms)");
        System.out.println("  页数: " + jasperPrint.getPages().size());

        return jasperPrint;
    }

    private static void exportPdf(JasperPrint jasperPrint) throws JRException {
        System.out.println("\n步骤4: 导出PDF文件...");
        long start = System.currentTimeMillis();

        JasperExportManager.exportReportToPdfFile(
            jasperPrint,
            "target/reports/CompanyReport.pdf"
        );

        System.out.println("  ✓ PDF导出完成 (" +
            (System.currentTimeMillis() - start) + "ms)");
    }
}
