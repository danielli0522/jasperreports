import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.*;

/**
 * 简化的大数据HTML表格查看器
 * 50万条记录的HTML表格展示
 */
public class SimpleLargeHTMLViewer {

    private static final int TOTAL_RECORDS = 100_000_000; // 1亿条记录
    private static final int PAGE_SIZE = 20;            // 每页20条记录
    private static final int INITIAL_LOAD = 100;        // 初始加载100条

    public static void main(String[] args) {
        System.out.println("=== 启动大数据HTML表格查看器 ===");
        System.out.println("数据规模: " + String.format("%,d", TOTAL_RECORDS) + " 条记录");
        System.out.println("分页大小: " + PAGE_SIZE + " 条记录/页");

        SwingUtilities.invokeLater(() -> {
            SimpleLargeHTMLViewerFrame frame = new SimpleLargeHTMLViewerFrame();
            frame.setVisible(true);
            frame.startLoading();
        });
    }

    private static class SimpleLargeHTMLViewerFrame extends JFrame {
        private JLabel statusLabel;
        private JProgressBar progressBar;
        private JEditorPane htmlPane;
        private JButton firstPageBtn, prevPageBtn, nextPageBtn, lastPageBtn;
        private JButton regenerateBtn;
        private JButton jumpToPageBtn;
        private JTextField jumpToPageField;
        private JLabel statsLabel;
        private JLabel performanceLabel;

        // 分页相关
        private int currentPage = 1;
        private int totalPages = (int) Math.ceil((double) TOTAL_RECORDS / PAGE_SIZE);
        private java.util.List<Map<String, Object>> data = new ArrayList<>();

        // 性能监控
        private long startTime;
        private long firstScreenTime;
        private long allDataTime;
        private long dataGenTime;

        public SimpleLargeHTMLViewerFrame() {
            super("大数据HTML表格查看器 - 1亿条记录");
            initializeUI();
        }

        private void initializeUI() {
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(1400, 900);
            setLocationRelativeTo(null);

            JPanel mainPanel = new JPanel(new BorderLayout());
            mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

            // 标题
            JLabel titleLabel = new JLabel("📊 大数据HTML表格查看器 - 1亿条记录", SwingConstants.CENTER);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
            titleLabel.setForeground(new Color(33, 150, 243));
            mainPanel.add(titleLabel, BorderLayout.NORTH);

            // 性能监控面板
            performanceLabel = new JLabel("准备就绪", SwingConstants.CENTER);
            performanceLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
            performanceLabel.setOpaque(true);
            performanceLabel.setBackground(new Color(240, 255, 240));
            performanceLabel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
            mainPanel.add(performanceLabel, BorderLayout.NORTH);

            // HTML内容面板
            htmlPane = new JEditorPane();
            htmlPane.setEditable(false);
            htmlPane.setContentType("text/html");
            htmlPane.setFont(new Font("SansSerif", Font.PLAIN, 12));
            mainPanel.add(new JScrollPane(htmlPane), BorderLayout.CENTER);

            // 控制面板
            JPanel controlPanel = new JPanel(new FlowLayout());
            controlPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

            regenerateBtn = new JButton("🔄 重新生成");
            regenerateBtn.addActionListener(e -> regenerateData());
            controlPanel.add(regenerateBtn);

            firstPageBtn = new JButton("⏮️ 首页");
            firstPageBtn.addActionListener(e -> goToFirstPage());
            controlPanel.add(firstPageBtn);

            prevPageBtn = new JButton("◀️ 上一页");
            prevPageBtn.addActionListener(e -> goToPrevPage());
            controlPanel.add(prevPageBtn);

            nextPageBtn = new JButton("下一页 ▶️");
            nextPageBtn.addActionListener(e -> goToNextPage());
            controlPanel.add(nextPageBtn);

            lastPageBtn = new JButton("尾页 ⏭️");
            lastPageBtn.addActionListener(e -> goToLastPage());
            controlPanel.add(lastPageBtn);

            // 跳转页面功能
            JPanel jumpPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
            jumpPanel.add(new JLabel("跳转到:"));
            jumpToPageField = new JTextField(4);
            jumpToPageField.setFont(new Font("SansSerif", Font.PLAIN, 12));
            jumpPanel.add(jumpToPageField);
            jumpToPageBtn = new JButton("确定");
            jumpToPageBtn.addActionListener(e -> jumpToPage());
            jumpPanel.add(jumpToPageBtn);
            controlPanel.add(jumpPanel);

            statusLabel = new JLabel("准备就绪", SwingConstants.CENTER);
            statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            controlPanel.add(statusLabel);

            // 进度条
            progressBar = new JProgressBar(0, 100);
            progressBar.setStringPainted(true);
            progressBar.setString("准备中...");
            progressBar.setPreferredSize(new Dimension(300, 25));

            JPanel bottomPanel = new JPanel(new BorderLayout());
            bottomPanel.add(controlPanel, BorderLayout.NORTH);
            bottomPanel.add(progressBar, BorderLayout.CENTER);
            bottomPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

            mainPanel.add(bottomPanel, BorderLayout.SOUTH);
            add(mainPanel);

            updateButtonStates();
        }

