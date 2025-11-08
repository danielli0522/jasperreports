import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.*;

/**
 * 测试性能指标的简化版本
 */
public class TestPerformanceMetrics {
    private static final int TOTAL_RECORDS = 10000;  // 减少到1万条记录用于测试
    private static final int PAGE_SIZE = 20;

    public static void main(String[] args) {
        System.out.println("=== 测试性能指标显示 ===");
        System.out.println("数据规模: " + String.format("%,d", TOTAL_RECORDS) + " 条记录");
        System.out.println("分页大小: " + PAGE_SIZE + " 条记录/页");

        SwingUtilities.invokeLater(() -> {
            TestPerformanceFrame frame = new TestPerformanceFrame();
            frame.setVisible(true);
            frame.loadData();
        });
    }

    private static class TestPerformanceFrame extends JFrame {
        private JLabel statusLabel;
        private JLabel performanceLabel;
        private JEditorPane htmlPane;
        private JScrollPane scrollPane;

        // 性能监控变量
        private long startTime;
        private long firstScreenTime;
        private long allDataTime;
        private long dataGenTime;

        // 分页相关
        private int currentPage = 1;
        private int totalPages = (int) Math.ceil((double) TOTAL_RECORDS / PAGE_SIZE);
        private java.util.List<Map<String, Object>> data = new ArrayList<>();

        public TestPerformanceFrame() {
            super("性能指标测试");
            initializeUI();
        }

        private void initializeUI() {
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(900, 700);
            setLocationRelativeTo(null);

            JPanel mainPanel = new JPanel(new BorderLayout());
            mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

            // 性能指标面板 - 这是我们要测试的关键组件
            performanceLabel = new JLabel("⏱️ 性能指标: 计算中...", SwingConstants.CENTER);
            performanceLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
            performanceLabel.setForeground(new Color(0, 122, 204));
            performanceLabel.setBorder(new EmptyBorder(10, 10, 10, 10));
            performanceLabel.setBackground(new Color(240, 248, 255));
            performanceLabel.setOpaque(true);
            mainPanel.add(performanceLabel, BorderLayout.NORTH);

            // HTML内容面板
            htmlPane = new JEditorPane();
            htmlPane.setEditable(false);
            htmlPane.setContentType("text/html");
            htmlPane.setFont(new Font("SansSerif", Font.PLAIN, 12));
            mainPanel.add(new JScrollPane(htmlPane), BorderLayout.CENTER);

            // 状态面板
            JPanel statusPanel = new JPanel(new FlowLayout());
            statusLabel = new JLabel("准备就绪");
            statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            statusPanel.add(statusLabel);
            mainPanel.add(statusPanel, BorderLayout.SOUTH);

            add(mainPanel);
        }

        public void loadData() {
            startTime = System.currentTimeMillis();
            statusLabel.setText("正在生成数据...");

            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    // 生成数据
                    generateData();
                    dataGenTime = System.currentTimeMillis();
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        SwingUtilities.invokeLater(() -> {
                            statusLabel.setText("数据加载完成");
                            displayCurrentPage();
                            firstScreenTime = System.currentTimeMillis(); // 记录首屏渲染时间

                            // 更新性能指标（首屏渲染后）- 这是关键修复
                            updateStats();

                            System.out.println("*** 性能指标更新完成 ***");
                            System.out.printf("首屏渲染时间: %.2f 秒%n", (firstScreenTime - startTime) / 1000.0);
                        });
                    } catch (Exception e) {
                        statusLabel.setText("数据加载失败: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
            };
            worker.execute();
        }

