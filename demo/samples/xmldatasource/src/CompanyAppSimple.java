import java.io.File;
import java.util.HashMap;
import java.util.Map;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import net.sf.jasperreports.engine.*;

public class CompanyAppSimple {
    public static void main(String[] args) {
        try {
            System.out.println("===========================================");
            System.out.println("  公司组织架构树状报表生成示例");
            System.out.println("  公司 → 部门 → 员工 → 项目 (4层)");
            System.out.println("===========================================\n");

            // 加载XML数据
            System.out.println("步骤1: 加载XML数据...");
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document document = builder.parse(new File("data/company.xml"));
            System.out.println("  ✓ XML数据加载完成");

            // 填充报表 (使用已编译的.jasper文件)
            System.out.println("\n步骤2: 填充报表数据...");
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("XML_DATA_DOCUMENT", document);
            parameters.put("XML_DATE_PATTERN", "yyyy-MM-dd");
            parameters.put("XML_NUMBER_PATTERN", "#,##0.00");
            parameters.put("XML_LOCALE", java.util.Locale.CHINA);

            JasperPrint jasperPrint = JasperFillManager.fillReport(
                "target/reports/CompanyReport.jasper",
                parameters
            );
            System.out.println("  ✓ 报表填充完成");
            System.out.println("  页数: " + jasperPrint.getPages().size());

            // 导出PDF
            System.out.println("\n步骤3: 导出PDF文件...");
            JasperExportManager.exportReportToPdfFile(
                jasperPrint,
                "target/reports/CompanyReport.pdf"
            );
            System.out.println("  ✓ PDF导出完成");

            System.out.println("\n✓ 报表生成完成!");
            System.out.println("输出文件: target/reports/CompanyReport.pdf");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
