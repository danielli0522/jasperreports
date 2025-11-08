import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.swing.JRViewer;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.*;
import java.sql.Timestamp;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import java.util.Collection;

/**
 * 虚拟化加载的交叉报表查看器 - 先显示第一屏，然后逐步加载数据
 */
public class VirtualizedCrosstabViewer {

    private static final int INITIAL_COUNTRY_COUNT = 5; // 初始显示的国家数
    private static final int TOTAL_COUNTRY_COUNT = 50;  // 最终的国家数
    private static final int BATCH_SIZE = 5;           // 每批加载的国家数

    public static void main(String[] args) throws Exception {
        File jrxml = new File("reports/ShipmentsReport.jrxml");
        if (!jrxml.exists()) {
            System.err.println("JRXML 未找到: " + jrxml.getAbsolutePath());
            return;
        }

        JasperDesign design = JRXmlLoader.load(jrxml);
        JasperReport report = JasperCompileManager.compileReport(design);

        // 创建虚拟化查看器
        VirtualizedViewerFrame viewer = new VirtualizedViewerFrame(report);

        // 显示进度窗口
        showProgressWindow(viewer);

        // 立即显示界面
        SwingUtilities.invokeLater(() -> {
            viewer.setVisible(true);
            System.out.println("=== 虚拟化报表查看器已启动 ===");
            System.out.println("初始显示: " + INITIAL_COUNTRY_COUNT + " 个国家");
            System.out.println("目标数据: " + TOTAL_COUNTRY_COUNT + " 个国家");
            System.out.println("分批加载: 每批 " + BATCH_SIZE + " 个国家");
        });
    }

    private static void showProgressWindow(VirtualizedViewerFrame viewer) {
        SwingUtilities.invokeLater(() -> {
            // 创建进度监控窗口
            JProgressBar progressBar = new JProgressBar(0, TOTAL_COUNTRY_COUNT);
            progressBar.setValue(0);
            progressBar.setStringPainted(true);

            JLabel statusLabel = new JLabel("正在初始化报表数据...");

            JDialog progressDialog = new JDialog((Frame) null, "报表加载进度", false);
            progressDialog.setLayout(new BorderLayout());
            progressDialog.add(statusLabel, BorderLayout.NORTH);
            progressDialog.add(progressBar, BorderLayout.CENTER);
            progressDialog.setSize(400, 100);
            progressDialog.setLocationRelativeTo(null);
            progressDialog.setVisible(true);

            // 启动异步加载任务
            startAsyncLoading(viewer, progressBar, statusLabel, progressDialog);
        });
    }