        private void generateData() {
            String[] products = {"笔记本电脑", "台式机", "显示器", "键盘"};
            String[] customers = {"张三公司", "李四企业", "王五集团", "赵六科技"};
            String[] countries = {"中国", "美国", "日本", "德国"};

            Random random = new Random(42);

            for (int i = 1; i <= TOTAL_RECORDS; i++) {
                Map<String, Object> record = new HashMap<>();

                int quantity = 1 + random.nextInt(20);
                double unitPrice = 50.0 + random.nextInt(1000);
                double totalAmount = quantity * unitPrice;

                record.put("OrderID", "ORD-" + String.format("%06d", i));
                record.put("Product", products[random.nextInt(products.length)]);
                record.put("Quantity", quantity);
                record.put("UnitPrice", unitPrice);
                record.put("TotalAmount", totalAmount);
                record.put("CustomerName", customers[random.nextInt(customers.length)]);
                record.put("ShipCountry", countries[random.nextInt(countries.length)]);

                data.add(record);
            }
        }

        private void displayCurrentPage() {
            StringBuilder htmlBuilder = new StringBuilder();
            htmlBuilder.append("<html><head>")
                    .append("<style>")
                    .append("body { font-family: Arial, sans-serif; margin: 20px; }")
                    .append("table { width: 100%; border-collapse: collapse; }")
                    .append("th { background-color: #007bff; color: white; padding: 8px; text-align: left; }")
                    .append("td { padding: 6px; border-bottom: 1px solid #ddd; }")
                    .append("tr:nth-child(even) { background-color: #f2f2f2; }")
                    .append("</style></head><body>");

            htmlBuilder.append("<h2>测试报表</h2>");
            htmlBuilder.append("<p>这是性能指标测试页面，显示首屏渲染时间和其他指标。</p>");

            htmlBuilder.append("<table>")
                    .append("<tr><th>订单ID</th><th>产品</th><th>数量</th><th>总价</th><th>客户</th><th>国家</th></tr>");

            int startIndex = (currentPage - 1) * PAGE_SIZE;
            int endIndex = Math.min(startIndex + PAGE_SIZE, data.size());

            for (int i = startIndex; i < endIndex; i++) {
                Map<String, Object> record = data.get(i);
                htmlBuilder.append("<tr>")
                        .append("<td>").append(record.get("OrderID")).append("</td>")
                        .append("<td>").append(record.get("Product")).append("</td>")
                        .append("<td>").append(record.get("Quantity")).append("</td>")
                        .append("<td>").append(String.format("%.2f", record.get("TotalAmount"))).append("</td>")
                        .append("<td>").append(record.get("CustomerName")).append("</td>")
                        .append("<td>").append(record.get("ShipCountry")).append("</td>")
                        .append("</tr>");
            }

            htmlBuilder.append("</table>");
            htmlBuilder.append("<p>总记录数: ").append(String.format("%,d", TOTAL_RECORDS)).append("</p>");
            htmlBuilder.append("</body></html>");

            htmlPane.setText(htmlBuilder.toString());
            htmlPane.setCaretPosition(0);
        }

        private void updateStats() {
            long memoryUsed = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1024 / 1024;
            double speed = TOTAL_RECORDS * 1000.0 / (dataGenTime - startTime);

            // 首屏渲染时间
            double firstScreenSeconds = (firstScreenTime - startTime) / 1000.0;
            // 全部加载完成时间 (如果没有全部加载完成，使用当前时间)
            double totalSeconds = (allDataTime > 0) ? (allDataTime - startTime) / 1000.0 : firstScreenSeconds;

            String performanceText = String.format(
                "<html><b>⏱️ 性能指标:</b> 首屏渲染: %.2f秒 | 全部加载: %.2f秒 | 生成速度: %,.0f 记录/秒 | 内存使用: %d MB</html>",
                firstScreenSeconds, totalSeconds, speed, memoryUsed
            );

            performanceLabel.setText(performanceText);

            // 在控制台也输出性能指标
            System.out.println("*** 性能指标详情 ***");
            System.out.printf("首屏渲染时间: %.2f 秒%n", firstScreenSeconds);
            System.out.printf("全部加载时间: %.2f 秒%n", totalSeconds);
            System.out.printf("生成速度: %,.0f 记录/秒%n", speed);
            System.out.printf("内存使用: %d MB%n", memoryUsed);
            System.out.println("性能指标更新完成！");
        }
    }
}