import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import java.util.*;

public class TestSubjectReport {
    public static void main(String[] args) {
        try {
            System.out.println("开始测试从RDL转换的明细科目名称报表...");

            // 1. 编译JRXML文件
            System.out.println("1. 编译JRXML文件...");
            String jrxmlPath = "demo/samples/webapp/web/reports/明细科目名称.jrxml";
            JasperReport jasperReport = JasperCompileManager.compileReport(jrxmlPath);
            System.out.println("   - JRXML编译成功!");
            System.out.println("   - 报表名称: " + jasperReport.getName());
            System.out.println("   - 页面宽度: " + jasperReport.getPageWidth());
            System.out.println("   - 字段数量: " + jasperReport.getFields().length);

            // 2. 创建测试数据
            System.out.println("2. 创建测试数据...");
            List<Map<String, ?>> data = createTestData(5);
            JRMapCollectionDataSource dataSource = new JRMapCollectionDataSource(data);

            // 3. 填充报表
            System.out.println("3. 填充报表...");
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("REPORT_TITLE", "RDL转换测试报表");

            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);
            System.out.println("   - 报表填充成功!");
            System.out.println("   - 页面数量: " + jasperPrint.getPages().size());

            // 4. 导出为HTML验证
            System.out.println("4. 导出HTML验证...");
            JasperExportManager.exportReportToHtmlFile(jasperPrint, "明细科目名称测试.html");
            System.out.println("   - HTML导出成功: 明细科目名称测试.html");

            System.out.println("测试完成! 从RDL转换的报表工作正常。");

        } catch (Exception e) {
            System.out.println("测试失败: " + e.getClass().getName() + ": " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static List<Map<String, ?>> createTestData(int count) {
        List<Map<String, ?>> result = new ArrayList<>();

        String[] subjectNames = {"土地成本", "前期工程费", "建安工程费", "基础设施费", "配套设施费"};
        String[] categoryNames = {"成本类科目", "费用类科目", "资产类科目", "损益类科目"};

        for (int i = 0; i < count; i++) {
            Map<String, Object> record = new HashMap<>();

            // 基础字段
            record.put("科目名称", subjectNames[i % subjectNames.length]);
            record.put("科目类别名称", categoryNames[i % categoryNames.length]);
            record.put("科目说明", "科目编号" + String.format("%03d", i + 1) + "的详细说明");
            record.put("科目短编码", "SUB" + String.format("%03d", i + 1));
            record.put("科目编码", "SUBJECT." + String.format("%04d", i + 1001));

            // 层级信息
            record.put("层级编码", String.valueOf(i / 10 + 1) + "." + String.valueOf(i % 10 + 1));
            record.put("父级节点", i >= 10 ? "SUBJECT." + String.format("%04d", 1000 + i / 10) : null);
            record.put("科目级数", i >= 10 ? 2 : 1);
            record.put("是否为末级科目", i < 3 ? "是" : "否");

            // 管控分类
            record.put("集团管控科目", i < 2 ? "是" : "否");
            record.put("成本管控科目", i % 2 == 0 ? "是" : "否");
            record.put("按业态管理", i % 2 == 0 ? "是" : "否");
            record.put("是否启用", i < 4 ? "是" : "否");

            // 大类信息
            record.put("科目大类", "开发成本");
            record.put("科目类别枚举", String.valueOf(i % 4 + 1));

            // 分摊模式
            record.put("分摊模式", i % 2 == 0 ? "按面积分摊" : "按户数分摊");
            record.put("分摊模式枚举", String.valueOf(i % 2 + 1));

            // 基础值
            record.put("测算基础值", 1000.0 * (i + 1));
            record.put("测算基础", i % 2 == 0 ? "建筑面积" : "土地面积");
            record.put("测算单位", i % 2 == 0 ? "平方米" : "亩");

            // GUID字段
            record.put("项目分期GUID", "3a1c1f89-84" + String.format("%02x", i + 1) + "-6d1b-b728-" + String.format("%08x", (i + 1) * 10000000L + (i + 1)));
            record.put("所属标准科目GUID", "3a1c1f89-84" + String.format("%02x", i + 2) + "-6d1b-b728-" + String.format("%08x", (i + 2) * 10000000L + (i + 2)));
            record.put("所属科目模板库GUID", "3a1c1f89-84" + String.format("%02x", i + 3) + "-6d1b-b728-" + String.format("%08x", (i + 3) * 10000000L + (i + 3)));
            record.put("项目科目id", "PROJ_" + String.format("%06d", i + 1));
            record.put("主键", "PK_" + String.format("%08d", i + 1));

            // 时间戳
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, -i);
            record.put("ETL更新时间", new java.sql.Timestamp(cal.getTimeInMillis()));
            cal.add(Calendar.HOUR, -i);
            record.put("时间戳", new java.sql.Timestamp(cal.getTimeInMillis()));

            result.add(record);
        }

        return result;
    }
}