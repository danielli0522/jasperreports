import javax.swing.*;
import java.util.*;

/**
 * 测试总计数据一致性问题
 */
public class TestTotalConsistency {
    public static void main(String[] args) {
        System.out.println("=== 测试总计数据一致性 ===");

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("总计数据一致性测试");
            frame.setSize(600, 400);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLocationRelativeTo(null);

            JPanel panel = new JPanel();
            panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

            JTextArea textArea = new JTextArea();
            textArea.setEditable(false);
            textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
            textArea.setText("测试说明：\n\n" +
                "这个测试将验证多次调用计算总计方法是否会得到相同结果。\n\n" +
                "点击'开始测试'按钮进行测试。\n");

            JButton testBtn = new JButton("开始测试");
            testBtn.addActionListener(e -> {
                textArea.setText("正在测试总计数据一致性...\n\n");

                // 模拟数据源工厂
                DataSourceFactory factory = new DataSourceFactory();

                // 多次计算总计
                Map<String, Object> total1 = calculateAllRecordsTotal(factory);
                Map<String, Object> total2 = calculateAllRecordsTotal(factory);
                Map<String, Object> total3 = calculateAllRecordsTotal(factory);

                // 比较结果
                StringBuilder result = new StringBuilder();
                result.append("总计数据一致性测试结果：\n\n");
                result.append("第1次计算结果：\n");
                result.append(String.format("  总数量: %,d\n", total1.get("totalQuantity")));
                result.append(String.format("  总金额: %.2f\n", total1.get("totalAmount")));
                result.append(String.format("  总运费: %.2f\n\n", total1.get("totalFreight")));

                result.append("第2次计算结果：\n");
                result.append(String.format("  总数量: %,d\n", total2.get("totalQuantity")));
                result.append(String.format("  总金额: %.2f\n", total2.get("totalAmount")));
                result.append(String.format("  总运费: %.2f\n\n", total2.get("totalFreight")));

                result.append("第3次计算结果：\n");
                result.append(String.format("  总数量: %,d\n", total3.get("totalQuantity")));
                result.append(String.format("  总金额: %.2f\n", total3.get("totalAmount")));
                result.append(String.format("  总运费: %.2f\n\n", total3.get("totalFreight")));

                // 检查一致性
                boolean consistent = true;
                if (!total1.get("totalQuantity").equals(total2.get("totalQuantity")) ||
                    !total1.get("totalAmount").equals(total2.get("totalAmount")) ||
                    !total1.get("totalFreight").equals(total2.get("totalFreight"))) {
                    consistent = false;
                }

                if (!total2.get("totalQuantity").equals(total3.get("totalQuantity")) ||
                    !total2.get("totalAmount").equals(total3.get("totalAmount")) ||
                    !total2.get("totalFreight").equals(total3.get("totalFreight"))) {
                    consistent = false;
                }

                result.append("一致性检查结果：\n");
                if (consistent) {
                    result.append("✅ 所有计算结果一致\n");
                    result.append("数据源生成算法是确定性的\n");
                } else {
                    result.append("❌ 发现计算结果不一致！\n");
                    result.append("数据源生成算法存在问题\n");
                }

                textArea.setText(result.toString());
            });

            panel.setLayout(new BorderLayout());
            panel.add(new JScrollPane(textArea), BorderLayout.CENTER);
            panel.add(testBtn, BorderLayout.SOUTH);

            frame.add(panel);
            frame.setVisible(true);
        });
    }

    /**
     * 计算所有50万条记录的总计（复制自主程序）
     */
    private static Map<String, Object> calculateAllRecordsTotal(DataSourceFactory factory) {
        int totalQuantity = 0;
        double totalAmount = 0.0;
        double totalFreight = 0.0;

        // 分批计算以避免内存溢出
        int batchSize = 10000; // 每批1万条记录
        for (int i = 1; i <= 500_000; i += batchSize) {
            int batchEnd = Math.min(i + batchSize - 1, 500_000);

            // 生成一批数据并计算总计
            java.util.List<Map<String, Object>> batchData = factory.generateData(i, batchEnd);

            for (Map<String, Object> record : batchData) {
                totalQuantity += (Integer) record.get("Quantity");
                totalAmount += (Double) record.get("TotalAmount");
                totalFreight += (Double) record.get("Freight");
            }
        }

        Map<String, Object> totals = new HashMap<>();
        totals.put("totalQuantity", totalQuantity);
        totals.put("totalAmount", totalAmount);
        totals.put("totalFreight", totalFreight);

        return totals;
    }
}