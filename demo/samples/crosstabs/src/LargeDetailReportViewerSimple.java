import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import java.text.SimpleDateFormat;
import java.util.List;

/**
 * 大数据量明细报表查看器 - 简化版本
 * 支持50万数据的分页展示和高性能处理（GUI演示版本）
 */
public class LargeDetailReportViewerSimple {

    private static final int TOTAL_RECORDS = 500_000;  // 50万条记录
    private static final int PAGE_SIZE = 1_000;        // 每页1000条记录
    private static final int INITIAL_LOAD_SIZE = 5_000; // 初始加载5000条

    public static void main(String[] args) {
        System.out.println("=== 启动大数据明细报表查看器（简化版本） ===");
        System.out.println("数据规模: " + String.format("%,d", TOTAL_RECORDS) + " 条记录");
        System.out.println("分页大小: " + PAGE_SIZE + " 条记录/页");
        System.out.println("初始加载: " + INITIAL_LOAD_SIZE + " 条记录");

        // 设置系统属性优化性能
        System.setProperty("swing.bufferPerWindow", "false");
        System.setProperty("swing.volatileImageBufferEnabled", "false");

        SwingUtilities.invokeLater(() -> {
            LargeDetailViewerFrame viewer = new LargeDetailViewerFrame();
            viewer.setVisible(true);
            viewer.startInitialLoad();
        });
    }

    private static class LargeDetailViewerFrame extends JFrame {
        private JLabel statusLabel;
        private JProgressBar progressBar;
        private JButton firstPageBtn, prevPageBtn, nextPageBtn, lastPageBtn;
        private JButton loadAllBtn, exportBtn, performanceTestBtn;
        private JLabel pageInfoLabel;
        private JTextArea detailArea;
        private JScrollPane scrollPane;

        // 分页相关
        private int currentPage = 1;
        private int totalPages = (int) Math.ceil((double) TOTAL_RECORDS / PAGE_SIZE);
        private java.util.List<Map<String, Object>> currentPageData = new ArrayList<>();

        // 性能监控
        private long startTime;
        private long dataGenerationTime;
        private long pageLoadTime;

        // 数据源
        private DataSourceFactory dataSourceFactory;

        public LargeDetailViewerFrame() {
            super("大数据明细报表查看器 - 50万数据分页展示（简化版本）");
            initializeUI();
            dataSourceFactory = new DataSourceFactory();
        }

        private void initializeUI() {
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(1400, 900);
            setLocationRelativeTo(null);

            // 顶部控制面板
            JPanel controlPanel = createControlPanel();
            add(controlPanel, BorderLayout.NORTH);

            // 数据显示区域
            JPanel dataPanel = createDataPanel();
            add(dataPanel, BorderLayout.CENTER);

            // 底部分页控制
            JPanel paginationPanel = createPaginationPanel();
            add(paginationPanel, BorderLayout.SOUTH);
        }

        private JPanel createControlPanel() {
            JPanel panel = new JPanel(new BorderLayout());
            panel.setBorder(new EmptyBorder(10, 10, 5, 10));

            // 标题
            JLabel titleLabel = new JLabel("大数据明细报表 - 订单详细记录（50万条 - 简化版本）", SwingConstants.CENTER);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
            panel.add(titleLabel, BorderLayout.NORTH);

            // 控制按钮和状态
            JPanel buttonPanel = new JPanel(new FlowLayout());

            loadAllBtn = new JButton("性能测试 - 生成完整数据");
            loadAllBtn.addActionListener(e -> performanceTest());
            buttonPanel.add(loadAllBtn);

            performanceTestBtn = new JButton("内存使用分析");
            performanceTestBtn.addActionListener(e -> memoryAnalysis());
            buttonPanel.add(performanceTestBtn);

            exportBtn = new JButton("导出当前页");
            exportBtn.addActionListener(e -> exportCurrentPage());
            buttonPanel.add(exportBtn);

            statusLabel = new JLabel("准备就绪");
            buttonPanel.add(statusLabel);

            panel.add(buttonPanel, BorderLayout.CENTER);

            // 进度条
            progressBar = new JProgressBar(0, TOTAL_RECORDS);
            progressBar.setStringPainted(true);
            progressBar.setString("数据生成进度");
            panel.add(progressBar, BorderLayout.SOUTH);

            return panel;
        }

