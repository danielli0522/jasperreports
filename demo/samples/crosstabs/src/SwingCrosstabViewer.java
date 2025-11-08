import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.swing.JRViewer;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.sql.Timestamp;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import java.util.Collection;

/**
 * 纯 Swing JRViewer 版交叉报表查看器。
 */
public class SwingCrosstabViewer {

    public static void main(String[] args) throws Exception {
        // 切换为 crosstabs 样本中最复杂的示例：ShipmentsReport.jrxml（包含子数据集、年/月列分组、城市/区域行分组）
        File jrxml = new File("reports/ShipmentsReport.jrxml");
        if (!jrxml.exists()) {
            System.err.println("JRXML 未找到: " + jrxml.getAbsolutePath());
            return;
        }

        JasperDesign design = JRXmlLoader.load(jrxml);
        JasperReport report = JasperCompileManager.compileReport(design);

        // 使用内存数据源，避免对 HSQLDB 的 Java 版本依赖
        // 主数据源：仅提供 ShipCountry 字段（用于明细行和子数据集参数）
        // 增加到50个国家以达到10万+数据量
        List<Map<String,Object>> countries = sampleCountries(50);
        JRMapCollectionDataSource mainDs = new JRMapCollectionDataSource((Collection) countries);

        // 子数据源：按国家名映射到各自的 JRDataSource，提供 ShippedDate/ShipRegion/ShipCity/Freight 字段
        Map<String, JRMapCollectionDataSource> subDataSources = buildSubDataSources(countries);

        Map<String,Object> params = new HashMap<>();
        params.put("SubDataSources", subDataSources);

        JasperPrint print = JasperFillManager.fillReport(report, params, mainDs);

        // 计算并显示总数据量
        int totalRecords = 0;
        for (JRMapCollectionDataSource ds : subDataSources.values()) {
            totalRecords += ds.getRecordCount();
        }
        System.out.println("数据量统计:");
        System.out.println("- 国家数量: " + countries.size());
        System.out.println("- 每个国家记录数: ~" + (totalRecords / countries.size()));
        System.out.println("- 总记录数: " + totalRecords);

        openSwingViewer(print);
        System.out.println("已打开 Swing JRViewer 预览窗口（ShipmentsReport，内存数据源，" + totalRecords + " 条记录）。");
    }

    // 主数据：仅国家名（匹配 ShipmentsReport 的主报表 field ShipCountry）
    private static List<Map<String,Object>> sampleCountries(int count) {
        List<Map<String,Object>> list = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            Map<String,Object> row = new HashMap<>();
            row.put("ShipCountry", "Country " + i);
            list.add(row);
        }
        return list;
    }

    // 构造每个国家的子数据集：字段需与 Country_Orders 子数据集的 field 名匹配
    private static Map<String, JRMapCollectionDataSource> buildSubDataSources(List<Map<String,Object>> countries) {
        Map<String, JRMapCollectionDataSource> map = new HashMap<>();
        for (Map<String,Object> c : countries) {
            String country = (String) c.get("ShipCountry");
            List<Map<String,Object>> rows = new ArrayList<>();
            // 大幅提升数据量：跨 5 年 × 12 个月 × 20 区域 × 50 城市 (城市数乘以10以达到1万页)
            int regions = 20;
            int citiesPerRegion = 50;
            int months = 12; // 单年 12 个月，列分组包含年/月
            int startYear = 2018;
            int endYear = 2022;
            for (int year = startYear; year <= endYear; year++) {
                for (int m = 1; m <= months; m++) {
                    for (int r = 1; r <= regions; r++) {
                        for (int ci = 1; ci <= citiesPerRegion; ci++) {
                            Map<String,Object> row = new HashMap<>();
                            int day = 1 + ((year + m + r + ci) % 28);
                            Timestamp shipped = Timestamp.valueOf(String.format("%d-%02d-%02d 10:00:00", year, m, day));
                            row.put("ShippedDate", shipped);
                        row.put("ShipRegion", "Region " + r);
                        // 将多个 Region 聚合为 Area（每 4 个 Region 归为一个 Area）
                        int areaIndex = ((r - 1) / 4) + 1;
                        row.put("Area", "Area " + areaIndex);
                        row.put("ShipCity", String.format("City %d-%d", r, ci));
                            float freight = 40f + (year - startYear) * 10f + (r * 2.5f) + (ci * 4f) + (m * 1.5f);
                            row.put("Freight", freight);
                            rows.add(row);
                        }
                    }
                }
            }
            map.put(country, new JRMapCollectionDataSource((Collection) rows));
        }
        return map;
    }

    private static void openSwingViewer(final JasperPrint print) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Crosstab Report Viewer (Swing)");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());
            frame.add(new JRViewer(print), BorderLayout.CENTER);
            frame.setSize(1000, 700);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}