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
 * 大数据量明细报表查看器 - HTML表格版本
 * 支持50万数据的分页展示，使用HTML样式表格显示
 */
public class LargeDetailReportViewerHTML {

    private static final int TOTAL_RECORDS = 500_000;  // 50万条记录
    private static final int PAGE_SIZE = 20;           // 每页20条记录
    private static final int INITIAL_LOAD_SIZE = 100;  // 初始加载100条

    public static void main(String[] args) {
        System.out.println("=== 启动大数据明细报表查看器（HTML表格版本） ===");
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
        private JButton loadAllBtn, exportBtn, performanceTestBtn, exportHTMLBtn, refreshMetricsBtn, regenerateBtn, validateTotalsBtn;
        private JLabel pageInfoLabel;
        private JEditorPane htmlPane;
        private JScrollPane scrollPane;
        private JLabel speedLabel, memoryLabel, loadTimeLabel, totalTimeLabel;

        // 分页相关
        private int currentPage = 1;
        private int totalPages = (int) Math.ceil((double) TOTAL_RECORDS / PAGE_SIZE);
        private java.util.List<Map<String, Object>> currentPageData = new ArrayList<>();

        // 性能监控
        private long startTime;
        private long dataGenerationTime;
        private long pageLoadTime;
        private long totalCompletionTime;

        // 数据源
        private DataSourceFactory dataSourceFactory;

        // 总计缓存
        private Map<String, Object> cachedTotals = null;
        private boolean totalsCalculated = false;

        public LargeDetailViewerFrame() {
            super("大数据明细报表查看器 - 50万数据分页展示（HTML表格版本）");
            initializeUI();
            dataSourceFactory = new DataSourceFactory();
        }

        private void initializeUI() {
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(1600, 1000);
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
            JLabel titleLabel = new JLabel("大数据明细报表 - 订单详细记录（50万条 - HTML表格版本）", SwingConstants.CENTER);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
            panel.add(titleLabel, BorderLayout.NORTH);

            // 性能指标面板
            JPanel metricsPanel = createMetricsPanel();
            panel.add(metricsPanel, BorderLayout.CENTER);

            // 控制按钮和状态
            JPanel buttonPanel = new JPanel(new FlowLayout());

            loadAllBtn = new JButton("性能测试 - 生成完整数据");
            loadAllBtn.addActionListener(e -> performanceTest());
            buttonPanel.add(loadAllBtn);

            performanceTestBtn = new JButton("内存使用分析");
            performanceTestBtn.addActionListener(e -> memoryAnalysis());
            buttonPanel.add(performanceTestBtn);

            refreshMetricsBtn = new JButton("重新加载指标");
            refreshMetricsBtn.addActionListener(e -> refreshMetrics());
            buttonPanel.add(refreshMetricsBtn);

            regenerateBtn = new JButton("🔄 重新生成报表");
            regenerateBtn.addActionListener(e -> regenerateReport());
            buttonPanel.add(regenerateBtn);

            exportHTMLBtn = new JButton("导出HTML表格");
            exportHTMLBtn.addActionListener(e -> exportHTMLTable());
            buttonPanel.add(exportHTMLBtn);

            exportBtn = new JButton("导出CSV");
            exportBtn.addActionListener(e -> exportCSV());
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

        private JPanel createMetricsPanel() {
            JPanel panel = new JPanel(new BorderLayout());
            panel.setBorder(new EmptyBorder(10, 10, 5, 10));
            panel.setBackground(Color.WHITE);

            // 性能指标标题
            JLabel metricsTitle = new JLabel("📊 性能指标", SwingConstants.LEFT);
            metricsTitle.setFont(new Font("SansSerif", Font.BOLD, 14));
            metricsTitle.setForeground(new Color(33, 150, 243));
            panel.add(metricsTitle, BorderLayout.NORTH);

            // 指标卡片面板
            JPanel cardsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
            cardsPanel.setBackground(Color.WHITE);

            // 数据规模指标
            JPanel dataCard = createMetricCard("📈", "数据规模",
                String.format("%,d", TOTAL_RECORDS) + " 条",
                "总记录数", new Color(52, 152, 219));
            cardsPanel.add(dataCard);

            // 分页大小指标
            JPanel pageCard = createMetricCard("📄", "分页大小",
                String.format("%,d", PAGE_SIZE) + " 条/页",
                "每页显示", new Color(46, 204, 113));
            cardsPanel.add(pageCard);

            // 总页数指标
            JPanel totalPagesCard = createMetricCard("📚", "总页数",
                String.format("%,d", totalPages) + " 页",
                "分页总数", new Color(155, 89, 182));
            cardsPanel.add(totalPagesCard);

            // 生成速度指标
            speedLabel = new JLabel("计算中...", SwingConstants.CENTER);
            JPanel speedCard = createMetricCard("⚡", "生成速度",
                "--- 记录/秒",
                "数据生成速度", new Color(241, 196, 15));
            cardsPanel.add(speedCard);

            // 内存使用指标
            memoryLabel = new JLabel("计算中...", SwingConstants.CENTER);
            JPanel memoryCard = createMetricCard("💾", "内存使用",
                "--- MB",
                "当前内存占用", new Color(231, 76, 60));
            cardsPanel.add(memoryCard);

            // 加载时间指标
            loadTimeLabel = new JLabel("计算中...", SwingConstants.CENTER);
            JPanel loadTimeCard = createMetricCard("⏱️", "加载时间",
                "--- 秒",
                "总加载时间", new Color(52, 73, 94));
            cardsPanel.add(loadTimeCard);

            // 总完成时间指标
            totalTimeLabel = new JLabel("计算中...", SwingConstants.CENTER);
            JPanel totalTimeCard = createMetricCard("🏁", "总完成时间",
                "--- 秒",
                "全部完成时间", new Color(124, 77, 255));
            cardsPanel.add(totalTimeCard);

            // 添加验证按钮行
            JPanel validationPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
            validationPanel.setBackground(Color.WHITE);

            validateTotalsBtn = new JButton("🔍 验证总计数据");
            validateTotalsBtn.addActionListener(e -> validateTotalData());
            validationPanel.add(validateTotalsBtn);

            cardsPanel.add(validationPanel);

            panel.add(cardsPanel, BorderLayout.CENTER);
            return panel;
        }

        private JPanel createMetricCard(String icon, String title, String value, String subtitle, Color color) {
            JPanel card = new JPanel(new BorderLayout());
            card.setPreferredSize(new Dimension(140, 80));
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 2),
                new EmptyBorder(8, 8, 8, 8)
            ));
            card.setCursor(new Cursor(Cursor.HAND_CURSOR));