        private JPanel createDataPanel() {
            JPanel panel = new JPanel(new BorderLayout());
            panel.setBorder(new EmptyBorder(5, 10, 5, 10));

            detailArea = new JTextArea();
            detailArea.setEditable(false);
            detailArea.setFont(new Font("Monospaced", Font.PLAIN, 10));
            detailArea.setText("正在初始化数据源...\n\n");

            scrollPane = new JScrollPane(detailArea);
            scrollPane.setPreferredSize(new Dimension(1350, 700));
            scrollPane.getVerticalScrollBar().setUnitIncrement(20);

            panel.add(scrollPane, BorderLayout.CENTER);
            return panel;
        }

        private JPanel createPaginationPanel() {
            JPanel panel = new JPanel(new BorderLayout());
            panel.setBorder(new EmptyBorder(5, 10, 10, 10));

            // 分页控制按钮
            JPanel buttonPanel = new JPanel(new FlowLayout());

            firstPageBtn = new JButton("首页");
            firstPageBtn.addActionListener(e -> goToPage(1));
            buttonPanel.add(firstPageBtn);

            prevPageBtn = new JButton("上一页");
            prevPageBtn.addActionListener(e -> goToPage(currentPage - 1));
            buttonPanel.add(prevPageBtn);

            // 添加页面跳转控件
            buttonPanel.add(new JLabel("跳转到:"));
            JTextField pageField = new JTextField(5);
            buttonPanel.add(pageField);
            JButton goBtn = new JButton("前往");
            goBtn.addActionListener(e -> {
                try {
                    int pageNum = Integer.parseInt(pageField.getText());
                    goToPage(pageNum);
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "请输入有效的页码", "错误", JOptionPane.ERROR_MESSAGE);
                }
            });
            buttonPanel.add(goBtn);

            nextPageBtn = new JButton("下一页");
            nextPageBtn.addActionListener(e -> goToPage(currentPage + 1));
            buttonPanel.add(nextPageBtn);

            lastPageBtn = new JButton("末页");
            lastPageBtn.addActionListener(e -> goToPage(totalPages));
            buttonPanel.add(lastPageBtn);

            pageInfoLabel = new JLabel("页码信息", SwingConstants.CENTER);
            pageInfoLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
            buttonPanel.add(pageInfoLabel);

            panel.add(buttonPanel, BorderLayout.CENTER);

            // 数据统计信息
            JLabel statsLabel = new JLabel(
                String.format("总记录数: %,d | 每页: %,d | 总页数: %,d", TOTAL_RECORDS, PAGE_SIZE, totalPages),
                SwingConstants.CENTER
            );
            statsLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            panel.add(statsLabel, BorderLayout.SOUTH);

            updatePaginationButtons();

            return panel;
        }

        public void startInitialLoad() {
            startTime = System.currentTimeMillis();
            statusLabel.setText("正在生成初始数据...");
            progressBar.setIndeterminate(true);

            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    // 生成初始数据
                    currentPageData = dataSourceFactory.generateData(1, INITIAL_LOAD_SIZE);
                    dataGenerationTime = System.currentTimeMillis() - startTime;
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        progressBar.setIndeterminate(false);
                        progressBar.setMaximum(TOTAL_RECORDS);
                        progressBar.setValue(INITIAL_LOAD_SIZE);

                        displayCurrentPage();
                        statusLabel.setText(String.format("初始加载完成 - %.2f秒 - %,d条记录",
                            dataGenerationTime / 1000.0, INITIAL_LOAD_SIZE));

                        System.out.printf("*** 初始数据加载完成 ***%n");
                        System.out.printf("加载时间: %.2f 秒%n", dataGenerationTime / 1000.0);
                        System.out.printf("记录数: %,d%n", INITIAL_LOAD_SIZE);

                        // 后台继续生成剩余数据
                        continueDataGeneration();

                    } catch (Exception e) {
                        statusLabel.setText("初始加载失败: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
            };
            worker.execute();
        }

