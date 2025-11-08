import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.*;

/**
 * 简化的JRXML总计功能演示
 * 展示如何在JRXML中定义总计变量
 */
public class SimpleJRXMLTotalDemo {

    public static void main(String[] args) {
        System.out.println("=== JRXML总计功能演示 ===");
        System.out.println("展示正确的JasperReports总计实现方式");

        SwingUtilities.invokeLater(() -> {
            SimpleJRXMLTotalDemoFrame frame = new SimpleJRXMLTotalDemoFrame();
            frame.setVisible(true);
        });
    }

    private static class SimpleJRXMLTotalDemoFrame extends JFrame {
        private JEditorPane contentPane;
        private JButton showJRXMLBtn, showConceptBtn;

        public SimpleJRXMLTotalDemoFrame() {
            super("JRXML总计功能演示");
            initializeUI();
        }

        private void initializeUI() {
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(900, 700);
            setLocationRelativeTo(null);

            JPanel mainPanel = new JPanel(new BorderLayout());
            mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

            // 标题
            JLabel titleLabel = new JLabel("🎯 JasperReports总计功能 - 标准实现方式", SwingConstants.CENTER);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
            titleLabel.setForeground(new Color(33, 150, 243));
            mainPanel.add(titleLabel, BorderLayout.NORTH);

            // 内容面板
            contentPane = new JEditorPane();
            contentPane.setEditable(false);
            contentPane.setContentType("text/html");
            contentPane.setFont(new Font("Monospaced", Font.PLAIN, 12));
            contentPane.setText(getInitialHTML());
            mainPanel.add(new JScrollPane(contentPane), BorderLayout.CENTER);

            // 按钮面板
            JPanel buttonPanel = new JPanel(new FlowLayout());

            showJRXMLBtn = new JButton("📋 查看JRXML代码");
            showJRXMLBtn.addActionListener(e -> showJRXMLCode());
            buttonPanel.add(showJRXMLBtn);

            showConceptBtn = new JButton("💡 查看概念说明");
            showConceptBtn.addActionListener(e -> showConceptExplanation());
            buttonPanel.add(showConceptBtn);

            JButton exitBtn = new JButton("退出");
            exitBtn.addActionListener(e -> System.exit(0));
            buttonPanel.add(exitBtn);

            mainPanel.add(buttonPanel, BorderLayout.SOUTH);
            add(mainPanel);
        }

        private String getInitialHTML() {
            return "<html><body style='font-family: Arial, sans-serif; padding: 20px; line-height: 1.6;'>" +
                "<h2 style='color: #2c3e50; text-align: center;'>🎯 JasperReports总计功能 - 标准实现方式</h2>" +

                "<div style='background-color: #e8f5e8; padding: 20px; border-radius: 8px; margin: 20px 0; border-left: 4px solid #27ae60;'>" +
                "<h3 style='color: #27ae60; margin-top: 0;'>✅ 核心优势</h3>" +
                "<ul>" +
                "<li><strong>原生JRXML支持</strong> - 在JRXML中直接定义变量，JasperReports引擎自动计算</li>" +
                "<li><strong>数据一致性保证</strong> - 避免Java代码重复计算导致的不一致问题</li>" +
                "<li><strong>性能最优</strong> - 引擎级别的优化，比手动计算更高效</li>" +
                "<li><strong>企业级标准</strong> - 符合JasperReports最佳实践</li>" +
                "</ul>" +
                "</div>" +

                "<div style='background-color: #fff3cd; padding: 20px; border-radius: 8px; margin: 20px 0; border-left: 4px solid #856404;'>" +
                "<h3 style='color: #856404; margin-top: 0;'>🔧 技术实现</h3>" +
                "<p><strong>在JRXML中定义变量：</strong></p>" +
                "<pre style='background-color: #f8f9fa; padding: 10px; border-radius: 4px; font-family: monospace;'>" +
                "&lt;variable name=&quot;TotalQuantity&quot; class=&quot;java.lang.Integer&quot; calculation=&quot;Sum&quot;&gt;\n" +
                "  &lt;expression&gt;&lt;![CDATA[$F{Quantity}]]&gt;&lt;/expression&gt;\n" +
                "&lt;/variable&gt;</pre>" +
                "<p><strong>在Summary段显示总计：</strong></p>" +
                "<pre style='background-color: #f8f9fa; padding: 10px; border-radius: 4px; font-family: monospace;'>" +
                "&lt;summary&gt;\n" +
                "  &lt;band height=&quot;30&quot;&gt;\n" +
                "    &lt;element kind=&quot;textField&quot; uuid=&quot;totalQty&quot; ...&gt;\n" +
                "      &lt;expression&gt;&lt;![CDATA[$V{TotalQuantity}]]&gt;&lt;/expression&gt;\n" +
                "    &lt;/element&gt;\n" +
                "  &lt;/band&gt;\n" +
                "&lt;/summary&gt;</pre>" +
                "</div>" +

                "<div style='text-align: center; margin: 30px 0; padding: 20px; background-color: #f8f9fa; border-radius: 8px;'>" +
                "<p style='color: #6c757d; margin: 0;'><strong>🎯 点击下方按钮查看详细实现</strong></p>" +
                "</div>" +
                "</body></html>";
        }