        public void startLoading() {
            startTime = System.currentTimeMillis();
            loadInitialData();
        }

        private void loadInitialData() {
            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("正在生成初始数据...");
                        progressBar.setString("生成数据中...");
                    });

                    // 生成初始数据
                    generateData(INITIAL_LOAD);
                    dataGenTime = System.currentTimeMillis();

                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        SwingUtilities.invokeLater(() -> {
                            statusLabel.setText("初始数据加载完成");
                            displayCurrentPage();
                            firstScreenTime = System.currentTimeMillis(); // 记录首屏渲染时间

                            // 更新性能指标（首屏渲染后）
                            updateStats();

                            // 后台生成剩余数据
                            generateRemainingData();
                        });
                    } catch (Exception e) {
                        statusLabel.setText("数据加载失败: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
            };
            worker.execute();
        }

        private void generateData(int count) {
            String[] products = {"笔记本电脑", "台式机", "显示器", "键盘", "鼠标", "打印机", "路由器", "交换机", "硬盘", "内存"};
            String[] customers = {"张三公司", "李四企业", "王五集团", "赵六科技", "钱七电子", "孙八贸易", "周九实业", "吴十控股"};
            String[] countries = {"中国", "美国", "日本", "德国", "英国", "法国", "韩国", "新加坡"};
            String[] regions = {"华北", "华东", "华南", "华西", "华中", "东北", "西北", "西南"};
            String[] cities = {"北京", "上海", "广州", "深圳", "成都", "杭州", "南京", "武汉", "西安", "重庆"};

            Random random = new Random(42); // 固定种子确保数据一致性

            for (int i = 1; i <= count; i++) {
                Map<String, Object> record = new HashMap<>();

                int quantity = 1 + random.nextInt(20);
                double unitPrice = 50.0 + random.nextInt(1000);
                double totalAmount = quantity * unitPrice;
                double freight = 5.0 + random.nextInt(50);

                record.put("OrderID", "ORD-" + String.format("%06d", i));
                record.put("Product", products[random.nextInt(products.length)]);
                record.put("Quantity", quantity);
                record.put("UnitPrice", unitPrice);
                record.put("TotalAmount", totalAmount);
                record.put("Freight", freight);
                record.put("CustomerName", customers[random.nextInt(customers.length)]);
                record.put("ShipCountry", countries[random.nextInt(countries.length)]);
                record.put("ShipRegion", regions[random.nextInt(regions.length)]);
                record.put("ShipCity", cities[random.nextInt(cities.length)]);

                // 生成日期信息
                int year = 2023 + random.nextInt(2);
                int month = 1 + random.nextInt(12);
                int day = 1 + random.nextInt(28);

                Date orderDate = new Date(year - 1900, month - 1, day);
                Date shipDate = new Date(orderDate.getTime() + (2 + random.nextInt(7)) * 86400000L);

                record.put("OrderDate", orderDate);
                record.put("ShipDate", shipDate);

                data.add(record);
            }
        }

        private void generateRemainingData() {
            new Thread(() -> {
                try {
                    int currentCount = data.size();

                    while (currentCount < TOTAL_RECORDS) {
                        int batchSize = Math.min(10000, TOTAL_RECORDS - currentCount);

                        final int progress = currentCount;
                        SwingUtilities.invokeLater(() -> {
                            statusLabel.setText("后台生成数据中... " + String.format("%,d", progress) + "/" + String.format("%,d", TOTAL_RECORDS));
                            progressBar.setValue((int)(progress * 100.0 / TOTAL_RECORDS));
                        });

                        generateData(batchSize);
                        currentCount = data.size();

                        Thread.sleep(100); // 避免CPU占用过高
                    }

                    allDataTime = System.currentTimeMillis(); // 记录全部加载完成时间
                    long totalTime = allDataTime - startTime;
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("所有数据生成完成 - " + String.format("%.2f", totalTime / 1000.0) + "秒");
                        progressBar.setValue(100);
                        progressBar.setString("完成 (" + String.format("%,d", TOTAL_RECORDS) + " 条)");

                        updateStats();
                    });

                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("后台数据生成失败: " + e.getMessage());
                    });
                }
            }).start();
        }

        private void updateStats() {
            long memoryUsed = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1024 / 1024;

            // 首屏渲染时间
            double firstScreenSeconds = (firstScreenTime - startTime) / 1000.0;

            // 全部加载完成时间 - 如果还没有全部加载完成，使用当前时间
            long currentTime = System.currentTimeMillis();
            double totalSeconds = (allDataTime > 0) ? (allDataTime - startTime) / 1000.0 : (currentTime - startTime) / 1000.0;

            // 生成速度计算 - 基于当前已生成的数据量
            int currentDataSize = data.size();
            double speed = (currentDataSize > 0 && (dataGenTime - startTime) > 0) ?
                currentDataSize * 1000.0 / (dataGenTime - startTime) : 0.0;

            String performanceText = String.format(
                "<html><b>⏱️ 性能指标:</b> 首屏渲染: %.2f秒 | 全部加载: %.2f秒 | 生成速度: %,.0f 记录/秒 | 内存使用: %d MB</html>",
                firstScreenSeconds, totalSeconds, speed, memoryUsed
            );
            performanceLabel.setText(performanceText);

            // 在控制台输出性能指标用于调试
            System.out.println("*** 性能指标更新 ***");
            System.out.printf("首屏渲染: %.2f秒%n", firstScreenSeconds);
            System.out.printf("全部加载: %.2f秒%n", totalSeconds);
            System.out.printf("生成速度: %,.0f 记录/秒 (当前数据: %d条)%n", speed, currentDataSize);
            System.out.printf("内存使用: %d MB%n", memoryUsed);
        }

        private void displayCurrentPage() {
            int startIndex = (currentPage - 1) * PAGE_SIZE;
            int endIndex = Math.min(startIndex + PAGE_SIZE, data.size());

            StringBuilder htmlBuilder = new StringBuilder();
            htmlBuilder.append("<html><head>")
                    .append("<style>")
                    .append("body { font-family: 'Segoe UI', Arial, sans-serif; margin: 20px; background-color: #f5f5f5; }")
                    .append(".container { max-width: 1400px; margin: 0 auto; background: white; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }")
                    .append(".header { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; padding: 20px; text-align: center; border-radius: 8px 8px 0 0; }")
                    .append(".header h1 { margin: 0; font-size: 24px; font-weight: 600; }")
                    .append(".stats { display: flex; justify-content: space-around; padding: 20px; background-color: #f8f9fa; border-bottom: 1px solid #e9ecef; }")
                    .append(".stat-item { text-align: center; }")
                    .append(".stat-number { font-size: 24px; font-weight: bold; color: #007bff; }")
                    .append(".stat-label { font-size: 12px; color: #6c757d; margin-top: 5px; }")
                    .append(".table-container { padding: 20px; overflow-x: auto; }")
                    .append("table { width: 100%; border-collapse: collapse; font-size: 12px; min-width: 1200px; }")
                    .append("th { background-color: #007bff; color: white; padding: 12px 8px; text-align: left; font-weight: 600; white-space: nowrap; }")
                    .append("td { padding: 10px 8px; border-bottom: 1px solid #dee2e6; white-space: nowrap; }")
                    .append("tr:nth-child(even) { background-color: #f8f9fa; }")
                    .append("tr:hover { background-color: #e3f2fd; }")
                    .append(".number { text-align: right; font-family: 'Courier New', monospace; }")
                    .append(".amount { font-weight: 600; color: #28a745; }")
                    .append(".date { text-align: center; font-family: 'Courier New', monospace; }")
                    .append(".footer { text-align: center; padding: 20px; background-color: #f8f9fa; border-radius: 0 0 8px 8px; color: #6c757d; }")
                    .append("</style></head><body>");

            htmlBuilder.append("<div class='container'>");

            htmlBuilder.append("<div class='table-container'>")
                    .append("<table>")
                    .append("<thead><tr>")
                    .append("<th>订单ID</th>")
                    .append("<th>产品名称</th>")
                    .append("<th>数量</th>")
                    .append("<th>单价</th>")
                    .append("<th>总金额</th>")
                    .append("<th>运费</th>")
                    .append("<th>客户名称</th>")
                    .append("<th>国家</th>")
                    .append("<th>区域</th>")
                    .append("<th>城市</th>")
                    .append("<th>订单日期</th>")
                    .append("<th>发货日期</th>")
                    .append("</tr></thead>")
                    .append("<tbody>");

            for (int i = startIndex; i < endIndex; i++) {
                Map<String, Object> record = data.get(i);
                htmlBuilder.append("<tr>")
                        .append("<td>").append(record.get("OrderID")).append("</td>")
                        .append("<td>").append(record.get("Product")).append("</td>")
                        .append("<td class='number'>").append(record.get("Quantity")).append("</td>")
                        .append("<td class='number'>").append(String.format("%.2f", record.get("UnitPrice"))).append("</td>")
                        .append("<td class='number amount'>").append(String.format("%.2f", record.get("TotalAmount"))).append("</td>")
                        .append("<td class='number'>").append(String.format("%.2f", record.get("Freight"))).append("</td>")
                        .append("<td>").append(record.get("CustomerName")).append("</td>")
                        .append("<td>").append(record.get("ShipCountry")).append("</td>")
                        .append("<td>").append(record.get("ShipRegion")).append("</td>")
                        .append("<td>").append(record.get("ShipCity")).append("</td>")
                        .append("<td class='date'>").append(new java.text.SimpleDateFormat("yyyy-MM-dd").format((Date)record.get("OrderDate"))).append("</td>")
                        .append("<td class='date'>").append(new java.text.SimpleDateFormat("yyyy-MM-dd").format((Date)record.get("ShipDate"))).append("</td>")
                        .append("</tr>");
            }

            // 如果是最后一页且数据已全部生成，添加总计行
            if (currentPage == totalPages && data.size() == TOTAL_RECORDS) {
                calculateAndAddTotals(htmlBuilder);
            }

            htmlBuilder.append("</tbody></table>")
                    .append("</div>");

            htmlBuilder.append("<div class='footer'>")
                    .append("<p>大数据HTML表格查看器 - 第 ").append(currentPage).append(" 页，共 ").append(totalPages).append(" 页</p>")
                    .append("<p>数据生成时间: ").append(new Date()).append("</p>")
                    .append("</div>");

            htmlBuilder.append("</div></body></html>");

            htmlPane.setText(htmlBuilder.toString());
            htmlPane.setCaretPosition(0);
        }

        private void calculateAndAddTotals(StringBuilder htmlBuilder) {
            int totalQuantity = 0;
            double totalAmount = 0.0;
            double totalFreight = 0.0;

            for (Map<String, Object> record : data) {
                totalQuantity += (Integer) record.get("Quantity");
                totalAmount += (Double) record.get("TotalAmount");
                totalFreight += (Double) record.get("Freight");
            }

            htmlBuilder.append("<tr style='background-color: #f0f8ff; font-weight: bold; border-top: 2px solid #007bff;'>")
                    .append("<td colspan='2' style='text-align: right; color: #0056b3;'><strong>全部总计：</strong></td>")
                    .append("<td class='number' style='color: #0056b3;'><strong>").append(totalQuantity).append("</strong></td>")
                    .append("<td></td>")
                    .append("<td class='number amount' style='color: #155724;'><strong>").append(String.format("%.2f", totalAmount)).append("</strong></td>")
                    .append("<td class='number' style='color: #155724;'><strong>").append(String.format("%.2f", totalFreight)).append("</strong></td>")
                    .append("<td colspan='5'></td>")
                    .append("</tr>");

            System.out.println("*** 总计计算完成 ***");
            System.out.printf("总数量: %,d%n", totalQuantity);
            System.out.printf("总金额: %.2f%n", totalAmount);
            System.out.printf("总运费: %.2f%n", totalFreight);
        }

        private void regenerateData() {
            data.clear();
            currentPage = 1;
            statusLabel.setText("重新生成中...");
            progressBar.setValue(0);
            progressBar.setString("重新生成数据...");
            updateButtonStates();
            startLoading();
        }

        private void goToFirstPage() {
            currentPage = 1;
            displayCurrentPage();
            updateButtonStates();
        }

        private void goToPrevPage() {
            if (currentPage > 1) {
                currentPage--;
                displayCurrentPage();
                updateButtonStates();
            }
        }

        private void goToNextPage() {
            if (currentPage < totalPages) {
                currentPage++;
                displayCurrentPage();
                updateButtonStates();
            }
        }

        private void goToLastPage() {
            currentPage = totalPages;
            displayCurrentPage();
            updateButtonStates();
        }

        private void jumpToPage() {
            try {
                String pageText = jumpToPageField.getText().trim();
                if (pageText.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "请输入页码", "提示", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }

                int targetPage = Integer.parseInt(pageText);
                if (targetPage < 1 || targetPage > totalPages) {
                    JOptionPane.showMessageDialog(this,
                        "页码超出范围，请输入1到" + totalPages + "之间的数字",
                        "错误", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                currentPage = targetPage;
                displayCurrentPage();
                updateButtonStates();
                jumpToPageField.setText("");

            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "请输入有效的数字", "错误", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void updateButtonStates() {
            SwingUtilities.invokeLater(() -> {
                firstPageBtn.setEnabled(currentPage > 1);
                prevPageBtn.setEnabled(currentPage > 1);
                nextPageBtn.setEnabled(currentPage < totalPages);
                lastPageBtn.setEnabled(currentPage < totalPages);
            });
        }
    }
}