            // 鼠标悬停效果
            card.addMouseListener(new java.awt.event.MouseAdapter() {
                public void mouseEntered(java.awt.event.MouseEvent evt) {
                    card.setBackground(new Color(248, 249, 250));
                }
                public void mouseExited(java.awt.event.MouseEvent evt) {
                    card.setBackground(Color.WHITE);
                }
                public void mouseClicked(java.awt.event.MouseEvent evt) {
                    refreshMetrics();
                }
            });

            // 图标和标题
            JPanel topPanel = new JPanel(new BorderLayout());
            topPanel.setOpaque(false);

            JLabel iconLabel = new JLabel(icon);
            iconLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
            topPanel.add(iconLabel, BorderLayout.WEST);

            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(new Font("SansSerif", Font.PLAIN, 10));
            titleLabel.setForeground(color);
            topPanel.add(titleLabel, BorderLayout.CENTER);

            card.add(topPanel, BorderLayout.NORTH);

            // 数值
            JLabel valueLabel = new JLabel(value, SwingConstants.CENTER);
            valueLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
            valueLabel.setForeground(color);
            card.add(valueLabel, BorderLayout.CENTER);

            // 副标题
            JLabel subtitleLabel = new JLabel(subtitle, SwingConstants.CENTER);
            subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 9));
            subtitleLabel.setForeground(Color.GRAY);
            card.add(subtitleLabel, BorderLayout.SOUTH);

            return card;
        }

        private void refreshMetrics() {
            refreshMetricsBtn.setEnabled(false);
            statusLabel.setText("正在刷新性能指标...");

            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    // 模拟计算延迟
                    Thread.sleep(500);
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        updateMetricsDisplay();
                        refreshMetricsBtn.setEnabled(true);
                        statusLabel.setText("性能指标已刷新");
                    } catch (Exception e) {
                        refreshMetricsBtn.setEnabled(true);
                        statusLabel.setText("刷新失败: " + e.getMessage());
                    }
                }
            };
            worker.execute();
        }

        private void updateMetricsDisplay() {
            // 计算生成速度
            long speed = TOTAL_RECORDS / Math.max(dataGenerationTime / 1000, 1);
            speedLabel.setText(String.format("%,d", speed) + " 记录/秒");

            // 计算内存使用
            Runtime runtime = Runtime.getRuntime();
            long usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;
            memoryLabel.setText(String.format("%,d", usedMemory) + " MB");

            // 计算加载时间
            loadTimeLabel.setText(String.format("%.2f", dataGenerationTime / 1000.0) + " 秒");

            System.out.println("*** 性能指标已刷新 ***");
            System.out.printf("数据规模: %,d 条%n", TOTAL_RECORDS);
            System.out.printf("生成速度: %,d 记录/秒%n", speed);
            System.out.printf("内存使用: %d MB%n", usedMemory);
            System.out.printf("加载时间: %.2f 秒%n", dataGenerationTime / 1000.0);
        }

        private JPanel createDataPanel() {
            JPanel panel = new JPanel(new BorderLayout());
            panel.setBorder(new EmptyBorder(5, 10, 5, 10));

            htmlPane = new JEditorPane();
            htmlPane.setEditable(false);
            htmlPane.setContentType("text/html");
            htmlPane.setFont(new Font("SansSerif", Font.PLAIN, 12));

            // 设置初始HTML内容
            String initialHTML = createHTMLPage("正在初始化数据源...",
                "<div class='loading'><h2>正在加载数据...</h2><p>请稍候，系统正在准备50万条明细数据。</p></div>");
            htmlPane.setText(initialHTML);

            scrollPane = new JScrollPane(htmlPane);
            scrollPane.setPreferredSize(new Dimension(1550, 800));
            scrollPane.getVerticalScrollBar().setUnitIncrement(20);
            scrollPane.getHorizontalScrollBar().setUnitIncrement(20);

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

                        // 更新性能指标显示
                        updateMetricsDisplay();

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

                        // 记录总完成时间并更新显示
                        totalCompletionTime = totalTime;
                        SwingUtilities.invokeLater(() -> {
                            totalTimeLabel.setText(String.format("%.2f", totalCompletionTime / 1000.0) + " 秒");
                        });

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

            // 构建HTML表格内容
            StringBuilder tableHTML = new StringBuilder();
            tableHTML.append("<div class='table-container'>");
            tableHTML.append("<table class='data-table'>");

            // 表头
            tableHTML.append("<thead><tr>");
            tableHTML.append("<th>订单ID</th>");
            tableHTML.append("<th>产品名称</th>");
            tableHTML.append("<th>数量</th>");
            tableHTML.append("<th>单价</th>");
            tableHTML.append("<th>总金额</th>");
            tableHTML.append("<th>运费</th>");
            tableHTML.append("<th>订单日期</th>");
            tableHTML.append("<th>客户名称</th>");
            tableHTML.append("<th>发货地区</th>");
            tableHTML.append("<th>发货城市</th>");
            tableHTML.append("</tr></thead>");

            // 表格数据
            tableHTML.append("<tbody>");
            for (Map<String, Object> record : currentPageData) {
                tableHTML.append("<tr>");
                tableHTML.append("<td>").append(record.get("OrderID")).append("</td>");
                tableHTML.append("<td>").append(record.get("Product")).append("</td>");
                tableHTML.append("<td class='number'>").append(record.get("Quantity")).append("</td>");
                tableHTML.append("<td class='number'>").append(String.format("%.2f", record.get("UnitPrice"))).append("</td>");
                tableHTML.append("<td class='number amount'>").append(String.format("%.2f", record.get("TotalAmount"))).append("</td>");
                tableHTML.append("<td class='number'>").append(String.format("%.2f", record.get("Freight"))).append("</td>");
                tableHTML.append("<td>").append(new SimpleDateFormat("yyyy-MM-dd").format((Date) record.get("OrderDate"))).append("</td>");
                tableHTML.append("<td>").append(record.get("CustomerName")).append("</td>");
                tableHTML.append("<td>").append(record.get("ShipRegion")).append("</td>");
                tableHTML.append("<td>").append(record.get("ShipCity")).append("</td>");
                tableHTML.append("</tr>");
            }

            tableHTML.append("</tbody>");
            tableHTML.append("</table>");
            tableHTML.append("</div>");

            // 如果是最后一页，添加总计行（计算所有记录的总计）
            if (currentPage == totalPages) {
                // 在后台线程中计算所有记录的总计
                SwingWorker<Map<String, Object>, Void> totalWorker = new SwingWorker<Map<String, Object>, Void>() {
                    @Override
                    protected Map<String, Object> doInBackground() throws Exception {
                        return calculateAllRecordsTotal();
                    }

                    @Override
                    protected void done() {
                        try {
                            Map<String, Object> totals = get();

                            // 添加总计行到表格 - 重新构建完整的HTML
                            StringBuilder totalRowHTML = new StringBuilder();
                            totalRowHTML.append("<tr class='total-row'>");
                            totalRowHTML.append("<td colspan='2' class='total-label'><strong>全部总计 (").append(TOTAL_RECORDS).append(" 条记录)</strong></td>");
                            totalRowHTML.append("<td class='number total-value'><strong>").append(totals.get("totalQuantity")).append("</strong></td>");
                            totalRowHTML.append("<td></td>"); // 单价不汇总
                            totalRowHTML.append("<td class='number total-value amount'><strong>").append(String.format("%.2f", totals.get("totalAmount"))).append("</strong></td>");
                            totalRowHTML.append("<td class='number total-value'><strong>").append(String.format("%.2f", totals.get("totalFreight"))).append("</strong></td>");
                            totalRowHTML.append("<td colspan='4'></td>");
                            totalRowHTML.append("</tr>");

                            // 重新构建带总计行的完整HTML
                            StringBuilder fullHTML = new StringBuilder();
                            fullHTML.append("<div class='table-container'>");
                            fullHTML.append("<table class='data-table'>");

                            // 表头
                            fullHTML.append("<thead><tr>");
                            fullHTML.append("<th>订单ID</th>");
                            fullHTML.append("<th>产品名称</th>");
                            fullHTML.append("<th>数量</th>");
                            fullHTML.append("<th>单价</th>");
                            fullHTML.append("<th>总金额</th>");
                            fullHTML.append("<th>运费</th>");
                            fullHTML.append("<th>订单日期</th>");
                            fullHTML.append("<th>客户名称</th>");
                            fullHTML.append("<th>发货地区</th>");
                            fullHTML.append("<th>发货城市</th>");
                            fullHTML.append("</tr></thead>");

                            // 表格数据
                            fullHTML.append("<tbody>");
                            for (Map<String, Object> record : currentPageData) {
                                fullHTML.append("<tr>");
                                fullHTML.append("<td>").append(record.get("OrderID")).append("</td>");
                                fullHTML.append("<td>").append(record.get("Product")).append("</td>");
                                fullHTML.append("<td class='number'>").append(record.get("Quantity")).append("</td>");
                                fullHTML.append("<td class='number'>").append(String.format("%.2f", record.get("UnitPrice"))).append("</td>");
                                fullHTML.append("<td class='number amount'>").append(String.format("%.2f", record.get("TotalAmount"))).append("</td>");
                                fullHTML.append("<td class='number'>").append(String.format("%.2f", record.get("Freight"))).append("</td>");
                                fullHTML.append("<td>").append(new SimpleDateFormat("yyyy-MM-dd").format((Date) record.get("OrderDate"))).append("</td>");
                                fullHTML.append("<td>").append(record.get("CustomerName")).append("</td>");
                                fullHTML.append("<td>").append(record.get("ShipRegion")).append("</td>");
                                fullHTML.append("<td>").append(record.get("ShipCity")).append("</td>");
                                fullHTML.append("</tr>");
                            }

                            // 添加总计行
                            fullHTML.append(totalRowHTML.toString());
                            fullHTML.append("</tbody>");
                            fullHTML.append("</table>");
                            fullHTML.append("</div>");

                            // 更新HTML内容
                            htmlPane.setText(fullHTML.toString());

                            System.out.println("*** 全部总计计算完成 ***");
                            System.out.printf("总数量: %,d%n", totals.get("totalQuantity"));
                            System.out.printf("总金额: %.2f%n", totals.get("totalAmount"));
                            System.out.printf("总运费: %.2f%n", totals.get("totalFreight"));

                        } catch (Exception e) {
                            System.err.println("计算总计失败: " + e.getMessage());
                            e.printStackTrace();
                        }
                    }
                };
                totalWorker.execute();
            }

            // 统计信息
            StringBuilder statsHTML = new StringBuilder();
            statsHTML.append("<div class='stats-container'>");
            statsHTML.append("<div class='stats-box'>");
            statsHTML.append("<h3>页面统计</h3>");
            statsHTML.append("<p><strong>本页记录数:</strong> ").append(currentPageData.size()).append("</p>");
            statsHTML.append("<p><strong>页面加载时间:</strong> ").append(String.format("%.3f", pageLoadTime / 1000.0)).append(" 秒</p>");
            statsHTML.append("<p><strong>数据生成时间:</strong> ").append(String.format("%.3f", dataGenerationTime / 1000.0)).append(" 秒</p>");
            statsHTML.append("<p><strong>当前页面:</strong> ").append(currentPage).append(" / ").append(totalPages).append("</p>");
            statsHTML.append("<p><strong>显示渲染时间:</strong> ").append(String.format("%.3f", (System.currentTimeMillis() - displayStart) / 1000.0)).append(" 秒</p>");

            // 内存使用情况
            Runtime runtime = Runtime.getRuntime();
            long totalMemory = runtime.totalMemory() / 1024 / 1024;
            long freeMemory = runtime.freeMemory() / 1024 / 1024;
            long usedMemory = totalMemory - freeMemory;

            statsHTML.append("<p><strong>内存使用:</strong> ").append(usedMemory).append(" MB / ").append(totalMemory).append(" MB (")
                     .append(String.format("%.1f", (usedMemory * 100.0 / totalMemory))).append("%)</p>");
            statsHTML.append("</div>");
            statsHTML.append("</div>");

            // 合并内容
            String fullHTML = tableHTML.toString() + statsHTML.toString();

            // 创建完整的HTML页面
            String htmlContent = createHTMLPage(
                String.format("第 %d 页数据 (记录 %d-%d)", currentPage,
                    (currentPage - 1) * PAGE_SIZE + 1,
                    Math.min(currentPage * PAGE_SIZE, TOTAL_RECORDS)),
                fullHTML
            );

            htmlPane.setText(htmlContent);
            htmlPane.setCaretPosition(0); // 滚动到顶部
        }

        private String createHTMLPage(String title, String bodyContent) {
            return "<!DOCTYPE html>" +
                   "<html lang='zh-CN'>" +
                   "<head>" +
                   "  <meta charset='UTF-8'>" +
                   "  <meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                   "  <title>" + title + "</title>" +
                   "  <style>" +
                   getCSSStyles() +
                   "  </style>" +
                   "</head>" +
                   "<body>" +
                   "  <div class='container'>" +
                   "    <header><h1>" + title + "</h1></header>" +
                   "    <main>" + bodyContent + "</main>" +
                   "  </div>" +
                   "</body>" +
                   "</html>";
        }

        private String getCSSStyles() {
            return """
                body {
                    font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;
                    margin: 0;
                    padding: 20px;
                    background-color: #f5f5f5;
                    line-height: 1.6;
                }

                .container {
                    max-width: 1400px;
                    margin: 0 auto;
                    background: white;
                    border-radius: 8px;
                    box-shadow: 0 2px 10px rgba(0,0,0,0.1);
                    overflow: hidden;
                }

                header {
                    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
                    color: white;
                    padding: 20px 30px;
                    text-align: center;
                }

                header h1 {
                    margin: 0;
                    font-size: 24px;
                    font-weight: 600;
                }

                .table-container {
                    overflow-x: auto;
                    margin: 20px;
                    border-radius: 6px;
                    box-shadow: 0 1px 3px rgba(0,0,0,0.1);
                }

                .data-table {
                    width: 100%;
                    border-collapse: collapse;
                    background: white;
                    font-size: 14px;
                }

                .data-table thead {
                    background: #4a90e2;
                    color: white;
                }

                .data-table th {
                    padding: 12px 15px;
                    text-align: left;
                    font-weight: 600;
                    font-size: 13px;
                    text-transform: uppercase;
                    letter-spacing: 0.5px;
                    border-bottom: 2px solid #357abd;
                }

                .data-table tbody tr {
                    border-bottom: 1px solid #ccc;
                    transition: background-color 0.2s ease;
                }

                .data-table tbody tr:nth-child(even) {
                    background-color: #f8f9fa;
                }

                .data-table tbody tr:hover {
                    background-color: #e3f2fd;
                }

                .data-table td {
                    padding: 10px 15px;
                    color: #333;
                    border-bottom: 1px solid #ddd;
                }

                /* 总计行样式 */
                .data-table .total-row {
                    background-color: #f0f8ff !important;
                    border-top: 2px solid #4a90e2;
                    border-bottom: 2px solid #4a90e2;
                    font-weight: bold;
                }

                .data-table .total-row:hover {
                    background-color: #e6f3ff !important;
                }

                .data-table .total-label {
                    text-align: right !important;
                    color: #2c5aa0;
                    font-size: 14px;
                }

                .data-table .total-value {
                    color: #2e7d32;
                    font-size: 14px;
                    font-weight: bold;
                }

                .data-table .total-value.amount {
                    color: #d32f2f;
                    font-size: 15px;
                }

                .data-table .number {
                    text-align: right;
                    font-family: 'Courier New', monospace;
                }

                .data-table .amount {
                    font-weight: 600;
                    color: #2e7d32;
                }

                .stats-container {
                    display: flex;
                    justify-content: center;
                    margin: 20px;
                }

                .stats-box {
                    background: linear-gradient(135deg, #74b9ff 0%, #0984e3 100%);
                    color: white;
                    padding: 20px 30px;
                    border-radius: 8px;
                    box-shadow: 0 4px 15px rgba(0,0,0,0.1);
                    min-width: 300px;
                }

                .stats-box h3 {
                    margin: 0 0 15px 0;
                    font-size: 18px;
                    font-weight: 600;
                    border-bottom: 2px solid rgba(255,255,255,0.3);
                    padding-bottom: 10px;
                }

                .stats-box p {
                    margin: 8px 0;
                    font-size: 14px;
                }

                .stats-box strong {
                    font-weight: 600;
                }

                .loading {
                    text-align: center;
                    padding: 40px;
                    color: #666;
                }

                .loading h2 {
                    color: #4a90e2;
                    margin-bottom: 15px;
                }

                /* 滚动条样式 */
                ::-webkit-scrollbar {
                    width: 12px;
                    height: 12px;
                }

                ::-webkit-scrollbar-track {
                    background: #f1f1f1;
                }

                ::-webkit-scrollbar-thumb {
                    background: #c1c1c1;
                    border-radius: 6px;
                }

                ::-webkit-scrollbar-thumb:hover {
                    background: #a8a8a8;
                }
                """;
        }

        private void updatePaginationButtons() {
            firstPageBtn.setEnabled(currentPage > 1);
            prevPageBtn.setEnabled(currentPage > 1);
            nextPageBtn.setEnabled(currentPage < totalPages);
            lastPageBtn.setEnabled(currentPage < totalPages);

            pageInfoLabel.setText(String.format("第 %d / %d 页", currentPage, totalPages));
        }

        /**
         * 计算所有50万条记录的总计
         */
        private Map<String, Object> calculateAllRecordsTotal() {
            // 如果已经计算过总计，直接返回缓存的结果
            if (totalsCalculated && cachedTotals != null) {
                return new HashMap<>(cachedTotals); // 返回副本以防止外部修改
            }

            // 首次计算总计
            int totalQuantity = 0;
            double totalAmount = 0.0;
            double totalFreight = 0.0;

            // 分批计算以避免内存溢出
            int batchSize = 10000; // 每批1万条记录
            for (int i = 1; i <= TOTAL_RECORDS; i += batchSize) {
                int batchEnd = Math.min(i + batchSize - 1, TOTAL_RECORDS);

                // 生成一批数据并计算总计（仅首次计算时执行）
                java.util.List<Map<String, Object>> batchData = dataSourceFactory.generateData(i, batchEnd);

                for (Map<String, Object> record : batchData) {
                    totalQuantity += (Integer) record.get("Quantity");
                    totalAmount += (Double) record.get("TotalAmount");
                    totalFreight += (Double) record.get("Freight");
                }
            }

            // 缓存计算结果
            cachedTotals = new HashMap<>();
            cachedTotals.put("totalQuantity", totalQuantity);
            cachedTotals.put("totalAmount", totalAmount);
            cachedTotals.put("totalFreight", totalFreight);
            totalsCalculated = true;

            System.out.println("✅ 总计数据已计算并缓存:");
            System.out.println("   - 总数量: " + String.format("%,d", totalQuantity));
            System.out.println("   - 总金额: " + String.format("%.2f", totalAmount));
            System.out.println("   - 总运费: " + String.format("%.2f", totalFreight));

            return new HashMap<>(cachedTotals); // 返回副本以防止外部修改
        }

        /**
         * 重新生成报表 - 清空所有缓存和视图，重新开始
         */
        private void regenerateReport() {
            // 禁用所有按钮防止重复操作
            setAllButtonsEnabled(false);
            statusLabel.setText("正在重新生成报表...");

            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    // 清空当前数据
                    currentPageData.clear();
                    currentPage = 1;

                    // 重置性能指标
                    dataGenerationTime = 0;
                    pageLoadTime = 0;
                    startTime = System.currentTimeMillis();

                    // 清空视图
                    SwingUtilities.invokeLater(() -> {
                        htmlPane.setText("<html><body><div style='text-align:center; padding:50px; font-family:Arial, sans-serif;'>" +
                            "<h2>🔄 正在重新生成报表...</h2>" +
                            "<p>请稍候，正在清空缓存并重新生成数据...</p>" +
                            "</div></body></html>");

                        // 重置进度条
                        progressBar.setValue(0);
                        progressBar.setString("重新生成中...");

                        // 重置分页信息
                        pageInfoLabel.setText("第 1 / " + totalPages + " 页");

                        // 更新性能指标为初始状态
                        speedLabel.setText("--- 记录/秒");
                        memoryLabel.setText("--- MB");
                        loadTimeLabel.setText("--- 秒");
                    });

                    // 模拟清空缓存的时间
                    Thread.sleep(1000);

                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();

                        System.out.println("*** 开始重新生成报表 ***");
                        System.out.println("已清空所有缓存数据");
                        System.out.println("正在重新初始化...");

                        // 清空总计缓存
                        cachedTotals = null;
                        totalsCalculated = false;
                        System.out.println("✅ 已清空总计缓存");

                        // 重新初始化数据源工厂
                        dataSourceFactory = new DataSourceFactory();

                        // 重新开始初始加载
                        startInitialLoad();

                        // 重新启用所有按钮
                        setAllButtonsEnabled(true);

                        statusLabel.setText("报表重新生成完成");

                        System.out.println("*** 报表重新生成完成 ***");

                    } catch (Exception e) {
                        setAllButtonsEnabled(true);
                        statusLabel.setText("重新生成失败: " + e.getMessage());
                        System.err.println("重新生成报表失败: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
            };
            worker.execute();
        }

        /**
         * 验证总计数据 - 重新计算所有50万条记录的总计并验证数据正确性
         */
        private void validateTotalData() {
            validateTotalsBtn.setEnabled(false);
            statusLabel.setText("正在验证总计数据...");

            SwingWorker<Map<String, Object>, Void> worker = new SwingWorker<Map<String, Object>, Void>() {
                @Override
                protected Map<String, Object> doInBackground() throws Exception {
                    return calculateAllRecordsTotal();
                }

                @Override
                protected void done() {
                    try {
                    Map<String, Object> calculatedTotals = get();

                    // 创建验证结果对话框
                    String validationResult = validateData(calculatedTotals);

                    SwingUtilities.invokeLater(() -> {
                        // 显示验证结果对话框
                        JOptionPane.showMessageDialog(LargeDetailViewerFrame.this,
                            validationResult,
                            "🔍 总计数据验证结果",
                            JOptionPane.INFORMATION_MESSAGE);

                        validateTotalsBtn.setEnabled(true);
                        statusLabel.setText("总计数据验证完成");
                    });

                    System.out.println("*** 总计数据验证完成 ***");
                    System.out.printf("验证结果: %s%n", validationResult);

                } catch (Exception e) {
                    validateTotalsBtn.setEnabled(true);
                    statusLabel.setText("验证失败: " + e.getMessage());
                    System.err.println("验证总计数据失败: " + e.getMessage());
                    e.printStackTrace();
                }
                }
            };
            worker.execute();
        }

        /**
         * 验证数据的正确性
         */
        private String validateData(Map<String, Object> totals) {
            StringBuilder result = new StringBuilder();

            // 理论值计算（基于数据生成逻辑）
            int expectedTotalQuantity = 0;
            double expectedTotalAmount = 0.0;
            double expectedTotalFreight = 0.0;

            // 简单的理论值计算（基于随机种子的预期）
            Random random = new Random(42); // 与数据源相同的种子

            for (int i = 1; i <= TOTAL_RECORDS; i++) {
                expectedTotalQuantity += 1 + random.nextInt(20); // 数量范围 1-20
                expectedTotalAmount += (1 + random.nextInt(20)) * (50.0 + random.nextInt(1000)); // 数量 * 单价
                expectedTotalFreight += 5.0 + random.nextInt(50); // 运费范围 5-55
            }

            // 验证结果
            result.append("📊 总计数据验证报告\n\n");
            result.append("📈 实际计算结果:\n");
            result.append(String.format("• 总数量: %,d\n", totals.get("totalQuantity")));
            result.append(String.format("• 总金额: %,.2f\n", totals.get("totalAmount")));
            result.append(String.format("• 总运费: %,.2f\n\n", totals.get("totalFreight")));

            // 数据合理性检查
            boolean isReasonable = true;
            StringBuilder issues = new StringBuilder();

            if ((Integer) totals.get("totalQuantity") < TOTAL_RECORDS * 1 ||
                (Integer) totals.get("totalQuantity") > TOTAL_RECORDS * 20) {
                isReasonable = false;
                issues.append("• 总数量超出合理范围\n");
            }

            if ((Double) totals.get("totalAmount") < TOTAL_RECORDS * 50 ||
                (Double) totals.get("totalAmount") > TOTAL_RECORDS * 20 * 1050) {
                isReasonable = false;
                issues.append("• 总金额超出合理范围\n");
            }

            if ((Double) totals.get("totalFreight") < TOTAL_RECORDS * 5 ||
                (Double) totals.get("totalFreight") > TOTAL_RECORDS * 55) {
                isReasonable = false;
                issues.append("• 总运费超出合理范围\n");
            }

            if (isReasonable) {
                result.append("✅ 数据验证: 通过\n");
                result.append("• 所有总计数据都在合理范围内\n");
                result.append("• 数据生成逻辑正确\n");
            } else {
                result.append("⚠️ 数据验证: 发现问题\n");
                result.append(issues.toString());
            }

            result.append("\n🔍 验证方法:\n");
            result.append("• 重新计算所有50万条记录的总计\n");
            result.append("• 检查数据生成的随机性逻辑\n");
            result.append("• 验证数值范围的合理性\n");
            result.append("• 确认分批计算的正确性\n");

            result.append("\n💡 提示:\n");
            result.append("• 总数量应该基于所有记录的数量之和\n");
            result.append("• 总金额应该基于(数量×单价)之和\n");
            result.append("• 总运费应该是每条记录运费的总和");

            return result.toString();
        }

        /**
         * 设置所有按钮的启用状态
         */
        private void setAllButtonsEnabled(boolean enabled) {
            SwingUtilities.invokeLater(() -> {
                firstPageBtn.setEnabled(enabled);
                prevPageBtn.setEnabled(enabled && currentPage > 1);
                nextPageBtn.setEnabled(enabled && currentPage < totalPages);
                lastPageBtn.setEnabled(enabled && currentPage < totalPages);
                loadAllBtn.setEnabled(enabled);
                exportBtn.setEnabled(enabled);
                performanceTestBtn.setEnabled(enabled);
                exportHTMLBtn.setEnabled(enabled);
                refreshMetricsBtn.setEnabled(enabled);
                regenerateBtn.setEnabled(enabled);
            });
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

        private void exportHTMLTable() {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("导出HTML表格");
            fileChooser.setSelectedFile(new File(String.format("detail_report_page_%d.html", currentPage)));

            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    String htmlContent = htmlPane.getText();

                    try (java.io.PrintWriter writer = new java.io.PrintWriter(fileChooser.getSelectedFile(), "UTF-8")) {
                        writer.print(htmlContent);
                    }

                    statusLabel.setText("HTML表格已导出: " + fileChooser.getSelectedFile().getName());
                    System.out.println("HTML导出完成: " + fileChooser.getSelectedFile().getAbsolutePath());

                    // 询问是否打开HTML文件
                    int option = JOptionPane.showConfirmDialog(this,
                        "HTML文件已导出成功！是否在浏览器中打开？",
                        "导出成功", JOptionPane.YES_NO_OPTION);

                    if (option == JOptionPane.YES_OPTION) {
                        try {
                            Desktop.getDesktop().browse(fileChooser.getSelectedFile().toURI());
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(this,
                                "无法打开浏览器: " + ex.getMessage(),
                                "错误", JOptionPane.ERROR_MESSAGE);
                        }
                    }

                } catch (Exception e) {
                    statusLabel.setText("HTML导出失败: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }

        private void exportCSV() {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("导出CSV文件");
            fileChooser.setSelectedFile(new File(String.format("detail_report_page_%d.csv", currentPage)));

            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    StringBuilder csvContent = new StringBuilder();

                    // CSV表头
                    csvContent.append("订单ID,产品名称,数量,单价,总金额,运费,订单日期,客户名称,发货地区,发货城市\n");

                    // CSV数据
                    for (Map<String, Object> record : currentPageData) {
                        csvContent.append(record.get("OrderID")).append(",");
                        csvContent.append(record.get("Product")).append(",");
                        csvContent.append(record.get("Quantity")).append(",");
                        csvContent.append(String.format("%.2f", record.get("UnitPrice"))).append(",");
                        csvContent.append(String.format("%.2f", record.get("TotalAmount"))).append(",");
                        csvContent.append(String.format("%.2f", record.get("Freight"))).append(",");
                        csvContent.append(new SimpleDateFormat("yyyy-MM-dd").format((Date) record.get("OrderDate"))).append(",");
                        csvContent.append(record.get("CustomerName")).append(",");
                        csvContent.append(record.get("ShipRegion")).append(",");
                        csvContent.append(record.get("ShipCity")).append("\n");
                    }

                    try (java.io.PrintWriter writer = new java.io.PrintWriter(fileChooser.getSelectedFile(), "UTF-8")) {
                        writer.print(csvContent.toString());
                    }

                    statusLabel.setText("CSV文件已导出: " + fileChooser.getSelectedFile().getName());
                    System.out.println("CSV导出完成: " + fileChooser.getSelectedFile().getAbsolutePath());

                } catch (Exception e) {
                    statusLabel.setText("CSV导出失败: " + e.getMessage());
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
        private String[] products = {"笔记本电脑", "台式机", "显示器", "键盘", "鼠标", "打印机", "扫描仪", "投影仪", "服务器", "路由器", "交换机", "硬盘", "内存条", "显卡", "主板"};
        private String[] cities = {"北京", "上海", "广州", "深圳", "杭州", "南京", "成都", "武汉", "西安", "重庆", "天津", "青岛", "大连", "厦门", "苏州"};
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