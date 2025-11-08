import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
// import net.sf.jasperreports.engine.fill.JRVirtualizer;
// import net.sf.jasperreports.engine.fill.JRSwapFile;
// import net.sf.jasperreports.engine.fill.JRSwapFileVirtualizer;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.swing.JRViewer;
import net.sf.jasperreports.view.JasperViewer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * 独立的明细报表查看器
 * 专门用于显示详细的订单记录，不与交叉报表混合
 */
public class DetailReportViewer {

    private static final int DEFAULT_COUNTRY_COUNT = 10000;
    private static final int INITIAL_COUNTRY_COUNT = 5;
    private static final int BATCH_SIZE = 20;
    private static final boolean ENABLE_DISK_VIRTUALIZATION = true;

    public static void main(String[] args) {
        System.out.println("=== 启动明细报表查看器 ===");
        System.out.println("功能: 真正的明细报表 + 磁盘虚拟化技术");
        System.out.println("初始显示: " + INITIAL_COUNTRY_COUNT + " 个国家");
        System.out.println("目标数据: " + DEFAULT_COUNTRY_COUNT + " 个国家");

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeel());
        } catch (Exception e) {
            System.err.println("设置外观失败: " + e.getMessage());
        }

        SwingUtilities.invokeLater(() -> {
            DetailViewerFrame viewer = new DetailViewerFrame(DEFAULT_COUNTRY_COUNT, BATCH_SIZE);
            viewer.setVisible(true);
            viewer.startLoading();
        });
    }

    private static class DetailViewerFrame extends JFrame {
        private final int totalCountries;
        private final int batchSize;

        private JRViewer viewerPanel;
        private JScrollPane scrollPane;
        private JLabel statusLabel;
        private JProgressBar progressBar;
        private JButton reloadButton;

        private List<Map<String, Object>> countries = new ArrayList<>();
        private Map<String, JRMapCollectionDataSource> subDataSources = new HashMap<>();
        private JasperPrint currentPrint;

        // 虚拟化相关
        private JRVirtualizer virtualizer;
        private Path virtualizationTempDir;

        // 性能监控
        private long startTime;
        private long firstScreenTime;
        private long completeLoadTime;

        private ScheduledThreadPoolExecutor progressMonitor;

        public DetailViewerFrame(int totalCountries, int batchSize) {
            super("明细报表查看器 - 真正的订单明细记录");
            this.totalCountries = totalCountries;
            this.batchSize = batchSize;

            initializeVirtualization();
            initializeUI();
            progressMonitor = new ScheduledThreadPoolExecutor(1);
        }

        private void initializeVirtualization() {
            if (ENABLE_DISK_VIRTUALIZATION) {
                try {
                    // 创建临时目录用于磁盘虚拟化
                    virtualizationTempDir = Files.createTempDirectory("jasper_detail_virtual_");

                    // 使用JasperReports的硬盘虚拟化技术
                    JRSwapFile swapFile = new JRSwapFile(
                        virtualizationTempDir.toString(),
                        1024 * 1024, // 1MB 块大小
                        1024        // 最多1024个块 (1GB)
                    );
                    virtualizer = new JRSwapFileVirtualizer(50, swapFile); // 50页内存限制
                    System.out.println("已启用JasperReports硬盘虚拟化技术: " + virtualizationTempDir);
                } catch (IOException e) {
                    System.err.println("创建虚拟化临时目录失败: " + e.getMessage());
                    virtualizer = null;
                }
            }
        }

        private void initializeUI() {
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(1200, 800);
            setLocationRelativeTo(null);

            // 顶部控制面板
            JPanel controlPanel = new JPanel(new BorderLayout());
            controlPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

            // 标题
            JLabel titleLabel = new JLabel("运输明细报表 - 订单详细记录", SwingConstants.CENTER);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
            controlPanel.add(titleLabel, BorderLayout.NORTH);

            // 按钮和状态面板
            JPanel buttonPanel = new JPanel(new FlowLayout());
            reloadButton = new JButton("重新加载");
            reloadButton.addActionListener(e -> performReload());
            buttonPanel.add(reloadButton);

            statusLabel = new JLabel("准备就绪");
            buttonPanel.add(statusLabel);

            controlPanel.add(buttonPanel, BorderLayout.CENTER);

            // 进度条
            progressBar = new JProgressBar(0, totalCountries);
            progressBar.setStringPainted(true);
            controlPanel.add(progressBar, BorderLayout.SOUTH);

            add(controlPanel, BorderLayout.NORTH);

            // 报表显示区域
            scrollPane = new JScrollPane();
            scrollPane.setPreferredSize(new Dimension(1150, 700));
            scrollPane.getVerticalScrollBar().setUnitIncrement(16);
            add(scrollPane, BorderLayout.CENTER);

            // 底部信息面板
            JPanel infoPanel = new JPanel(new BorderLayout());
            infoPanel.setBorder(new EmptyBorder(5, 10, 5, 10));

            JLabel infoLabel = new JLabel("<html><b>明细报表说明:</b> 每行显示一条详细的订单记录，包含订单ID、产品、数量、价格、客户信息等</html>");
            infoLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
            infoPanel.add(infoLabel, BorderLayout.CENTER);

            add(infoPanel, BorderLayout.SOUTH);
        }

        public void startLoading() {
            startTime = System.currentTimeMillis();
            generateInitialCountries();
            performLoad();
        }

        private void generateInitialCountries() {
            // 生成初始的少量国家用于快速显示
            for (int i = 1; i <= INITIAL_COUNTRY_COUNT; i++) {
                Map<String, Object> country = new HashMap<>();
                country.put("ShipCountry", "国家-" + String.format("%03d", i));
                countries.add(country);
            }
        }

        private void performLoad() {
            new Thread(() -> {
                try {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("正在生成明细数据...");
                        progressBar.setValue(countries.size());
                    });

                    // 生成明细数据
                    generateDetailDataForCountries(countries);

                    // 编译报表
                    File jrxml = new File("reports/DetailShippingReport.jrxml");
                    if (!jrxml.exists()) {
                        SwingUtilities.invokeLater(() ->
                            statusLabel.setText("错误: JRXML文件不存在 - " + jrxml.getAbsolutePath()));
                        return;
                    }

                    JasperDesign design = JRXmlLoader.load(jrxml);
                    JasperReport report = JasperCompileManager.compileReport(design);

                    // 创建主数据源
                    List<Map<String, Object>> mainData = new ArrayList<>();
                    for (Map<String, Object> country : countries) {
                        Map<String, Object> mainRow = new HashMap<>();
                        mainRow.put("ShipCountry", country.get("ShipCountry"));
                        mainData.add(mainRow);
                    }

                    JRMapCollectionDataSource mainDs = new JRMapCollectionDataSource(mainData);

                    // 设置参数
                    Map<String, Object> params = new HashMap<>();
                    params.put("SUB_DATA_SOURCE", subDataSources);
                    if (virtualizer != null) {
                        params.put(JRParameter.REPORT_VIRTUALIZER, virtualizer);
                    }

                    // 填充报表
                    currentPrint = JasperFillManager.fillReport(report, params, mainDs);

                    // 更新UI
                    SwingUtilities.invokeLater(() -> {
                        viewerPanel = new JRViewer(currentPrint);
                        scrollPane.setViewportView(viewerPanel);

                        firstScreenTime = System.currentTimeMillis();
                        long firstScreenDuration = firstScreenTime - startTime;

                        statusLabel.setText(String.format("首屏显示完成 - %.2f秒 - %d条记录",
                            firstScreenDuration / 1000.0, getTotalRecords()));
                        progressBar.setValue(countries.size());

                        System.out.println("*** 首屏明细数据显示完成 ***");
                        System.out.println("首屏显示时间: " + String.format("%.2f 秒", firstScreenDuration / 1000.0));
                        System.out.println("首屏记录数: " + getTotalRecords());
                        System.out.println("明细记录内容: 订单ID、产品、数量、价格、客户信息等");
                    });

                    // 后台加载剩余数据
                    loadRemainingDataInBackground();

                } catch (Exception e) {
                    e.printStackTrace();
                    SwingUtilities.invokeLater(() ->
                        statusLabel.setText("加载失败: " + e.getMessage()));
                }
            }).start();
        }

        private void generateDetailDataForCountries(List<Map<String, Object>> countryList) {
            for (Map<String, Object> country : countryList) {
                String countryName = (String) country.get("ShipCountry");
                List<Map<String, Object>> detailRecords = new ArrayList<>();

                // 为每个国家生成详细的订单记录
                int ordersPerCountry = 8; // 每个国家8个订单

                for (int orderIndex = 1; orderIndex <= ordersPerCountry; orderIndex++) {
                    // 每个订单可能包含多个产品
                    int productsPerOrder = 1 + (orderIndex % 4); // 1-4个产品/订单

                    for (int productIndex = 1; productIndex <= productsPerOrder; productIndex++) {
                        Map<String, Object> record = new HashMap<>();

                        // 订单信息
                        record.put("OrderID", String.format("ORD-%s-%04d",
                            countryName.substring(countryName.length()-3).toUpperCase(), orderIndex));
                        record.put("Product", String.format("产品-%d", productIndex));
                        record.put("Quantity", 1 + (orderIndex * productIndex) % 15);
                        record.put("UnitPrice", 10.0 + (orderIndex * productIndex) % 150);

                        // 计算总金额
                        int quantity = (Integer) record.get("Quantity");
                        double unitPrice = (Double) record.get("UnitPrice");
                        double totalAmount = quantity * unitPrice;
                        record.put("TotalAmount", totalAmount);

                        // 运费
                        record.put("Freight", 5.0 + (orderIndex % 30));

                        // 日期信息
                        int year = 2023 + (orderIndex % 2);
                        int month = 1 + (orderIndex % 12);
                        int day = 1 + (orderIndex % 28);

                        Date orderDate = new Date(year - 1900, month - 1, day);
                        Date shipDate = new Date(orderDate.getTime() + (orderIndex * 86400000L));

                        record.put("OrderDate", orderDate);
                        record.put("ShipDate", shipDate);

                        // 地理信息
                        record.put("ShipCountry", countryName);
                        record.put("ShipRegion", String.format("区域-%d", 1 + (orderIndex % 2)));
                        record.put("ShipCity", String.format("城市-%d", 1 + (orderIndex % 3)));

                        // 客户信息
                        record.put("CustomerName", String.format("客户-%04d", orderIndex));

                        detailRecords.add(record);
                    }
                }

                subDataSources.put(countryName, new JRMapCollectionDataSource(detailRecords));
            }
        }

        private void loadRemainingDataInBackground() {
            new Thread(() -> {
                try {
                    int loadedCountries = countries.size();

                    while (loadedCountries < totalCountries) {
                        int batchEnd = Math.min(loadedCountries + batchSize, totalCountries);

                        List<Map<String, Object>> newCountries = new ArrayList<>();
                        for (int i = loadedCountries + 1; i <= batchEnd; i++) {
                            Map<String, Object> country = new HashMap<>();
                            country.put("ShipCountry", "国家-" + String.format("%03d", i));
                            newCountries.add(country);
                        }

                        generateDetailDataForCountries(newCountries);
                        countries.addAll(newCountries);
                        loadedCountries = countries.size();

                        // 更新进度
                        final int progress = loadedCountries;
                        SwingUtilities.invokeLater(() -> {
                            progressBar.setValue(progress);
                            statusLabel.setText(String.format("正在加载明细数据... %d/%d个国家", progress, totalCountries));
                        });

                        // 模拟加载延迟
                        Thread.sleep(100);
                    }

                    completeLoadTime = System.currentTimeMillis();
                    long totalDuration = completeLoadTime - startTime;

                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText(String.format("明细报表加载完成 - %.2f秒 - %d个国家 - %d条记录",
                            totalDuration / 1000.0, countries.size(), getTotalRecords()));
                        progressBar.setValue(totalCountries);

                        System.out.println("*** 明细报表全部加载完成 ***");
                        System.out.println("总加载时间: " + String.format("%.2f 秒", totalDuration / 1000.0));
                        System.out.println("总国家数: " + countries.size());
                        System.out.println("总记录数: " + getTotalRecords());
                        System.out.println("磁盘虚拟化: " + (virtualizer != null ? "已启用" : "未启用"));
                    });

                } catch (Exception e) {
                    e.printStackTrace();
                    SwingUtilities.invokeLater(() ->
                        statusLabel.setText("后台加载失败: " + e.getMessage()));
                }
            }).start();
        }

        private int getTotalRecords() {
            int total = 0;
            for (JRMapCollectionDataSource ds : subDataSources.values()) {
                // 估算记录数
                total += 8; // 每个国家大约8个订单的记录数
            }
            return total;
        }

        private void performReload() {
            if (virtualizer != null) {
                try {
                    virtualizer.cleanup();
                } catch (Exception e) {
                    System.err.println("清理虚拟化器失败: " + e.getMessage());
                }
            }

            countries.clear();
            subDataSources.clear();
            currentPrint = null;
            scrollPane.setViewportView(null);

            statusLabel.setText("重新加载中...");
            progressBar.setValue(0);

            startLoading();
        }

        @Override
        public void dispose() {
            if (progressMonitor != null) {
                progressMonitor.shutdown();
            }

            if (virtualizer != null) {
                try {
                    virtualizer.cleanup();
                } catch (Exception e) {
                    System.err.println("释放虚拟化器失败: " + e.getMessage());
                }
            }

            if (virtualizationTempDir != null) {
                try {
                    Files.deleteIfExists(virtualizationTempDir);
                } catch (IOException e) {
                    System.err.println("删除临时目录失败: " + e.getMessage());
                }
            }

            super.dispose();
        }
    }
}