    private static void startAsyncLoading(VirtualizedViewerFrame viewer,
                                         JProgressBar progressBar,
                                         JLabel statusLabel,
                                         JDialog progressDialog) {

        ExecutorService executor = Executors.newSingleThreadExecutor();

        executor.submit(() -> {
            try {
                for (int batchStart = INITIAL_COUNTRY_COUNT;
                     batchStart <= TOTAL_COUNTRY_COUNT;
                     batchStart += BATCH_SIZE) {

                    int batchEnd = Math.min(batchStart + BATCH_SIZE - 1, TOTAL_COUNTRY_COUNT);
                    int currentTotal = batchEnd;

                    // 更新状态
                    final int batchNum = (batchStart - INITIAL_COUNTRY_COUNT) / BATCH_SIZE + 1;
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("正在加载数据... (第 " + batchNum + " 批)");
                        progressBar.setValue(currentTotal);
                    });

                    // 生成这批数据
                    List<Map<String,Object>> newCountries = generateCountryBatch(
                        batchStart, batchEnd - batchStart + 1);

                    // 批量添加到查看器
                    viewer.addCountriesBatch(newCountries);

                    // 短暂延迟，让用户看到进度
                    Thread.sleep(100);

                    // 显示当前统计
                    if (batchEnd % 10 == 0 || batchEnd == TOTAL_COUNTRY_COUNT) {
                        int recordsSoFar = viewer.getTotalRecords();
                        SwingUtilities.invokeLater(() -> {
                            System.out.println("已加载: " + batchEnd + " 个国家, " +
                                            recordsSoFar + " 条记录");
                        });
                    }
                }

                // 完成加载
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("加载完成！");
                    progressBar.setValue(TOTAL_COUNTRY_COUNT);

                    Timer timer = new Timer(2000, e -> progressDialog.dispose());
                    timer.setRepeats(false);
                    timer.start();

                    viewer.finalizeLoading();

                    System.out.println("=== 所有数据加载完成 ===");
                    System.out.println("总记录数: " + viewer.getTotalRecords());
                });

            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("加载出错: " + e.getMessage());
                    e.printStackTrace();
                });
            }
        });
    }

    private static List<Map<String,Object>> generateCountryBatch(int startCountry, int count) {
        List<Map<String,Object>> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Map<String,Object> row = new HashMap<>();
            row.put("ShipCountry", "Country " + (startCountry + i));
            list.add(row);
        }
        return list;
    }

    /**
     * 虚拟化查看器窗口
     */
    static class VirtualizedViewerFrame extends JFrame {
        private final JasperReport report;
        private JRViewer viewer;
        private final Map<String, JRMapCollectionDataSource> subDataSources = new HashMap<>();
        private final List<Map<String,Object>> countries = new ArrayList<>();
        private int totalRecords = 0;

        public VirtualizedViewerFrame(JasperReport report) {
            super("虚拟化交叉报表查看器");
            this.report = report;
            initUI();
        }

        private void initUI() {
            setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            setLayout(new BorderLayout());
            setSize(1200, 800);
            setLocationRelativeTo(null);

            // 添加状态栏
            JPanel statusPanel = new JPanel(new BorderLayout());
            JLabel statusLabel = new JLabel("正在加载数据...", JLabel.CENTER);
            statusPanel.add(statusLabel, BorderLayout.CENTER);
            add(statusPanel, BorderLayout.SOUTH);

            // 添加进度信息
            JLabel infoLabel = new JLabel("虚拟化加载模式 - 分批显示大数据量报表", JLabel.CENTER);
            infoLabel.setFont(infoLabel.getFont().deriveFont(Font.BOLD, 14f));
            add(infoLabel, BorderLayout.NORTH);
        }

        public synchronized void addCountriesBatch(List<Map<String,Object>> newCountries) {
            try {
                // 为新国家生成数据
                Map<String, JRMapCollectionDataSource> newSubDataSources =
                    buildSubDataSourcesForCountries(newCountries);

                subDataSources.putAll(newSubDataSources);
                countries.addAll(newCountries);

                // 重新生成报表
                refreshReport();

            } catch (Exception e) {
                System.err.println("添加数据批处理出错: " + e.getMessage());
                e.printStackTrace();
            }
        }

        private void refreshReport() {
            try {
                Map<String,Object> params = new HashMap<>();
                params.put("SubDataSources", subDataSources);

                JRMapCollectionDataSource mainDs = new JRMapCollectionDataSource((Collection) countries);
                JasperPrint print = JasperFillManager.fillReport(report, params, mainDs);

                // 更新总记录数
                totalRecords = 0;
                for (JRMapCollectionDataSource ds : subDataSources.values()) {
                    totalRecords += ds.getRecordCount();
                }

                // 更新视图
                SwingUtilities.invokeLater(() -> {
                    if (viewer != null) {
                        remove(viewer);
                    }

                    viewer = new JRViewer(print);
                    add(viewer, BorderLayout.CENTER);
                    revalidate();
                    repaint();

                    // 更新状态栏 - 遍历所有组件查找状态栏
                    for (int i = 0; i < getContentPane().getComponentCount(); i++) {
                        Component comp = getContentPane().getComponent(i);
                        if (comp instanceof JPanel && ((JPanel) comp).getLayout() instanceof BorderLayout) {
                            JPanel statusPanel = (JPanel) comp;
                            for (Component subComp : statusPanel.getComponents()) {
                                if (subComp instanceof JLabel) {
                                    ((JLabel) subComp).setText(
                                        String.format("已显示: %d 个国家, %d 条记录 | 目标: %d 个国家",
                                        countries.size(), totalRecords, TOTAL_COUNTRY_COUNT));
                                    break;
                                }
                            }
                            break;
                        }
                    }
                });

            } catch (Exception e) {
                System.err.println("刷新报表出错: " + e.getMessage());
                e.printStackTrace();
            }
        }

        public synchronized void finalizeLoading() {
            SwingUtilities.invokeLater(() -> {
                setTitle("交叉报表查看器 - " + countries.size() + "个国家, " + totalRecords + "条记录");

                // 查找并更新状态栏 - 遍历所有组件查找状态栏
                for (int i = 0; i < getContentPane().getComponentCount(); i++) {
                    Component comp = getContentPane().getComponent(i);
                    if (comp instanceof JPanel && ((JPanel) comp).getLayout() instanceof BorderLayout) {
                        JPanel statusPanel = (JPanel) comp;
                        for (Component subComp : statusPanel.getComponents()) {
                            if (subComp instanceof JLabel) {
                                ((JLabel) subComp).setText(
                                    String.format("加载完成: %d 个国家, %d 条记录", countries.size(), totalRecords));
                                ((JLabel) subComp).setForeground(Color.BLUE);
                                break;
                            }
                        }
                        break;
                    }
                }
            });
        }

        public synchronized int getTotalRecords() {
            return totalRecords;
        }

        private Map<String, JRMapCollectionDataSource> buildSubDataSourcesForCountries(
                List<Map<String,Object>> countryList) {

            Map<String, JRMapCollectionDataSource> map = new HashMap<>();

            for (Map<String,Object> c : countryList) {
                String country = (String) c.get("ShipCountry");
                List<Map<String,Object>> rows = new ArrayList<>();

                // 数据生成参数（保持与原版本一致）
                int regions = 20;
                int citiesPerRegion = 50;
                int months = 12;
                int startYear = 2018;
                int endYear = 2022;

                for (int year = startYear; year <= endYear; year++) {
                    for (int m = 1; m <= months; m++) {
                        for (int r = 1; r <= regions; r++) {
                            for (int ci = 1; ci <= citiesPerRegion; ci++) {
                                Map<String,Object> row = new HashMap<>();
                                int day = 1 + ((year + m + r + ci) % 28);
                                Timestamp shipped = Timestamp.valueOf(
                                    String.format("%d-%02d-%02d 10:00:00", year, m, day));
                                row.put("ShippedDate", shipped);
                                row.put("ShipRegion", "Region " + r);

                                int areaIndex = ((r - 1) / 4) + 1;
                                row.put("Area", "Area " + areaIndex);
                                row.put("ShipCity", String.format("City %d-%d", r, ci));

                                float freight = 40f + (year - startYear) * 10f + (r * 2.5f) +
                                              (ci * 4f) + (m * 1.5f);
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
    }
}