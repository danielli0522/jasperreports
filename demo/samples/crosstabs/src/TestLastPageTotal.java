import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Map;
import java.util.HashMap;

/**
 * 测试最后一页总计功能
 */
public class TestLastPageTotal {
    public static void main(String[] args) {
        System.out.println("=== 测试最后一页总计功能 ===");

        // 模拟最后一页的数据
        SwingUtilities.invokeLater(() -> {
            // 创建一个简化版本的测试
            JFrame frame = new JFrame("测试最后一页总计");
            frame.setSize(800, 600);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            JEditorPane htmlPane = new JEditorPane();
            htmlPane.setEditable(false);
            htmlPane.setContentType("text/html");

            // 模拟最后一页的HTML内容（包含总计行）
            StringBuilder testHTML = new StringBuilder();
            testHTML.append("<div class='table-container'>");
            testHTML.append("<table class='data-table'>");
            testHTML.append("<thead><tr>");
            testHTML.append("<th>订单ID</th><th>产品名称</th><th>数量</th><th>总金额</th>");
            testHTML.append("</tr></thead>");
            testHTML.append("<tbody>");

            // 模拟最后一页的几条记录
            for (int i = 1; i <= 5; i++) {
                testHTML.append("<tr>");
                testHTML.append("<td>ORD-50000").append(i).append("</td>");
                testHTML.append("<td>产品-").append(i).append("</td>");
                testHTML.append("<td class='number'>").append(i * 2).append("</td>");
                testHTML.append("<td class='number amount'>").append(i * 100.0).append("</td>");
                testHTML.append("</tr>");
            }

            // 添加总计行
            testHTML.append("<tr class='total-row'>");
            testHTML.append("<td colspan='2' class='total-label'><strong>全部总计 (500,000 条记录)</strong></td>");
            testHTML.append("<td class='number total-value'><strong>5,251,147</strong></td>");
            testHTML.append("<td class='number total-value amount'><strong>2,889,157,882.00</strong></td>");
            testHTML.append("</tr>");

            testHTML.append("</tbody>");
            testHTML.append("</table>");
            testHTML.append("</div>");

            // 添加CSS样式
            String css = "<style>" +
                ".data-table { width: 100%; border-collapse: collapse; }" +
                ".data-table th, .data-table td { border: 1px solid #ddd; padding: 8px; text-align: left; }" +
                ".data-table th { background-color: #f2f2f2; font-weight: bold; }" +
                ".data-table .number { text-align: right; font-family: monospace; }" +
                ".data-table .amount { color: #2e7d32; font-weight: 600; }" +
                ".data-table .total-row { background-color: #f0f8ff !important; font-weight: bold; }" +
                ".data-table .total-label { text-align: right !important; color: #2c5aa0; }" +
                ".data-table .total-value { color: #2e7d32; font-weight: bold; }" +
                ".data-table .total-value.amount { color: #d32f2f; font-size: 15px; }" +
                "</style>";

            htmlPane.setText("<html><head>" + css + "</head><body>" + testHTML.toString() + "</body></html>");

            frame.add(new JScrollPane(htmlPane));

            JPanel buttonPanel = new JPanel();
            JButton testButton = new JButton("测试总计显示");
            buttonPanel.add(testButton);

            testButton.addActionListener(new ActionListener() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    JOptionPane.showMessageDialog(frame,
                        "总计行测试：\n" +
                        "✅ 总计行应该显示在表格底部\n" +
                        "✅ 背景色应该为浅蓝色\n" +
                        "✅ 字体应该加粗\n" +
                        "✅ 数值应该右对齐\n" +
                        "✅ 显示'全部总计 (500,000 条记录)'",
                        "测试结果", JOptionPane.INFORMATION_MESSAGE);
                }
            });

            frame.add(buttonPanel, "South");
            frame.setVisible(true);

            System.out.println("✅ 测试窗口已启动");
            System.out.println("✅ 总计行应该显示在表格底部，带有浅蓝色背景");
            System.out.println("✅ 总计内容：");
            System.out.println("   - 全部总计 (500,000 条记录)");
            System.out.println("   - 总数量: 5,251,147");
            System.out.println("   - 总金额: 2,889,157,882.00");
        });
    }
}