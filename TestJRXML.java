import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.JRException;

public class TestJRXML {
    public static void main(String[] args) {
        try {
            System.out.println("开始编译JRXML文件...");
            JasperReport report = JasperCompileManager.compileReport("demo/samples/webapp/web/reports/明细科目名称.jrxml");
            System.out.println("JRXML编译成功!");
            System.out.println("报表名称: " + report.getName());
            System.out.println("页面宽度: " + report.getPageWidth());
            System.out.println("字段数量: " + report.getFields().length);
        } catch (JRException e) {
            System.out.println("JRXML编译失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}