        private void showJRXMLCode() {
            String jxmlCode = getJRXMLCode();
            contentPane.setText(jxmlCode);
        }

        private String getJRXMLCode() {
            return "<html><body style='font-family: monospace; padding: 10px; background-color: #f8f9fa;'>" +
                "<pre style='white-space: pre-wrap; font-family: monospace; font-size: 12px;'>" +
                "<span style='color: #0066cc;'>&lt;?xml version=&quot;1.0&quot; encoding=&quot;UTF-8&quot;?&gt;</span>\n" +
                "<span style='color: #0066cc;'>&lt;jasperReport name=&quot;DetailShippingReport&quot; ...&gt;</span>\n" +
                "\n" +
                "<span style='color: #0066cc;'>&lt;!-- 字段定义 --&gt;</span>\n" +
                "<span style='color: #0066cc;'>&lt;field name=&quot;Quantity&quot; class=&quot;java.lang.Integer&quot;/&gt;</span>\n" +
                "<span style='color: #0066cc;'>&lt;field name=&quot;TotalAmount&quot; class=&quot;java.lang.Double&quot;/&gt;</span>\n" +
                "<span style='color: #0066cc;'>&lt;field name=&quot;Freight&quot; class=&quot;java.lang.Double&quot;/&gt;</span>\n" +
                "\n" +
                "<span style='color: #d35400; font-weight: bold;'>&lt;!-- 总计变量定义 --&gt;</span>\n" +
                "<span style='color: #d35400;'>&lt;variable name=&quot;TotalQuantity&quot; class=&quot;java.lang.Integer&quot; calculation=&quot;Sum&quot;&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp; &lt;expression&gt;&lt;![CDATA[$F{Quantity}]]&gt;&lt;/expression&gt;</span>\n" +
                "<span style='color: #d35400;'>&lt;/variable&gt;</span>\n" +
                "\n" +
                "<span style='color: #d35400;'>&lt;variable name=&quot;TotalAmountSum&quot; class=&quot;java.lang.Double&quot; calculation=&quot;Sum&quot;&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp; &lt;expression&gt;&lt;![CDATA[$F{TotalAmount}]]&gt;&lt;/expression&gt;</span>\n" +
                "<span style='color: #d35400;'>&lt;/variable&gt;</span>\n" +
                "\n" +
                "<span style='color: #d35400;'>&lt;variable name=&quot;TotalFreight&quot; class=&quot;java.lang.Double&quot; calculation=&quot;Sum&quot;&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp; &lt;expression&gt;&lt;![CDATA[$F{Freight}]]&gt;&lt;/expression&gt;</span>\n" +
                "<span style='color: #d35400;'>&lt;/variable&gt;</span>\n" +
                "\n" +
                "<span style='color: #d35400;'>&lt;variable name=&quot;TotalRecords&quot; class=&quot;java.lang.Integer&quot; calculation=&quot;Count&quot;&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp; &lt;expression&gt;&lt;![CDATA[$F{OrderID}]]&gt;&lt;/expression&gt;</span>\n" +
                "<span style='color: #d35400;'>&lt;/variable&gt;</span>\n" +
                "\n" +
                "<span style='color: #0066cc;'>&lt;detail&gt;</span>\n" +
                "<span style='color: #0066cc;'>&nbsp; &nbsp; &lt;!-- 数据行 --&gt;</span>\n" +
                "<span style='color: #0066cc;'>&lt;/detail&gt;</span>\n" +
                "\n" +
                "<span style='color: #0066cc;'>&lt;summary&gt;</span>\n" +
                "<span style='color: #0066cc;'>&nbsp; &nbsp; &lt;band height=&quot;30&quot;&gt;</span>\n" +
                "\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp; &lt;!-- 总计标题 --&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;element kind=&quot;staticText&quot; ...&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp; &nbsp; &nbsp; &lt;text&gt;&lt;![CDATA[全部总计 (]]&gt;&lt;/text&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;/element&gt;</span>\n" +
                "\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;element kind=&quot;textField&quot; ...&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp; &nbsp; &nbsp;&lt;expression&gt;&lt;![CDATA[$V{TotalRecords} + &quot; 条记录)]]&gt;&lt;/expression&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;/element&gt;</span>\n" +
                "\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;!-- 总数量 --&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;element kind=&quot;textField&quot; ...&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp; &nbsp; &nbsp;&lt;expression&gt;&lt;![CDATA[$V{TotalQuantity}]]&gt;&lt;/expression&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;/element&gt;</span>\n" +
                "\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;!-- 总金额 --&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;element kind=&quot;textField&quot; ...&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp; &nbsp; &nbsp;&lt;expression&gt;&lt;![CDATA[String.format(&quot;%.2f&quot;, $V{TotalAmountSum})]]&gt;&lt;/expression&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;/element&gt;</span>\n" +
                "\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;!-- 总运费 --&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;element kind=&quot;textField&quot; ...&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp; &nbsp; &nbsp;&lt;expression&gt;&lt;![CDATA[String.format(&quot;%.2f&quot;, $V{TotalFreight})]]&gt;&lt;/expression&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;/element&gt;</span>\n" +
                "\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;!-- 总计行边框 --&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;box&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp; &nbsp; &nbsp;&lt;pen lineWidth=&quot;1.0&quot; lineColor=&quot;#4A90E2&quot;/&gt;</span>\n" +
                "<span style='color: #d35400;'>&nbsp; &nbsp;&lt;/box&gt;</span>\n" +
                "\n" +
                "<span style='color: #0066cc;'>&nbsp; &nbsp;&lt;/band&gt;</span>\n" +
                "<span style='color: #0066cc;'>&lt;/summary&gt;</span>\n" +
                "\n" +
                "<span style='color: #0066cc;'>&lt;/jasperReport&gt;</span>" +
                "</pre>" +
                "</body></html>";
        }

