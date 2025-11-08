import java.io.File;
import java.util.*;
import java.util.List;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.view.JasperViewer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * 简化的明细报表查看器 - 修复版本
 * 专门用于显示详细的订单记录
 */
public class SimpleDetailReportViewerFixed {

    private static final int DEFAULT_COUNTRY_COUNT = 1000;
    private static final int INITIAL_COUNTRY_COUNT = 10;

    public static void main(String[] args) {
        System.out.println("=== 启动明细报表查看器（修复版本） ===");
        System.out.println("功能: 真正的明细报表 - 订单详细记录");
        System.out.println("初始显示: " + INITIAL_COUNTRY_COUNT + " 个国家");
        System.out.println("目标数据: " + DEFAULT_COUNTRY_COUNT + " 个国家");

        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeel());
        } catch (Exception e) {
            System.err.println("设置外观失败: " + e.getMessage());
        }

        SwingUtilities.invokeLater(() -> {
            SimpleDetailViewerFrame viewer = new SimpleDetailViewerFrame(DEFAULT_COUNTRY_COUNT);
            viewer.setVisible(true);
            viewer.startLoading();
        });
    }

    private static class SimpleDetailViewerFrame extends JFrame {
        private final int totalCountries;

        // 使用JasperViewer直接显示
        private JScrollPane scrollPane;
        private JLabel statusLabel;
        private JProgressBar progressBar;
        private JButton reloadButton;

        private java.util.List<Map<String, Object>> countries = new ArrayList<>();
        private Map<String, JRMapCollectionDataSource> subDataSources = new HashMap<>();
        private JasperPrint currentPrint;

        // 性能监控
        private long startTime;
        private long firstScreenTime;
        private long completeLoadTime;

        public SimpleDetailViewerFrame(int totalCountries) {
            super("明细报表查看器 - 订单详细记录（修复版本）");
            this.totalCountries = totalCountries;

            initializeUI();
        }

        private void initializeUI() {
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(1200, 800);
            setLocationRelativeTo(null);

            // 顶部控制面板
            JPanel controlPanel = new JPanel(new BorderLayout());
            controlPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

            // 标题
            JLabel titleLabel = new JLabel("运输明细报表 - 订单详细记录（修复版本）", SwingConstants.CENTER);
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

                    // 创建主数据源 - 修复类型转换问题
                    java.util.List<Map<String, Object>> mainData = new ArrayList<>();
                    for (Map<String, Object> country : countries) {
                        Map<String, Object> mainRow = new HashMap<>();
                        mainRow.put("ShipCountry", country.get("ShipCountry"));
                        mainData.add(mainRow);
                    }

                    Collection<Map<String, ?>> mainDataCollection = new Collection<>(mainData);
                    JRMapCollectionDataSource mainDs = new JRMapCollectionDataSource(mainDataCollection);

                    // 设置参数
                    Map<String, Object> params = new HashMap<>();
                    params.put("SUB_DATA_SOURCE", subDataSources);

                    // 填充报表
                    currentPrint = JasperFillManager.fillReport(report, params, mainDs);

                    // 更新UI
                    SwingUtilities.invokeLater(() -> {
                        // 使用JasperViewer直接显示报表
                        SwingUtilities.invokeLater(() -> {
                            JasperViewer.viewReport(currentPrint, false);
                        });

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

        private void generateDetailDataForCountries(java.util.List<Map<String, Object>> countryList) {
            for (Map<String, Object> country : countryList) {
                String countryName = (String) country.get("ShipCountry");
                java.util.List<Map<String, Object>> detailRecords = new ArrayList<>();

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
                        @SuppressWarnings("deprecation")
                        Date orderDate = new Date(2023 - 1900, (orderIndex % 12), (orderIndex % 28) + 1);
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

                // 修复类型转换问题
                Collection<Map<String, ?>> detailCollection = new Collection<>(detailRecords);
                subDataSources.put(countryName, new JRMapCollectionDataSource(detailCollection));
            }
        }

        private void loadRemainingDataInBackground() {
            new Thread(() -> {
                try {
                    int loadedCountries = countries.size();

                    while (loadedCountries < totalCountries) {
                        int batchEnd = Math.min(loadedCountries + 50, totalCountries);

                        java.util.List<Map<String, Object>> newCountries = new ArrayList<>();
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
                        Thread.sleep(200);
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
                        System.out.println("报表类型: 真正的明细报表（非交叉报表）");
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
                total += 20; // 每个国家大约20条明细记录
            }
            return total;
        }

        private void performReload() {
            countries.clear();
            subDataSources.clear();
            currentPrint = null;
            scrollPane.setViewportView(null);

            statusLabel.setText("重新加载中...");
            progressBar.setValue(0);

            startLoading();
        }
    }
}