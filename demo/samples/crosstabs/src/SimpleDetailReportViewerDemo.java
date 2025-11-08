import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * 简化的明细报表查看器 - 演示版本
 * 仅显示GUI界面，模拟报表加载过程
 */
public class SimpleDetailReportViewerDemo {

    private static final int DEFAULT_COUNTRY_COUNT = 1000;
    private static final int INITIAL_COUNTRY_COUNT = 10;

    public static void main(String[] args) {
        System.out.println("=== 启动明细报表查看器（演示版本） ===");
        System.out.println("功能: 明细报表GUI演示（模拟数据加载）");
        System.out.println("初始显示: " + INITIAL_COUNTRY_COUNT + " 个国家");
        System.out.println("目标数据: " + DEFAULT_COUNTRY_COUNT + " 个国家");

        // 使用默认外观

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
        private JTextArea detailArea;

        // 性能监控
        private long startTime;
        private long firstScreenTime;
        private long completeLoadTime;

        public SimpleDetailViewerFrame(int totalCountries) {
            super("明细报表查看器 - 演示版本（GUI展示）");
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
            JLabel titleLabel = new JLabel("运输明细报表 - 演示版本（GUI展示）", SwingConstants.CENTER);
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

            // 详细信息显示区域
            detailArea = new JTextArea();
            detailArea.setEditable(false);
            detailArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
            detailArea.setText("等待加载明细数据...\n\n" +
                "预期数据结构：\n" +
                "- 订单ID (OrderID)\n" +
                "- 产品名称 (Product)\n" +
                "- 数量 (Quantity)\n" +
                "- 单价 (UnitPrice)\n" +
                "- 总金额 (TotalAmount)\n" +
                "- 运费 (Freight)\n" +
                "- 订单日期 (OrderDate)\n" +
                "- 发货日期 (ShipDate)\n" +
                "- 发货国家 (ShipCountry)\n" +
                "- 发货区域 (ShipRegion)\n" +
                "- 发货城市 (ShipCity)\n" +
                "- 客户名称 (CustomerName)\n\n");

            JScrollPane scrollPane = new JScrollPane(detailArea);
            scrollPane.setPreferredSize(new Dimension(1150, 650));
            add(scrollPane, BorderLayout.CENTER);

            // 底部信息面板
            JPanel infoPanel = new JPanel(new BorderLayout());
            infoPanel.setBorder(new EmptyBorder(5, 10, 5, 10));

            JLabel infoLabel = new JLabel("<html><b>演示说明:</b> 这是一个GUI演示版本，展示明细报表的界面设计和数据结构。实际版本会使用JasperReports生成和显示报表。</html>");
            infoLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
            infoPanel.add(infoLabel, BorderLayout.CENTER);

            add(infoPanel, BorderLayout.SOUTH);
        }

        public void startLoading() {
            startTime = System.currentTimeMillis();
            performLoad();
        }

        private void performLoad() {
            new Thread(() -> {
                try {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("正在生成模拟明细数据...");
                        progressBar.setValue(0);
                    });

                    // 模拟数据生成和报表处理
                    StringBuilder detailData = new StringBuilder();
                    int recordCount = 0;

                    for (int countryIndex = 1; countryIndex <= INITIAL_COUNTRY_COUNT; countryIndex++) {
                        String countryName = String.format("国家-%03d", countryIndex);
                        int ordersPerCountry = 8;

                        for (int orderIndex = 1; orderIndex <= ordersPerCountry; orderIndex++) {
                            int productsPerOrder = 1 + (orderIndex % 4);

                            for (int productIndex = 1; productIndex <= productsPerOrder; productIndex++) {
                                String record = String.format(
                                    "订单ID: ORD-%s-%04d | 产品: 产品-%d | 数量: %2d | 单价: %6.2f | 总金额: %8.2f | 运费: %5.2f | 国家: %s | 客户: 客户-%04d%n",
                                    countryName.substring(countryName.length()-3).toUpperCase(),
                                    orderIndex,
                                    productIndex,
                                    1 + (orderIndex * productIndex) % 15,
                                    10.0 + (orderIndex * productIndex) % 150,
                                    (1 + (orderIndex * productIndex) % 15) * (10.0 + (orderIndex * productIndex) % 150),
                                    5.0 + (orderIndex % 30),
                                    countryName,
                                    orderIndex
                                );

                                detailData.append(record);
                                recordCount++;

                                // 限制显示记录数量以避免界面卡顿
                                if (recordCount >= 100) {
                                    break;
                                }
                            }
                            if (recordCount >= 100) {
                                break;
                            }
                        }

                        // 更新进度
                        final int progress = countryIndex;
                        SwingUtilities.invokeLater(() -> {
                            progressBar.setValue(progress);
                            statusLabel.setText(String.format("正在生成模拟数据... %d/%d个国家", progress, INITIAL_COUNTRY_COUNT));
                        });

                        if (recordCount >= 100) {
                            break;
                        }
                    }

                    // 模拟报表编译时间
                    Thread.sleep(1000);

                    firstScreenTime = System.currentTimeMillis();
                    long firstScreenDuration = firstScreenTime - startTime;
                    final long displayDuration = firstScreenDuration;
                    final int totalRecords = recordCount;

                    SwingUtilities.invokeLater(() -> {
                        detailArea.setText("=== 明细报表数据（模拟） ===\n\n" + detailData.toString() +
                            String.format("\n=== 统计信息 ===\n生成时间: %.2f 秒\n显示记录数: %d\n报表类型: 明细报表（非交叉报表）\n\n",
                            displayDuration / 1000.0, totalRecords) +
                            "注意：这是演示版本，显示的是模拟数据。\n" +
                            "实际版本会使用JasperReports引擎生成专业的报表格式。\n" +
                            "支持的功能包括：\n" +
                            "- 专业报表布局\n" +
                            "- 数据分组和汇总\n" +
                            "- 图表和可视化\n" +
                            "- PDF/HTML/Excel导出\n" +
                            "- 打印功能\n");

                        statusLabel.setText(String.format("模拟报表显示完成 - %.2f秒 - %d条记录",
                            displayDuration / 1000.0, totalRecords));
                        progressBar.setValue(INITIAL_COUNTRY_COUNT);

                        System.out.println("*** 演示版本报表显示完成 ***");
                        System.out.println("显示时间: " + String.format("%.2f 秒", displayDuration / 1000.0));
                        System.out.println("记录数: " + totalRecords);
                        System.out.println("类型: GUI演示版本（模拟数据）");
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

        private void loadRemainingDataInBackground() {
            new Thread(() -> {
                try {
                    for (int i = INITIAL_COUNTRY_COUNT + 1; i <= totalCountries; i += 50) {
                        int batchEnd = Math.min(i + 49, totalCountries);
                        final int progress = batchEnd;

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
                        statusLabel.setText(String.format("所有模拟数据加载完成 - %.2f秒 - %d个国家",
                            totalDuration / 1000.0, totalCountries));
                        progressBar.setValue(totalCountries);

                        System.out.println("*** 后台数据加载完成 ***");
                        System.out.println("总加载时间: " + String.format("%.2f 秒", totalDuration / 1000.0));
                        System.out.println("总国家数: " + totalCountries);
                        System.out.println("报表类型: 明细报表演示版本");
                    });

                } catch (Exception e) {
                    e.printStackTrace();
                    SwingUtilities.invokeLater(() ->
                        statusLabel.setText("后台加载失败: " + e.getMessage()));
                }
            }).start();
        }

        private void performReload() {
            detailArea.setText("重新加载中...\n\n");
            statusLabel.setText("重新加载中...");
            progressBar.setValue(0);

            startLoading();
        }
    }
}