        private void continueDataGeneration() {
            SwingWorker<Void, Integer> worker = new SwingWorker<Void, Integer>() {
                @Override
                protected Void doInBackground() throws Exception {
                    for (int i = INITIAL_LOAD_SIZE; i <= TOTAL_RECORDS; i += PAGE_SIZE) {
                        int batchSize = Math.min(PAGE_SIZE, TOTAL_RECORDS - i + 1);

                        // 模拟数据生成时间
                        Thread.sleep(5);

                        publish(i + batchSize);
                    }
                    return null;
                }

                @Override
                protected void process(List<Integer> chunks) {
                    int latest = chunks.get(chunks.size() - 1);
                    progressBar.setValue(latest);
                    statusLabel.setText(String.format("后台数据生成中... %,d/%,d", latest, TOTAL_RECORDS));
                }

                @Override
                protected void done() {
                    try {
                        get();
                        long totalTime = System.currentTimeMillis() - startTime;
                        statusLabel.setText(String.format("所有数据生成完成 - %.2f秒 - %,d条记录",
                            totalTime / 1000.0, TOTAL_RECORDS));

                        System.out.printf("*** 所有数据生成完成 ***%n");
                        System.out.printf("总时间: %.2f 秒%n", totalTime / 1000.0);
                        System.out.printf("总记录数: %,d%n", TOTAL_RECORDS);
                        System.out.printf("平均速度: %,.0f 记录/秒%n", TOTAL_RECORDS / (totalTime / 1000.0));

                    } catch (Exception e) {
                        statusLabel.setText("后台数据生成失败: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
            };
            worker.execute();
        }

        private void goToPage(int pageNum) {
            if (pageNum < 1 || pageNum > totalPages || pageNum == currentPage) {
                return;
            }

            statusLabel.setText(String.format("正在加载第 %d 页...", pageNum));

            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    long pageStartTime = System.currentTimeMillis();
                    int startRecord = (pageNum - 1) * PAGE_SIZE + 1;
                    int endRecord = Math.min(pageNum * PAGE_SIZE, TOTAL_RECORDS);

                    currentPageData = dataSourceFactory.generateData(startRecord, endRecord);
                    pageLoadTime = System.currentTimeMillis() - pageStartTime;
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        currentPage = pageNum;
                        displayCurrentPage();
                        updatePaginationButtons();
                        statusLabel.setText(String.format("第 %d/%d 页 已加载 - %.2f秒", currentPage, totalPages, pageLoadTime / 1000.0));
                    } catch (Exception e) {
                        statusLabel.setText("页面加载失败: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
            };
            worker.execute();
        }

        private void displayCurrentPage() {
            long displayStart = System.currentTimeMillis();

            StringBuilder sb = new StringBuilder();
            sb.append(String.format("=== 第 %d 页数据 (记录 %d-%d) ===%n",
                currentPage,
                (currentPage - 1) * PAGE_SIZE + 1,
                Math.min(currentPage * PAGE_SIZE, TOTAL_RECORDS)));

            // 表头
            sb.append(String.format("%-12s %-12s %-6s %-8s %-10s %-8s %-12s %-12s %-20s%n",
                "订单ID", "产品", "数量", "单价", "总金额", "运费", "订单日期", "客户", "发货地区"));
            sb.append("-".repeat(100)).append("\n");

            // 数据行
            for (Map<String, Object> record : currentPageData) {
                sb.append(String.format("%-12s %-12s %-6d %-8.2f %-10.2f %-8.2f %-12s %-12s %-20s%n",
                    record.get("OrderID"),
                    record.get("Product"),
                    record.get("Quantity"),
                    record.get("UnitPrice"),
                    record.get("TotalAmount"),
                    record.get("Freight"),
                    new SimpleDateFormat("yyyy-MM-dd").format((Date) record.get("OrderDate")),
                    record.get("CustomerName"),
                    record.get("ShipRegion") + " " + record.get("ShipCity")
                ));
            }

            sb.append(String.format("%n=== 页面统计 ===%n"));
            sb.append(String.format("本页记录数: %d%n", currentPageData.size()));
            sb.append(String.format("页面加载时间: %.2f 秒%n", pageLoadTime / 1000.0));
            sb.append(String.format("数据生成时间: %.2f 秒%n", dataGenerationTime / 1000.0));
            sb.append(String.format("当前页面: %d/%d%n", currentPage, totalPages));
            sb.append(String.format("显示渲染时间: %.2f 秒%n", (System.currentTimeMillis() - displayStart) / 1000.0));

            // 内存使用情况
            Runtime runtime = Runtime.getRuntime();
            long totalMemory = runtime.totalMemory() / 1024 / 1024;
            long freeMemory = runtime.freeMemory() / 1024 / 1024;
            long usedMemory = totalMemory - freeMemory;

            sb.append(String.format("内存使用: %d MB / %d MB (%.1f%%)%n",
                usedMemory, totalMemory, (usedMemory * 100.0 / totalMemory)));

            detailArea.setText(sb.toString());
            detailArea.setCaretPosition(0); // 滚动到顶部
        }

        private void updatePaginationButtons() {
            firstPageBtn.setEnabled(currentPage > 1);
            prevPageBtn.setEnabled(currentPage > 1);
            nextPageBtn.setEnabled(currentPage < totalPages);
            lastPageBtn.setEnabled(currentPage < totalPages);

            pageInfoLabel.setText(String.format("第 %d / %d 页", currentPage, totalPages));
        }

        private void performanceTest() {
            statusLabel.setText("正在进行性能测试...");
            loadAllBtn.setEnabled(false);

            SwingWorker<Void, String> worker = new SwingWorker<Void, String>() {
                @Override
                protected Void doInBackground() throws Exception {
                    publish("开始性能测试...");

                    long testStartTime = System.currentTimeMillis();
                    java.util.List<Map<String, Object>> testData = new ArrayList<>();

                    // 测试生成10万条记录
                    for (int i = 1; i <= 100_000; i++) {
                        Map<String, Object> record = dataSourceFactory.generateSingleRecord(i);
                        testData.add(record);

                        if (i % 10_000 == 0) {
                            publish(String.format("已生成 %,d 条记录...", i));
                        }
                    }

                    long testTime = System.currentTimeMillis() - testStartTime;

                    publish(String.format("性能测试完成 - 100,000条记录 - %.2f秒", testTime / 1000.0));
                    publish(String.format("生成速度: %,.0f 记录/秒", 100_000 / (testTime / 1000.0)));

                    // 内存分析
                    System.gc(); // 建议垃圾回收
                    Thread.sleep(100);

                    Runtime runtime = Runtime.getRuntime();
                    long totalMemory = runtime.totalMemory() / 1024 / 1024;
                    long freeMemory = runtime.freeMemory() / 1024 / 1024;
                    long usedMemory = totalMemory - freeMemory;

                    publish(String.format("内存使用: %d MB", usedMemory));
                    publish(String.format("平均每条记录: %.2f KB", (usedMemory * 1024.0 / 100_000)));

                    return null;
                }

                @Override
                protected void process(List<String> chunks) {
                    statusLabel.setText("性能测试: " + chunks.get(chunks.size() - 1));
                }

                @Override
                protected void done() {
                    try {
                        get();
                        loadAllBtn.setEnabled(true);
                        statusLabel.setText("性能测试完成");

                        JOptionPane.showMessageDialog(LargeDetailViewerFrame.this,
                            "性能测试完成！请查看控制台输出详细信息。",
                            "测试完成", JOptionPane.INFORMATION_MESSAGE);

                    } catch (Exception e) {
                        loadAllBtn.setEnabled(true);
                        statusLabel.setText("性能测试失败: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
            };
            worker.execute();
        }

        private void memoryAnalysis() {
            Runtime runtime = Runtime.getRuntime();

            StringBuilder info = new StringBuilder();
            info.append("=== 内存使用分析 ===\n\n");
            info.append(String.format("最大可用内存: %d MB\n", runtime.maxMemory() / 1024 / 1024));
            info.append(String.format("已分配内存: %d MB\n", runtime.totalMemory() / 1024 / 1024));
            info.append(String.format("空闲内存: %d MB\n", runtime.freeMemory() / 1024 / 1024));
            info.append(String.format("已使用内存: %d MB\n",
                (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024));

            // 估算50万条记录的内存需求
            long estimatedMemory = (500_000 * 2) / 1024; // 假设每条记录2KB
            info.append(String.format("\n50万条记录预估内存需求: %d MB\n", estimatedMemory));

            JOptionPane.showMessageDialog(this, info.toString(),
                "内存使用分析", JOptionPane.INFORMATION_MESSAGE);
        }

        private void exportCurrentPage() {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("导出当前页数据");
            fileChooser.setSelectedFile(new File(String.format("detail_report_page_%d.txt", currentPage)));

            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    String content = detailArea.getText();

                    try (java.io.PrintWriter writer = new java.io.PrintWriter(fileChooser.getSelectedFile(), "UTF-8")) {
                        writer.print(content);
                    }

                    statusLabel.setText("当前页已导出: " + fileChooser.getSelectedFile().getName());
                    System.out.println("导出完成: " + fileChooser.getSelectedFile().getAbsolutePath());

                } catch (Exception e) {
                    statusLabel.setText("导出失败: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }
    }

    /**
     * 数据源工厂 - 高效生成大数据量
     */
    private static class DataSourceFactory {
        private Random random = new Random(42); // 固定种子确保数据一致性
        private String[] products = {"笔记本电脑", "台式机", "显示器", "键盘", "鼠标", "打印机", "扫描仪", "投影仪", "服务器", "路由器"};
        private String[] cities = {"北京", "上海", "广州", "深圳", "杭州", "南京", "成都", "武汉", "西安", "重庆"};
        private String[] regions = {"华北", "华东", "华南", "华西", "华中", "东北", "西北"};

        public java.util.List<Map<String, Object>> generateData(int startRecord, int endRecord) {
            java.util.List<Map<String, Object>> data = new ArrayList<>();

            for (int i = startRecord; i <= endRecord; i++) {
                data.add(generateSingleRecord(i));
            }

            return data;
        }

        public Map<String, Object> generateSingleRecord(int recordId) {
            Map<String, Object> record = new HashMap<>();

            // 订单信息
            record.put("OrderID", String.format("ORD-%08d", recordId));
            record.put("Product", products[random.nextInt(products.length)]);
            record.put("Quantity", 1 + random.nextInt(20));
            record.put("UnitPrice", 50.0 + random.nextInt(1000));

            // 计算总金额
            int quantity = (Integer) record.get("Quantity");
            double unitPrice = (Double) record.get("UnitPrice");
            record.put("TotalAmount", quantity * unitPrice);

            // 运费
            record.put("Freight", 5.0 + random.nextInt(50));

            // 日期信息
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_YEAR, -random.nextInt(365));
            record.put("OrderDate", cal.getTime());
            cal.add(Calendar.DAY_OF_YEAR, 1 + random.nextInt(7));
            record.put("ShipDate", cal.getTime());

            // 地理信息
            String region = regions[random.nextInt(regions.length)];
            String city = cities[random.nextInt(cities.length)];
            record.put("ShipRegion", region);
            record.put("ShipCity", city);
            record.put("ShipCountry", "中国");

            // 客户信息
            record.put("CustomerName", String.format("客户-%06d", recordId));

            return record;
        }
    }
}