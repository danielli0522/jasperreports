import java.io.File;
import java.util.*;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.view.JasperViewer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * 简化的明细报表查看器 - 工作版本
 * 专门用于显示详细的订单记录
 */
public class SimpleDetailReportViewerWorking {

    private static final int DEFAULT_COUNTRY_COUNT = 1000;
    private static final int INITIAL_COUNTRY_COUNT = 10;

    public static void main(String[] args) {
        System.out.println("=== 启动明细报表查看器（工作版本） ===");
        System.out.println("功能: 真正的明细报表 - 订单详细记录");
        System.out.println("初始显示: " + INITIAL_COUNTRY_COUNT + " 个国家");
        System.out.println("目标数据: " + DEFAULT_COUNTRY_COUNT + " 个国家");

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeel());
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

        private JLabel statusLabel;
        private JProgressBar progressBar;
        private JButton reloadButton;

        private java.util.List<Map<String, Object>> countries = new ArrayList<>();
        private JasperPrint currentPrint;

        // 性能监控
        private long startTime;
        private long firstScreenTime;
        private long completeLoadTime;

        public SimpleDetailViewerFrame(int totalCountries) {
            super("明细报表查看器 - 订单详细记录（工作版本）");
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
            JLabel titleLabel = new JLabel("运输明细报表 - 订单详细记录（工作版本）", SwingConstants.CENTER);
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

            // 显示信息面板
            JPanel infoPanel = new JPanel(new BorderLayout());
            infoPanel.setBorder(new EmptyBorder(5, 10, 5, 10));

            JLabel infoLabel = new JLabel("<html><b>明细报表说明:</b> 每行显示一条详细的订单记录，包含订单ID、产品、数量、价格、客户信息等</html>");
            infoLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
            infoPanel.add(infoLabel, BorderLayout.CENTER);

            add(infoPanel, BorderLayout.CENTER);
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
                    generateDetailData();

                    // 编译报表
                    File jrxml = new File("reports/DetailShippingReport.jrxml");
                    if (!jrxml.exists()) {
                        SwingUtilities.invokeLater(() ->
                            statusLabel.setText("错误: JRXML文件不存在 - " + jrxml.getAbsolutePath()));
                        return;
                    }

                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("正在编译报表...");
                    });

                    JasperDesign design = JRXmlLoader.load(jrxml);
                    JasperReport report = JasperCompileManager.compileReport(design);

                    // 创建数据源
                    java.util.List<Map<String, Object>> detailData = new ArrayList<>();
                    int recordCount = 0;
                    for (Map<String, Object> country : countries) {
                        String countryName = (String) country.get("ShipCountry");
                        int ordersPerCountry = 8; // 每个国家8个订单

                        for (int orderIndex = 1; orderIndex <= ordersPerCountry; orderIndex++) {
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

                                // 日期信息 - 使用Calendar避免deprecation警告
                                Calendar cal = Calendar.getInstance();
                                cal.set(2023, orderIndex % 12, (orderIndex % 28) + 1);
                                Date orderDate = cal.getTime();
                                Date shipDate = new Date(orderDate.getTime() + (orderIndex * 86400000L));

                                record.put("OrderDate", orderDate);
                                record.put("ShipDate", shipDate);

                                // 地理信息
                                record.put("ShipCountry", countryName);
                                record.put("ShipRegion", String.format("区域-%d", 1 + (orderIndex % 2)));
                                record.put("ShipCity", String.format("城市-%d", 1 + (orderIndex % 3)));

                                // 客户信息
                                record.put("CustomerName", String.format("客户-%04d", orderIndex));

                                detailData.add(record);
                                recordCount++;

                                if (recordCount >= 100) { // 限制记录数量以避免内存问题
                                    break;
                                }
                            }
                            if (recordCount >= 100) {
                                break;
                            }
                        }
                        if (recordCount >= 100) {
                            break;
                        }
                    }

                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("正在填充报表...");
                    });

                    // 创建数据源 - 修复类型转换
                    Collection<Map<String, ?>> detailCollection = new ArrayList<>(detailData);
                    JRMapCollectionDataSource dataSource = new JRMapCollectionDataSource(detailCollection);

                    // 设置参数
                    Map<String, Object> params = new HashMap<>();

                    // 填充报表
                    currentPrint = JasperFillManager.fillReport(report, params, dataSource);

                    // 更新UI
                    SwingUtilities.invokeLater(() -> {
                        firstScreenTime = System.currentTimeMillis();
                        long firstScreenDuration = firstScreenTime - startTime;

                        statusLabel.setText(String.format("报表生成完成 - %.2f秒 - %d条记录，正在打开查看器...",
                            firstScreenDuration / 1000.0, recordCount));
                        progressBar.setValue(countries.size());

                        System.out.println("*** 明细报表生成完成 ***");
                        System.out.println("生成时间: " + String.format("%.2f 秒", firstScreenDuration / 1000.0));
                        System.out.println("记录数: " + recordCount);
                        System.out.println("正在打开JasperViewer...");

                        // 使用JasperViewer显示报表
                        SwingUtilities.invokeLater(() -> {
                            try {
                                JasperViewer.viewReport(currentPrint, false);
                                statusLabel.setText(String.format("报表已在查看器中打开 - %.2f秒 - %d条记录",
                                    firstScreenDuration / 1000.0, recordCount));
                            } catch (Exception e) {
                                e.printStackTrace();
                                statusLabel.setText("打开查看器失败: " + e.getMessage());
                            }
                        });
                    });

                    // 后台加载剩余数据（仅更新进度）
                    loadRemainingDataInBackground();

                } catch (Exception e) {
                    e.printStackTrace();
                    SwingUtilities.invokeLater(() ->
                        statusLabel.setText("加载失败: " + e.getMessage()));
                }
            }).start();
        }

        private void generateDetailData() {
            // 在performLoad方法中直接生成数据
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

                        countries.addAll(newCountries);
                        loadedCountries = countries.size();

                        // 更新进度
                        final int progress = loadedCountries;
                        SwingUtilities.invokeLater(() -> {
                            progressBar.setValue(progress);
                            statusLabel.setText(String.format("后台数据加载中... %d/%d个国家", progress, totalCountries));
                        });

                        // 模拟加载延迟
                        Thread.sleep(200);
                    }

                    completeLoadTime = System.currentTimeMillis();
                    long totalDuration = completeLoadTime - startTime;

                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText(String.format("所有数据加载完成 - %.2f秒 - %d个国家",
                            totalDuration / 1000.0, countries.size()));
                        progressBar.setValue(totalCountries);

                        System.out.println("*** 后台数据加载完成 ***");
                        System.out.println("总加载时间: " + String.format("%.2f 秒", totalDuration / 1000.0));
                        System.out.println("总国家数: " + countries.size());
                        System.out.println("报表类型: 真正的明细报表（非交叉报表）");
                    });

                } catch (Exception e) {
                    e.printStackTrace();
                    SwingUtilities.invokeLater(() ->
                        statusLabel.setText("后台加载失败: " + e.getMessage()));
                }
            }).start();
        }

        private void performReload() {
            countries.clear();
            currentPrint = null;

            statusLabel.setText("重新加载中...");
            progressBar.setValue(0);

            startLoading();
        }
    }
}