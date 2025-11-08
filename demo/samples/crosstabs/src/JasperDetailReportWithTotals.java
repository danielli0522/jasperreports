import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.view.JasperViewer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.util.*;
import java.util.List;
import javax.swing.SwingWorker;
import java.text.SimpleDateFormat;

/**
 * 使用真正的JasperReports引擎显示明细报表
 * 包含总计功能 - 由JasperReports内核处理
 */
public class JasperDetailReportWithTotals {

    private static final int TOTAL_RECORDS = 500_000;  // 50万条记录
    private static final String REPORT_FILE = "reports/DetailShippingReport.jrxml";

    public static void main(String[] args) {
        System.out.println("=== 启动JasperReports明细报表（带总计功能） ===");
        System.out.println("数据规模: " + String.format("%,d", TOTAL_RECORDS) + " 条记录");
        System.out.println("报表文件: " + REPORT_FILE);
        System.out.println("总计功能: 由JasperReports内核处理");

        SwingUtilities.invokeLater(() -> {
            JasperDetailViewerFrame viewer = new JasperDetailViewerFrame();
            viewer.setVisible(true);
            viewer.startReportGeneration();
        });
    }

    private static class JasperDetailViewerFrame extends JFrame {
        private JLabel statusLabel;
        private JProgressBar progressBar;
        private JButton generateBtn, viewBtn, exportBtn;
        private JEditorPane infoPane;
        private JasperPrint jasperPrint;

        public JasperDetailViewerFrame() {
            super("JasperReports明细报表 - 带总计功能");
            initializeUI();
        }

        private void initializeUI() {
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(1000, 700);
            setLocationRelativeTo(null);

            JPanel mainPanel = new JPanel(new BorderLayout());
            mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

            // 标题
            JLabel titleLabel = new JLabel("📊 JasperReports明细报表生成器", SwingConstants.CENTER);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
            titleLabel.setForeground(new Color(33, 150, 243));
            mainPanel.add(titleLabel, BorderLayout.NORTH);

            // 信息显示区域
            infoPane = new JEditorPane();
            infoPane.setEditable(false);
            infoPane.setContentType("text/html");
            infoPane.setFont(new Font("SansSerif", Font.PLAIN, 12));
            infoPane.setText(createInfoHTML());
            mainPanel.add(new JScrollPane(infoPane), BorderLayout.CENTER);

            // 控制面板
            JPanel controlPanel = new JPanel(new FlowLayout());

            generateBtn = new JButton("🔧 生成报表");
            generateBtn.addActionListener(e -> startReportGeneration());
            controlPanel.add(generateBtn);

            viewBtn = new JButton("👀 查看报表");
            viewBtn.addActionListener(e -> viewReport());
            viewBtn.setEnabled(false);
            controlPanel.add(viewBtn);

            exportBtn = new JButton("📄 导出PDF");
            exportBtn.addActionListener(e -> exportToPDF());
            exportBtn.setEnabled(false);
            controlPanel.add(exportBtn);

            statusLabel = new JLabel("准备就绪");
            controlPanel.add(statusLabel);

            progressBar = new JProgressBar(0, 100);
            progressBar.setStringPainted(true);
            progressBar.setString("报表生成进度");
            progressBar.setPreferredSize(new Dimension(200, 25));

            JPanel bottomPanel = new JPanel(new BorderLayout());
            bottomPanel.add(controlPanel, BorderLayout.NORTH);
            bottomPanel.add(progressBar, BorderLayout.SOUTH);
            bottomPanel.setBorder(new EmptyBorder(10, 0, 0, 0));

            mainPanel.add(bottomPanel, BorderLayout.SOUTH);
            add(mainPanel);
        }

