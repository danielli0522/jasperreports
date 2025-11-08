import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.*;

/**
 * 简单HTML风格明细报表查看器
 * 展示明细报表的HTML格式展示
 */
public class SimpleHTMLReportViewer {
    private static final int TOTAL_RECORDS = 1000;  // 1000条记录
    private static final int PAGE_SIZE = 50;         // 每页50条记录

    public static void main(String[] args) {
        System.out.println("=== 启动简单HTML风格明细报表查看器 ===");
        System.out.println("数据规模: " + String.format("%,d", TOTAL_RECORDS) + " 条记录");
        System.out.println("分页大小: " + PAGE_SIZE + " 条记录/页");

        SwingUtilities.invokeLater(() -> {
            SimpleHTMLViewerFrame frame = new SimpleHTMLViewerFrame();
            frame.setVisible(true);
            frame.loadData();
        });
    }

    private static class SimpleHTMLViewerFrame extends JFrame {
        private JLabel statusLabel;
        private JEditorPane htmlPane;
        private JScrollPane scrollPane;
        private JButton firstPageBtn, prevPageBtn, nextPageBtn, lastPageBtn;
        private JLabel pageInfoLabel;

        // 分页相关
        private int currentPage = 1;
        private int totalPages = (int) Math.ceil((double) TOTAL_RECORDS / PAGE_SIZE);
        private java.util.List<Map<String, Object>> data = new ArrayList<>();

        public SimpleHTMLViewerFrame() {
            super("HTML风格明细报表查看器");
            initializeUI();
        }

        private void initializeUI() {
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(900, 700);
            setLocationRelativeTo(null);

            JPanel mainPanel = new JPanel(new BorderLayout());
            mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

            // 标题
            JLabel titleLabel = new JLabel("📊 HTML风格明细报表 - 订单详细记录", SwingConstants.CENTER);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
            titleLabel.setForeground(new Color(33, 150, 243));
            mainPanel.add(titleLabel, BorderLayout.NORTH);

            // HTML内容面板
            htmlPane = new JEditorPane();
            htmlPane.setEditable(false);
            htmlPane.setContentType("text/html");
            htmlPane.setFont(new Font("SansSerif", Font.PLAIN, 12));
            mainPanel.add(new JScrollPane(htmlPane), BorderLayout.CENTER);

            // 控制面板
            JPanel controlPanel = new JPanel(new FlowLayout());
            controlPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

            firstPageBtn = new JButton("⏮️ 首页");
            firstPageBtn.addActionListener(e -> goToFirstPage());
            controlPanel.add(firstPageBtn);

            prevPageBtn = new JButton("◀️ 上一页");
            prevPageBtn.addActionListener(e -> goToPrevPage());
            controlPanel.add(prevPageBtn);

            pageInfoLabel = new JLabel("第 1 / 20 页");
            pageInfoLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
            controlPanel.add(pageInfoLabel);

            nextPageBtn = new JButton("下一页 ▶️");
            nextPageBtn.addActionListener(e -> goToNextPage());
            controlPanel.add(nextPageBtn);

            lastPageBtn = new JButton("尾页 ⏭️");
            lastPageBtn.addActionListener(e -> goToLastPage());
            controlPanel.add(lastPageBtn);

            statusLabel = new JLabel("准备就绪", SwingConstants.CENTER);
            statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            controlPanel.add(statusLabel);

            mainPanel.add(controlPanel, BorderLayout.SOUTH);
            add(mainPanel);

            updateButtonStates();
        }

        private void loadData() {
            statusLabel.setText("正在生成数据...");

            SwingWorker<Void, Void> worker = new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    generateData();
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        statusLabel.setText("数据加载完成");
                        displayCurrentPage();
                        System.out.println("*** 数据生成完成 ***");
                        System.out.printf("总记录数: %,d%n", TOTAL_RECORDS);
                        System.out.printf("总页数: %d%n", totalPages);
                    } catch (Exception e) {
                        statusLabel.setText("数据加载失败: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
            };
            worker.execute();
        }

        private void generateData() {
            String[] products = {"笔记本电脑", "台式机", "显示器", "键盘", "鼠标", "打印机", "路由器", "交换机"};
            String[] customers = {"张三", "李四", "王五", "赵六", "钱七", "孙八", "周九", "吴十"};
            String[] countries = {"中国", "美国", "日本", "德国", "英国", "法国"};

            Random random = new Random(42); // 固定种子确保数据一致性

            for (int i = 1; i <= TOTAL_RECORDS; i++) {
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

                data.add(record);

                // 模拟加载延迟
                if (i % 100 == 0) {
                    try {
                        Thread.sleep(10);
                    } catch (InterruptedException e) {
                        break;
                    }
                }
            }
        }

