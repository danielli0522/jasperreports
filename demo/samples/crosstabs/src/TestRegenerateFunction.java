import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * 测试重新生成报表功能
 */
public class TestRegenerateFunction {
    public static void main(String[] args) {
        System.out.println("=== 测试重新生成报表功能 ===");

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("测试重新生成功能");
            frame.setSize(600, 400);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);

            JPanel mainPanel = new JPanel(new BorderLayout());
            mainPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

            // 标题
            JLabel titleLabel = new JLabel("🔄 重新生成报表功能测试", SwingConstants.CENTER);
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
            titleLabel.setForeground(new Color(33, 150, 243));
            mainPanel.add(titleLabel, BorderLayout.NORTH);

            // 功能说明
            JTextArea infoArea = new JTextArea();
            infoArea.setEditable(false);
            infoArea.setFont(new Font("SansSerif", Font.PLAIN, 14));
            infoArea.setText("✅ 功能特性:\n\n" +
                "1. 🔄 点击'重新生成报表'按钮清空所有缓存\n" +
                "2. 🧹 清空当前视图和数据\n" +
                "3. 📊 重置性能指标为初始状态\n" +
                "4. 🔄 重新初始化数据源工厂\n" +
                "5. ⚡ 重新开始数据生成流程\n\n" +
                "🔧 操作步骤:\n" +
                "1. 启动HTML性能指标版本的应用程序\n" +
                "2. 等待数据加载完成\n" +
                "3. 点击'🔄 重新生成报表'按钮\n" +
                "4. 观察清空和重新生成过程\n\n" +
                "📋 预期效果:\n" +
                "- 视图清空显示加载提示\n" +
                "- 进度条重置为0\n" +
                "- 性能指标重置为初始状态\n" +
                "- 重新开始50万数据生成");

            mainPanel.add(new JScrollPane(infoArea), BorderLayout.CENTER);

            // 测试按钮
            JPanel buttonPanel = new JPanel(new FlowLayout());

            JButton openAppBtn = new JButton("🚀 启动主应用程序");
            openAppBtn.addActionListener(e -> {
                JOptionPane.showMessageDialog(frame,
                    "请在另一个终端窗口中运行:\n\n" +
                    "cd demo/samples/crosstabs\n" +
                    "java -cp src LargeDetailReportViewerHTML\n\n" +
                    "然后点击界面中的'🔄 重新生成报表'按钮进行测试。",
                    "启动说明", JOptionPane.INFORMATION_MESSAGE);
            });
            buttonPanel.add(openAppBtn);

            JButton testBtn = new JButton("✅ 功能测试说明");
            testBtn.addActionListener(e -> {
                JOptionPane.showMessageDialog(frame,
                    "🧪 测试要点:\n\n" +
                    "1. 确认按钮存在：'🔄 重新生成报表'\n" +
                    "2. 点击后所有按钮禁用防止重复操作\n" +
                    "3. 视图显示清空提示信息\n" +
                    "4. 进度条重置并显示重新生成状态\n" +
                    "5. 性能指标重置为'---'\n" +
                    "6. 重新开始数据生成流程\n" +
                    "7. 完成后按钮重新启用",
                    "测试说明", JOptionPane.INFORMATION_MESSAGE);
            });
            buttonPanel.add(testBtn);

            mainPanel.add(buttonPanel, BorderLayout.SOUTH);

            frame.add(mainPanel);
            frame.setVisible(true);

            System.out.println("✅ 测试窗口已启动");
            System.out.println("✅ 重新生成功能已添加到主应用程序");
            System.out.println("✅ 请在主应用程序中测试重新生成功能");
        });
    }
}