        private String createInfoHTML() {
            return "<html><body style='font-family: Arial, sans-serif; padding: 20px;'>" +
                "<h2 style='color: #2c3e50; text-align: center;'>🎯 JasperReports总计功能解决方案</h2>" +

                "<div style='background-color: #ecf0f1; padding: 15px; border-radius: 5px; margin: 20px 0;'>" +
                "<h3 style='color: #34495e; margin-top: 0;'>✨ 核心优势</h3>" +
                "<ul style='line-height: 1.6;'>" +
                "<li><strong>原生JRXML总计</strong> - 在JRXML中定义变量，JasperReports引擎自动计算</li>" +
                "<li><strong>数据一致性</strong> - 避免重复计算导致的不一致问题</li>" +
                "<li><strong>性能优化</strong> - 引擎级别的优化，比手动计算更高效</li>" +
                "<li><strong>标准做法</strong> - 符合JasperReports最佳实践</li>" +
                "</ul>" +
                "</div>" +

                "<div style='background-color: #e8f5e8; padding: 15px; border-radius: 5px; margin: 20px 0;'>" +
                "<h3 style='color: #27ae60; margin-top: 0;'>🔧 技术实现</h3>" +
                "<ul style='line-height: 1.6;'>" +
                "<li><strong>变量定义:</strong> TotalQuantity, TotalAmountSum, TotalFreight</li>" +
                "<li><strong>计算类型:</strong> Sum（求和）, Count（计数）</li>" +
                "<li><strong>显示位置:</strong> Summary段 - 仅在最后一页显示</li>" +
                "<li><strong>样式设计:</strong> 浅蓝色背景，加粗字体，蓝色边框</li>" +
                "</ul>" +
                "</div>" +

                "<div style='background-color: #fff3cd; padding: 15px; border-radius: 5px; margin: 20px 0;'>" +
                "<h3 style='color: #856404; margin-top: 0;'>📋 操作步骤</h3>" +
                "<ol style='line-height: 1.6;'>" +
                "<li>点击 <strong>'🔧 生成报表'</strong> 开始编译和填充数据</li>" +
                "<li>系统将生成" + String.format("%,d", TOTAL_RECORDS) + "条记录并计算总计</li>" +
                "<li>完成后可点击 <strong>'👀 查看报表'</strong> 预览效果</li>" +
                "<li>总计信息将显示在报表的最后一页底部</li>" +
                "</ol>" +
                "</div>" +

                "<div style='text-align: center; margin-top: 30px; padding: 15px; background-color: #f8f9fa; border-radius: 5px;'>" +
                "<p style='color: #6c757d; margin: 0;'>📈 总计数据将由JasperReports引擎自动计算和显示</p>" +
                "<p style='color: #6c757d; margin: 0;'>🎯 确保数据准确性和一致性的最佳方案</p>" +
                "</div>" +

                "</body></html>";
        }

        public void startReportGeneration() {
            generateBtn.setEnabled(false);
            viewBtn.setEnabled(false);
            exportBtn.setEnabled(false);
            statusLabel.setText("正在生成报表...");

            SwingWorker<JasperPrint, String> worker = new SwingWorker<JasperPrint, String>() {
                @Override
                protected JasperPrint doInBackground() throws Exception {
                    publish("开始编译JRXML文件...");

                    // 编译JRXML
                    File reportFile = new File(REPORT_FILE);
                    if (!reportFile.exists()) {
                        throw new RuntimeException("找不到报表文件: " + REPORT_FILE);
                    }

                    JasperReport jasperReport = JasperCompileManager.compileReport(REPORT_FILE);
                    publish("JRXML编译完成");

                    publish("正在生成" + String.format("%,d", TOTAL_RECORDS) + "条记录...");

                    // 生成数据源
                    Collection<Map<String, ?>> data = generateTestData();
                    JRMapCollectionDataSource dataSource = new JRMapCollectionDataSource(data);

                    publish("正在填充报表数据...");

                    // 填充报表
                    Map<String, Object> parameters = new HashMap<>();
                    jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);

                    publish("报表生成完成！");
                    return jasperPrint;
                }

                @Override
                protected void process(List<String> chunks) {
                    String latestMessage = chunks.get(chunks.size() - 1);
                    statusLabel.setText(latestMessage);
                    infoPane.setText(infoPane.getText() + "<br><span style='color: green;'>✓ " + latestMessage + "</span>");
                }

                @Override
                protected void done() {
                    try {
                        jasperPrint = get();

                        SwingUtilities.invokeLater(() -> {
                            statusLabel.setText("报表生成完成 - 共" + jasperPrint.getPages().size() + "页");
                            viewBtn.setEnabled(true);
                            exportBtn.setEnabled(true);
                            generateBtn.setEnabled(true);

                            // 显示统计信息
                            String statsHTML = "<div style='background-color: #d4edda; padding: 10px; border-radius: 5px; margin: 10px 0;'>" +
                                "<h4 style='color: #155724; margin: 0;'>📊 生成统计</h4>" +
                                "<p style='margin: 5px 0; color: #155724;'>总页数: " + jasperPrint.getPages().size() + " 页</p>" +
                                "<p style='margin: 5px 0; color: #155724;'>记录数: " + String.format("%,d", TOTAL_RECORDS) + " 条</p>" +
                                "<p style='margin: 5px 0; color: #155724;'>总计功能: ✅ 已集成到最后一页</p>" +
                                "</div>";

                            infoPane.setText(infoPane.getText().replace("</body>", statsHTML + "</body>"));
                        });

                        System.out.println("*** JasperReports报表生成完成 ***");
                        System.out.println("总页数: " + jasperPrint.getPages().size());
                        System.out.println("记录数: " + String.format("%,d", TOTAL_RECORDS));
                        System.out.println("总计功能: 已集成到最后一页");

                    } catch (Exception e) {
                        SwingUtilities.invokeLater(() -> {
                            statusLabel.setText("生成失败: " + e.getMessage());
                            generateBtn.setEnabled(true);
                        });
                        System.err.println("生成报表失败: " + e.getMessage());
                        e.printStackTrace();
                    }
                }
            };