        private void displayCurrentPage() {
            int startIndex = (currentPage - 1) * PAGE_SIZE;
            int endIndex = Math.min(startIndex + PAGE_SIZE, data.size());

            StringBuilder htmlBuilder = new StringBuilder();
            htmlBuilder.append("<html><head>")
                    .append("<style>")
                    .append("body { font-family: 'Segoe UI', Arial, sans-serif; margin: 20px; background-color: #f5f5f5; }")
                    .append(".container { max-width: 1200px; margin: 0 auto; background: white; border-radius: 8px; box-shadow: 0 2px 10px rgba(0,0,0,0.1); }")
                    .append(".header { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; padding: 20px; text-align: center; border-radius: 8px 8px 0 0; }")
                    .append(".header h1 { margin: 0; font-size: 24px; font-weight: 600; }")
                    .append(".stats { display: flex; justify-content: space-around; padding: 20px; background-color: #f8f9fa; border-bottom: 1px solid #e9ecef; }")
                    .append(".stat-item { text-align: center; }")
                    .append(".stat-number { font-size: 24px; font-weight: bold; color: #007bff; }")
                    .append(".stat-label { font-size: 12px; color: #6c757d; margin-top: 5px; }")
                    .append(".table-container { padding: 20px; }")
                    .append("table { width: 100%; border-collapse: collapse; font-size: 14px; }")
                    .append("th { background-color: #007bff; color: white; padding: 12px 8px; text-align: left; font-weight: 600; }")
                    .append("td { padding: 10px 8px; border-bottom: 1px solid #dee2e6; }")
                    .append("tr:nth-child(even) { background-color: #f8f9fa; }")
                    .append("tr:hover { background-color: #e3f2fd; }")
                    .append(".number { text-align: right; font-family: 'Courier New', monospace; }")
                    .append(".amount { font-weight: 600; color: #28a745; }")
                    .append(".footer { text-align: center; padding: 20px; background-color: #f8f9fa; border-radius: 0 0 8px 8px; color: #6c757d; }")
                    .append("</style></head><body>");

            // 容器开始
            htmlBuilder.append("<div class='container'>");

            // 头部
            htmlBuilder.append("<div class='header'>")
                    .append("<h1>📊 HTML风格明细报表</h1>")
                    .append("</div>");

            // 统计信息
            htmlBuilder.append("<div class='stats'>")
                    .append("<div class='stat-item'>")
                    .append("<div class='stat-number'>").append(String.format("%,d", TOTAL_RECORDS)).append("</div>")
                    .append("<div class='stat-label'>总记录数</div>")
                    .append("</div>")
                    .append("<div class='stat-item'>")
                    .append("<div class='stat-number'>").append(String.format("%,d", totalPages)).append("</div>")
                    .append("<div class='stat-label'>总页数</div>")
                    .append("</div>")
                    .append("<div class='stat-item'>")
                    .append("<div class='stat-number'>").append(String.format("%,d", endIndex - startIndex)).append("</div>")
                    .append("<div class='stat-label'>本页记录</div>")
                    .append("</div>")
                    .append("</div>");

            // 表格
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
                    .append("</tr></thead>")
                    .append("<tbody>");

            // 数据行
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
                        .append("</tr>");
            }

            // 如果是最后一页，添加总计行
            if (currentPage == totalPages) {
                calculateAndAddTotals(htmlBuilder);
            }

            htmlBuilder.append("</tbody></table>")
                    .append("</div>");

            // 页脚
            htmlBuilder.append("<div class='footer'>")
                    .append("<p>HTML风格明细报表 - 第 ").append(currentPage).append(" 页，共 ").append(totalPages).append(" 页</p>")
                    .append("<p>数据生成时间: ").append(new Date()).append("</p>")
                    .append("</div>");

            htmlBuilder.append("</div></body></html>");

            htmlPane.setText(htmlBuilder.toString());
            htmlPane.setCaretPosition(0); // 滚动到顶部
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
                    .append("<td></td>") // 单价不汇总
                    .append("<td class='number amount' style='color: #155724;'><strong>").append(String.format("%.2f", totalAmount)).append("</strong></td>")
                    .append("<td class='number' style='color: #155724;'><strong>").append(String.format("%.2f", totalFreight)).append("</strong></td>")
                    .append("<td colspan='2'></td>")
                    .append("</tr>");

            System.out.println("*** 总计计算完成 ***");
            System.out.printf("总数量: %,d%n", totalQuantity);
            System.out.printf("总金额: %.2f%n", totalAmount);
            System.out.printf("总运费: %.2f%n", totalFreight);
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

        private void updateButtonStates() {
            SwingUtilities.invokeLater(() -> {
                firstPageBtn.setEnabled(currentPage > 1);
                prevPageBtn.setEnabled(currentPage > 1);
                nextPageBtn.setEnabled(currentPage < totalPages);
                lastPageBtn.setEnabled(currentPage < totalPages);
                pageInfoLabel.setText("第 " + currentPage + " / " + totalPages + " 页");
            });
        }
    }
}