        private void showConceptExplanation() {
            contentPane.setText(getConceptHTML());
        }

        private String getConceptHTML() {
            return "<html><body style='font-family: Arial, sans-serif; padding: 20px; line-height: 1.6;'>" +
                "<h2 style='color: #2c3e50;'>💡 JasperReports总计功能核心概念</h2>" +

                "<div style='background-color: #e8f5e8; padding: 20px; border-radius: 8px; margin: 20px 0;'>" +
                "<h3 style='color: #27ae60; margin-top: 0;'>🎯 为什么使用JRXML定义总计？</h3>" +
                "<ol>" +
                "<li><strong>数据一致性</strong>：由JasperReports引擎统一处理，避免Java代码重复计算</li>" +
                "<li><strong>性能优化</strong>：引擎级别的缓存和优化机制</li>" +
                "<li><strong>标准化</strong>：符合JasperReports设计和最佳实践</li>" +
                "<li><strong>可维护性</strong>：业务逻辑集中在模板文件中</li>" +
                "</ol>" +
                "</div>" +

                "<div style='background-color: #fff3cd; padding: 20px; border-radius: 8px; margin: 20px 0;'>" +
                "<h3 style='color: #856404; margin-top: 0;'>⚙️ 关键技术点</h3>" +
                "<p><strong>1. 变量定义</strong>：</p>" +
                "<ul>" +
                "<li><code>calculation=&quot;Sum&quot;</code> - 求和计算</li>" +
                "<li><code>calculation=&quot;Count&quot;</code> - 计数计算</li>" +
                "<li><code>class=&quot;java.lang.Integer&quot;</code> - 数据类型指定</li>" +
                "</ul>" +

                "<p><strong>2. Summary段</strong>：</p>" +
                "<ul>" +
                "<li>仅在报表最后一页显示</li>" +
                "<li>适合显示总计、汇总信息</li>" +
                "<li>自动分页处理</li>" +
                "</ul>" +

                "<p><strong>3. 表达式语法</strong>：</p>" +
                "<ul>" +
                "<li><code>$F{FieldName}</code> - 引用字段值</li>" +
                "<li><code>$V{VariableName}</code> - 引用变量值</li>" +
                "<li>支持Java表达式和格式化函数</li>" +
                "</ul>" +
                "</div>" +

                "<div style='background-color: #d1ecf1; padding: 20px; border-radius: 8px; margin: 20px 0;'>" +
                "<h3 style='color: #0c5460; margin-top: 0;'>🚀 与Java实现对比</h3>" +
                "<table style='width: 100%; border-collapse: collapse;'>" +
                "<tr style='background-color: #e1f5fe;'>" +
                "<th style='padding: 10px; text-align: left; border: 1px solid #b3e5fc;'>对比项</th>" +
                "<th style='padding: 10px; text-align: left; border: 1px solid #b3e5fc;'>Java缓存版本</th>" +
                "<th style='padding: 10px; text-align: left; border: 1px solid #b3e5fc;'>JRXML版本</th>" +
                "</tr>" +
                "<tr>" +
                "<td style='padding: 10px; border: 1px solid #ddd;'>数据一致性</td>" +
                "<td style='padding: 10px; border: 1px solid #ddd; color: #27ae60;'>✅ 通过缓存实现</td>" +
                "<td style='padding: 10px; border: 1px solid #ddd; color: #27ae60;'>✅ 引擎级保证</td>" +
                "</tr>" +
                "<tr>" +
                "<td style='padding: 10px; border: 1px solid #ddd;'>性能表现</td>" +
                "<td style='padding: 10px; border: 1px solid #ddd; color: #f39c12;'>⚡ 较好</td>" +
                "<td style='padding: 10px; border: 1px solid #ddd; color: #27ae60;'>⚡⚡ 最优</td>" +
                "</tr>" +
                "<tr>" +
                "<td style='padding: 10px; border: 1px solid #ddd;'>代码复杂度</td>" +
                "<td style='padding: 10px; border: 1px solid #ddd; color: #e67e22;'>🔧 需要手动缓存</td>" +
                "<td style='padding: 10px; border: 1px solid #ddd; color: #27ae60;'>🎯 声明简单</td>" +
                "</tr>" +
                "<tr>" +
                "<td style='padding: 10px; border: 1px solid #ddd;'>维护成本</td>" +
                "<td style='padding: 10px; border: 1px solid #ddd; color: #e67e22;'>🔧 需要维护缓存逻辑</td>" +
                "<td style='padding: 10px; border: 1稿1px solid #ddd; color: #27ae60;'>✅ 仅维护模板</td>" +
                "</tr>" +
                "</table>" +
                "</div>" +

                "<div style='text-align: center; margin: 30px 0; padding: 20px; background-color: #f8f9fa; border-radius: 8px;'>" +
                "<p style='color: #6c757d; margin: 0;'><strong>🎯 推荐：使用JRXML版本作为企业级解决方案</strong></p>" +
                "</div>" +
                "</body></html>";
        }
    }
}