            worker.execute();
        }

        private Collection<Map<String, ?>> generateTestData() {
            List<Map<String, ?>> data = new ArrayList<>();
            Random random = new Random(42); // 固定种子确保数据一致性

            String[] products = {"笔记本电脑", "台式机", "显示器", "键盘", "鼠标", "打印机", "路由器", "交换机", "硬盘", "内存"};
            String[] customers = {"张三", "李四", "王五", "赵六", "钱七", "孙八", "周九", "吴十"};
            String[] countries = {"中国", "美国", "日本", "德国", "英国", "法国"};
            String[] regions = {"华北", "华东", "华南", "华西", "华中"};
            String[] cities = {"北京", "上海", "广州", "深圳", "成都", "杭州", "南京", "武汉"};

            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
            Date baseDate = new Date();

            for (int i = 1; i <= TOTAL_RECORDS; i++) {
                Map<String, Object> record = new HashMap<>();

                int quantity = 1 + random.nextInt(20);
                double unitPrice = 50.0 + random.nextInt(1000);
                double totalAmount = quantity * unitPrice;
                double freight = 5.0 + random.nextInt(50);

                // 生成订单日期（最近一年内）
                long daysOffset = (long) random.nextInt(365);
                Date orderDate = new Date(baseDate.getTime() - daysOffset * 24L * 60L * 60L * 1000L);

                // 发货日期比订单日期晚2-7天
                long shipOffset = 2 + random.nextInt(6);
                Date shipDate = new Date(orderDate.getTime() + shipOffset * 24L * 60L * 60L * 1000L);

                record.put("OrderID", "ORD-" + String.format("%06d", i));
                record.put("Product", products[random.nextInt(products.length)]);
                record.put("Quantity", quantity);
                record.put("UnitPrice", unitPrice);
                record.put("TotalAmount", totalAmount);
                record.put("Freight", freight);
                record.put("OrderDate", orderDate);
                record.put("ShipDate", shipDate);
                record.put("CustomerName", customers[random.nextInt(customers.length)]);
                record.put("ShipCountry", countries[random.nextInt(countries.length)]);
                record.put("ShipRegion", regions[random.nextInt(regions.length)]);
                record.put("ShipCity", cities[random.nextInt(cities.length)]);

                data.add(record);

                // 每生成10000条记录更新一次进度
                if (i % 10000 == 0) {
                    int progress = (int) (i * 100.0 / TOTAL_RECORDS);
                    final int currentProgress = progress;
                    final int currentRecordCount = i;
                    SwingUtilities.invokeLater(() -> {
                        progressBar.setValue(currentProgress);
                        progressBar.setString(currentProgress + "% (" + String.format("%,d", currentRecordCount) + " 条)");
                    });
                }
            }

            SwingUtilities.invokeLater(() -> {
                progressBar.setValue(100);
                progressBar.setString("完成 (" + String.format("%,d", TOTAL_RECORDS) + " 条)");
            });

            return data;
        }

        private void viewReport() {
            if (jasperPrint != null) {
                JasperViewer.viewReport(jasperPrint, false);
                System.out.println("*** 正在查看报表 ***");
                System.out.println("提示: 总计信息将显示在最后一页底部");
            }
        }

        private void exportToPDF() {
            if (jasperPrint != null) {
                try {
                    String fileName = "DetailReport_" + System.currentTimeMillis() + ".pdf";
                    JasperExportManager.exportReportToPdfFile(jasperPrint, fileName);

                    JOptionPane.showMessageDialog(this,
                        "PDF导出成功！\n文件名: " + fileName,
                        "导出成功",
                        JOptionPane.INFORMATION_MESSAGE);

                    System.out.println("*** PDF导出成功 ***");
                    System.out.println("文件名: " + fileName);

                } catch (Exception e) {
                    JOptionPane.showMessageDialog(this,
                        "导出PDF失败: " + e.getMessage(),
                        "导出失败",
                        JOptionPane.ERROR_MESSAGE);
                    System.err.println("导出PDF失败: " + e.getMessage());
                }
            }
        }
    }
}