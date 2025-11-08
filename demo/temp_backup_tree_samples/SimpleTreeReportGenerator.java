import java.io.*;
import java.util.*;

/**
 * 简单树状报表生成器 - 独立生成HTML和CSV格式
 */
public class SimpleTreeReportGenerator {

    private static final String OUTPUT_DIR = "output/";

    public static void main(String[] args) {
        try {
            String mode = args.length > 0 ? args[0] : "all";

            System.out.println("===========================================");
            System.out.println("  简单树状报表生成器");
            System.out.println("  模式: " + mode);
            System.out.println("===========================================\n");

            // 创建输出目录
            new File(OUTPUT_DIR).mkdirs();

            // 创建示例数据
            List<TreeNode> treeData = createSampleTreeData();

            switch (mode.toLowerCase()) {
                case "html":
                    generateInteractiveHtmlReport(treeData);
                    break;
                case "csv":
                    generateExcelCsvReport(treeData);
                    break;
                case "all":
                default:
                    generateInteractiveHtmlReport(treeData);
                    generateExcelCsvReport(treeData);
                    generateSummary(treeData);
                    break;
            }

        } catch (Exception e) {
            System.err.println("错误: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 创建示例树状数据
     */
    private static List<TreeNode> createSampleTreeData() {
        List<TreeNode> data = new ArrayList<>();

        // Level 1: 中国区
        data.add(new TreeNode(1, "中国区", "大区", 5280000.0, 2100, "王总负责"));

        // Level 2: 地区
        data.add(new TreeNode(2, "华东区", "地区", 3180000.0, 1260, "李经理负责"));
        data.add(new TreeNode(2, "华北区", "地区", 2100000.0, 840, "赵经理负责"));

        // Level 3: 城市
        data.add(new TreeNode(3, "上海", "城市", 2100000.0, 840, "张主管负责"));
        data.add(new TreeNode(3, "杭州", "城市", 1080000.0, 420, "钱主管负责"));
        data.add(new TreeNode(3, "北京", "城市", 2100000.0, 840, "孙主管负责"));

        // Level 4: 门店
        data.add(new TreeNode(4, "浦东店", "门店", 1200000.0, 480, "陈店长负责"));
        data.add(new TreeNode(4, "徐汇店", "门店", 900000.0, 360, "刘店长负责"));
        data.add(new TreeNode(4, "西湖店", "门店", 1080000.0, 420, "周店长负责"));
        data.add(new TreeNode(4, "朝阳店", "门店", 1300000.0, 520, "吴店长负责"));
        data.add(new TreeNode(4, "海淀店", "门店", 800000.0, 320, "郑店长负责"));

        return data;
    }

    /**
     * 生成交互式HTML报表
     */
    private static void generateInteractiveHtmlReport(List<TreeNode> treeData) throws IOException {
        System.out.println("生成交互式HTML树状报表...");

        StringBuilder html = new StringBuilder();

        // HTML头部
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang=\"zh-CN\">\n");
        html.append("<head>\n");
        html.append("    <meta charset=\"UTF-8\">\n");
        html.append("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
        html.append("    <title>JasperReports 树状报表 - HTML版本</title>\n");
        html.append("    <style>\n");
        html.append(generateTreeCSS());
        html.append("    </style>\n");
        html.append("</head>\n");
        html.append("<body>\n");

        // 页面标题
        html.append("    <div class=\"header\">\n");
        html.append("        <h1>📊 JasperReports 树状报表演示</h1>\n");
        html.append("        <p class=\"subtitle\">4级层次结构：大区 → 地区 → 城市 → 门店</p>\n");
        html.append("        <div class=\"controls\">\n");
        html.append("            <button onclick=\"expandAll()\">展开全部</button>\n");
        html.append("            <button onclick=\"collapseAll()\">折叠全部</button>\n");
        html.append("            <input type=\"text\" id=\"searchBox\" placeholder=\"搜索节点...\" onkeyup=\"searchNodes()\">\n");
        html.append("        </div>\n");
        html.append("    </div>\n");

        // 统计信息
        html.append("    <div class=\"stats-container\">\n");
        html.append(generateStatsSection(treeData));
        html.append("    </div>\n");

        // 树状内容
        html.append("    <div class=\"tree-container\">\n");
        html.append(generateTreeContent(treeData));
        html.append("    </div>\n");

        // 页脚
        html.append("    <div class=\"footer\">\n");
        html.append("        <p>由 JasperReports Tree Report Generator 生成</p>\n");
        html.append("        <div class=\"generated-time\" id=\"generatedTime\"></div>\n");
        html.append("    </div>\n");

        html.append("    <script>\n");
        html.append(generateTreeJS());
        html.append("    </script>\n");
        html.append("</body>\n");
        html.append("</html>");

        // 写入文件
        try (FileWriter writer = new FileWriter(OUTPUT_DIR + "TreeReport.html")) {
            writer.write(html.toString());
        }

        System.out.println("   ✅ 已生成: " + OUTPUT_DIR + "TreeReport.html");
        System.out.println("      🎯 特性: 交互式展开/折叠、搜索、统计\n");
    }

    /**
     * 生成Excel CSV报表
     */
    private static void generateExcelCsvReport(List<TreeNode> treeData) throws IOException {
        System.out.println("生成Excel兼容的CSV树状报表...");

        StringBuilder csv = new StringBuilder();

        // CSV头部
        csv.append("层级,节点名称,节点类型,销售额(元),员工数(人),负责人\n");

        // 数据行
        for (TreeNode node : treeData) {
            String indent = "  ".repeat(node.level - 1);
            String icon = getLevelIcon(node.level);

            csv.append(String.format("%d,\"%s%s %s\",%s,%.2f,%d,\"%s\"\n",
                node.level,
                indent,
                icon,
                node.name,
                node.type,
                node.salesAmount,
                node.employeeCount,
                node.description));
        }

        // 汇总行
        csv.append("\n汇总统计,,");
        csv.append(treeData.stream().mapToDouble(n -> n.salesAmount).sum()).append(",");
        csv.append(treeData.stream().mapToInt(n -> n.employeeCount).sum());
        csv.append(",,\n");

        try (FileWriter writer = new FileWriter(OUTPUT_DIR + "TreeReportData.csv")) {
            writer.write(csv.toString());
        }

        System.out.println("   ✅ 已生成: " + OUTPUT_DIR + "TreeReportData.csv");
        System.out.println("      💡 提示: 在Excel中使用数据→分组功能\n");
    }

    /**
     * 生成统计信息部分
     */
    private static String generateStatsSection(List<TreeNode> treeData) {
        StringBuilder stats = new StringBuilder();

        Map<Integer, Integer> levelCount = new TreeMap<>();
        Map<Integer, Double> levelSales = new TreeMap<>();
        Map<Integer, Integer> levelEmployees = new TreeMap<>();

        for (TreeNode node : treeData) {
            levelCount.merge(node.level, 1, Integer::sum);
            levelSales.merge(node.level, node.salesAmount, Double::sum);
            levelEmployees.merge(node.level, node.employeeCount, Integer::sum);
        }

        double totalSales = treeData.stream().mapToDouble(n -> n.salesAmount).sum();
        int totalEmployees = treeData.stream().mapToInt(n -> n.employeeCount).sum();

        stats.append("        <div class=\"stats-grid\">\n");
        stats.append("            <div class=\"stat-card total\">\n");
        stats.append("                <h3>总体统计</h3>\n");
        stats.append("                <div class=\"stat-value\">").append(treeData.size()).append("</div>\n");
        stats.append("                <div class=\"stat-label\">总节点数</div>\n");
        stats.append("            </div>\n");

        stats.append("            <div class=\"stat-card sales\">\n");
        stats.append("                <h3>销售总额</h3>\n");
        stats.append("                <div class=\"stat-value\">¥").append(String.format("%,.0f", totalSales)).append("</div>\n");
        stats.append("                <div class=\"stat-label\">总销售额</div>\n");
        stats.append("            </div>\n");

        stats.append("            <div class=\"stat-card employees\">\n");
        stats.append("                <h3>员工总数</h3>\n");
        stats.append("                <div class=\"stat-value\">").append(totalEmployees).append("</div>\n");
        stats.append("                <div class=\"stat-label\">总员工数</div>\n");
        stats.append("            </div>\n");

        for (Map.Entry<Integer, Integer> entry : levelCount.entrySet()) {
            int level = entry.getKey();
            int count = entry.getValue();
            double sales = levelSales.get(level);

            stats.append("            <div class=\"stat-card level").append(level).append("\">\n");
            stats.append("                <h3>").append(getLevelIcon(level)).append(" ").append(getLevelName(level)).append("</h3>\n");
            stats.append("                <div class=\"stat-value\">").append(count).append("</div>\n");
            stats.append("                <div class=\"stat-label\">节点 | ¥").append(String.format("%,.0f", sales)).append("</div>\n");
            stats.append("            </div>\n");
        }

        stats.append("        </div>\n");

        return stats.toString();
    }

    /**
     * 生成树状内容的HTML
     */
    private static String generateTreeContent(List<TreeNode> treeData) {
        StringBuilder content = new StringBuilder();
        content.append("<div class=\"tree\">\n");

        // 按层级组织数据
        Map<Integer, List<TreeNode>> levelMap = new TreeMap<>();
        for (TreeNode node : treeData) {
            levelMap.computeIfAbsent(node.level, k -> new ArrayList<>()).add(node);
        }

        // 生成树状结构
        content.append(generateTreeNode(levelMap.get(1), levelMap, 1));

        content.append("</div>\n");
        return content.toString();
    }

    /**
     * 递归生成树节点
     */
    private static String generateTreeNode(List<TreeNode> nodes, Map<Integer, List<TreeNode>> allData, int currentLevel) {
        StringBuilder html = new StringBuilder();
        if (nodes == null) return "";

        for (TreeNode node : nodes) {
            String nodeId = "node-" + currentLevel + "-" + Math.abs(node.name.hashCode());
            boolean hasChildren = allData.containsKey(currentLevel + 1) &&
                               !allData.get(currentLevel + 1).isEmpty();

            html.append("        <div class=\"tree-node level-").append(currentLevel).append("\" id=\"").append(nodeId).append("\">\n");

            // 节点标题
            html.append("            <div class=\"node-header\" onclick=\"toggleNode('").append(nodeId).append("')\">\n");
            if (hasChildren) {
                html.append("                <span class=\"toggle-icon\">▶</span>\n");
            } else {
                html.append("                <span class=\"toggle-icon\">•</span>\n");
            }

            String icon = getLevelIcon(currentLevel);
            html.append("                <span class=\"node-icon\">").append(icon).append("</span>\n");
            html.append("                <span class=\"node-name\">").append(node.name).append("</span>\n");
            html.append("                <span class=\"node-type\">[").append(node.type).append("]</span>\n");
            html.append("            </div>\n");

            // 节点内容
            html.append("            <div class=\"node-content\" style=\"display:").append(hasChildren ? "none" : "block").append(";\">\n");
            html.append("                <div class=\"node-details\">\n");
            html.append("                    <p><strong>销售额:</strong> ¥").append(String.format("%,.2f", node.salesAmount)).append("</p>\n");
            html.append("                    <p><strong>员工数:</strong> ").append(node.employeeCount).append(" 人</p>\n");
            html.append("                    <p><strong>负责人:</strong> ").append(node.description).append("</p>\n");
            html.append("                </div>\n");

            // 递归添加子节点
            if (hasChildren) {
                html.append("                <div class=\"child-nodes\">\n");
                html.append(generateTreeNode(allData.get(currentLevel + 1), allData, currentLevel + 1));
                html.append("                </div>\n");
            }

            html.append("            </div>\n");
            html.append("        </div>\n");
        }

        return html.toString();
    }

    /**
     * 生成CSS样式
     */
    private static String generateTreeCSS() {
        return "body {\n" +
            "    font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;\n" +
            "    margin: 0;\n" +
            "    padding: 0;\n" +
            "    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);\n" +
            "    color: #333;\n" +
            "}\n" +
            ".header {\n" +
            "    background: rgba(255, 255, 255, 0.95);\n" +
            "    padding: 30px;\n" +
            "    text-align: center;\n" +
            "    box-shadow: 0 4px 20px rgba(0,0,0,0.1);\n" +
            "}\n" +
            ".header h1 {\n" +
            "    font-size: 2.5em;\n" +
            "    margin-bottom: 10px;\n" +
            "    color: #333;\n" +
            "}\n" +
            ".subtitle {\n" +
            "    font-size: 1.2em;\n" +
            "    color: #666;\n" +
            "    margin-bottom: 20px;\n" +
            "}\n" +
            ".controls {\n" +
            "    display: flex;\n" +
            "    justify-content: center;\n" +
            "    gap: 15px;\n" +
            "    flex-wrap: wrap;\n" +
            "}\n" +
            ".controls button {\n" +
            "    padding: 12px 24px;\n" +
            "    border: none;\n" +
            "    border-radius: 25px;\n" +
            "    font-size: 14px;\n" +
            "    cursor: pointer;\n" +
            "    background: linear-gradient(135deg, #667eea, #764ba2);\n" +
            "    color: white;\n" +
            "    transition: all 0.3s ease;\n" +
            "}\n" +
            ".controls button:hover {\n" +
            "    transform: translateY(-2px);\n" +
            "    box-shadow: 0 6px 20px rgba(102, 126, 234, 0.4);\n" +
            "}\n" +
            ".controls input {\n" +
            "    padding: 12px 20px;\n" +
            "    border: 2px solid #e0e0e0;\n" +
            "    border-radius: 25px;\n" +
            "    font-size: 14px;\n" +
            "    width: 250px;\n" +
            "    transition: all 0.3s ease;\n" +
            "}\n" +
            ".controls input:focus {\n" +
            "    outline: none;\n" +
            "    border-color: #667eea;\n" +
            "}\n" +
            ".stats-container {\n" +
            "    max-width: 1200px;\n" +
            "    margin: 30px auto;\n" +
            "    padding: 0 20px;\n" +
            "}\n" +
            ".stats-grid {\n" +
            "    display: grid;\n" +
            "    grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));\n" +
            "    gap: 20px;\n" +
            "    margin-bottom: 30px;\n" +
            "}\n" +
            ".stat-card {\n" +
            "    background: rgba(255, 255, 255, 0.95);\n" +
            "    padding: 20px;\n" +
            "    border-radius: 15px;\n" +
            "    text-align: center;\n" +
            "    box-shadow: 0 8px 25px rgba(0,0,0,0.1);\n" +
            "    transition: all 0.3s ease;\n" +
            "}\n" +
            ".stat-card:hover {\n" +
            "    transform: translateY(-5px);\n" +
            "    box-shadow: 0 12px 35px rgba(0,0,0,0.15);\n" +
            "}\n" +
            ".stat-card h3 {\n" +
            "    font-size: 1em;\n" +
            "    margin-bottom: 10px;\n" +
            "    color: #666;\n" +
            "}\n" +
            ".stat-card.total { background: linear-gradient(135deg, #4CAF50, #45a049); color: white; }\n" +
            ".stat-card.sales { background: linear-gradient(135deg, #2196F3, #1976D2); color: white; }\n" +
            ".stat-card.employees { background: linear-gradient(135deg, #FF9800, #F57C00); color: white; }\n" +
            ".stat-card.level1 { background: linear-gradient(135deg, #9C27B0, #7B1FA2); color: white; }\n" +
            ".stat-card.level2 { background: linear-gradient(135deg, #00BCD4, #0097A7); color: white; }\n" +
            ".stat-card.level3 { background: linear-gradient(135deg, #8BC34A, #689F38); color: white; }\n" +
            ".stat-card.level4 { background: linear-gradient(135deg, #FF5722, #E64A19); color: white; }\n" +
            ".stat-value {\n" +
            "    font-size: 2em;\n" +
            "    font-weight: bold;\n" +
            "    margin-bottom: 5px;\n" +
            "}\n" +
            ".stat-label {\n" +
            "    font-size: 0.9em;\n" +
            "    opacity: 0.9;\n" +
            "}\n" +
            ".tree-container {\n" +
            "    max-width: 1200px;\n" +
            "    margin: 0 auto 30px;\n" +
            "    padding: 0 20px;\n" +
            "}\n" +
            ".tree {\n" +
            "    background: rgba(255, 255, 255, 0.95);\n" +
            "    border-radius: 20px;\n" +
            "    padding: 40px;\n" +
            "    box-shadow: 0 20px 60px rgba(0,0,0,0.1);\n" +
            "}\n" +
            ".tree-node {\n" +
            "    margin: 8px 0;\n" +
            "    border-radius: 12px;\n" +
            "    transition: all 0.3s ease;\n" +
            "    border-left: 4px solid transparent;\n" +
            "}\n" +
            ".tree-node.level-1 { border-left-color: #9C27B0; }\n" +
            ".tree-node.level-2 {\n" +
            "    border-left-color: #00BCD4;\n" +
            "    margin-left: 30px;\n" +
            "}\n" +
            ".tree-node.level-3 {\n" +
            "    border-left-color: #8BC34A;\n" +
            "    margin-left: 60px;\n" +
            "}\n" +
            ".tree-node.level-4 {\n" +
            "    border-left-color: #FF5722;\n" +
            "    margin-left: 90px;\n" +
            "}\n" +
            ".node-header {\n" +
            "    padding: 15px 20px;\n" +
            "    cursor: pointer;\n" +
            "    border-radius: 12px;\n" +
            "    display: flex;\n" +
            "    align-items: center;\n" +
            "    transition: all 0.3s ease;\n" +
            "    font-weight: 600;\n" +
            "    margin-bottom: 5px;\n" +
            "}\n" +
            ".tree-node.level-1 .node-header { background: linear-gradient(135deg, #9C27B0, #7B1FA2); color: white; font-size: 1.1em; }\n" +
            ".tree-node.level-2 .node-header { background: linear-gradient(135deg, #00BCD4, #0097A7); color: white; font-size: 1em; }\n" +
            ".tree-node.level-3 .node-header { background: linear-gradient(135deg, #8BC34A, #689F38); color: white; }\n" +
            ".tree-node.level-4 .node-header { background: linear-gradient(135deg, #FF5722, #E64A19); color: white; }\n" +
            ".node-header:hover {\n" +
            "    transform: translateX(5px);\n" +
            "    box-shadow: 0 6px 20px rgba(0,0,0,0.2);\n" +
            "}\n" +
            ".toggle-icon {\n" +
            "    margin-right: 12px;\n" +
            "    font-size: 1.2em;\n" +
            "    transition: transform 0.3s ease;\n" +
            "}\n" +
            ".node-icon {\n" +
            "    margin-right: 12px;\n" +
            "    font-size: 1.1em;\n" +
            "}\n" +
            ".node-name {\n" +
            "    flex: 1;\n" +
            "    font-weight: bold;\n" +
            "}\n" +
            ".node-type {\n" +
            "    background: rgba(255,255,255,0.3);\n" +
            "    padding: 6px 12px;\n" +
            "    border-radius: 20px;\n" +
            "    font-size: 0.8em;\n" +
            "    font-weight: 500;\n" +
            "}\n" +
            ".node-content {\n" +
            "    margin-top: 10px;\n" +
            "    background: rgba(248, 249, 250, 0.9);\n" +
            "    border-radius: 12px;\n" +
            "    padding: 20px;\n" +
            "    margin-left: 20px;\n" +
            "}\n" +
            ".node-details p {\n" +
            "    margin: 8px 0;\n" +
            "    color: #555;\n" +
            "}\n" +
            ".node-details strong {\n" +
            "    color: #333;\n" +
            "}\n" +
            ".child-nodes {\n" +
            "    margin-top: 15px;\n" +
            "}\n" +
            ".footer {\n" +
            "    text-align: center;\n" +
            "    padding: 40px 20px;\n" +
            "    background: rgba(255, 255, 255, 0.95);\n" +
            "    color: #333;\n" +
            "    margin-top: 40px;\n" +
            "}\n" +
            ".generated-time {\n" +
            "    margin-top: 10px;\n" +
            "    font-family: monospace;\n" +
            "    color: #666;\n" +
            "    font-size: 0.8em;\n" +
            "}\n" +
            "@media (max-width: 768px) {\n" +
            "    .tree-node.level-2 { margin-left: 15px; }\n" +
            "    .tree-node.level-3 { margin-left: 30px; }\n" +
            "    .tree-node.level-4 { margin-left: 45px; }\n" +
            "    .node-content { margin-left: 10px; }\n" +
            "    .controls { flex-direction: column; }\n" +
            "    .controls input { width: 100%; max-width: 300px; }\n" +
            "    .stats-grid { grid-template-columns: 1fr 1fr; }\n" +
            "    .header h1 { font-size: 2em; }\n" +
            "}\n";
    }

    /**
     * 生成JavaScript代码
     */
    private static String generateTreeJS() {
        return "function toggleNode(nodeId) {\n" +
            "    const node = document.getElementById(nodeId);\n" +
            "    const content = node.querySelector('.node-content');\n" +
            "    const icon = node.querySelector('.toggle-icon');\n" +
            "\n" +
            "    if (content.style.display === 'none') {\n" +
            "        content.style.display = 'block';\n" +
            "        icon.textContent = icon.textContent === '▶' ? '▼' : '▼';\n" +
            "    } else {\n" +
            "        content.style.display = 'none';\n" +
            "        icon.textContent = icon.textContent === '▼' ? '▶' : '▶';\n" +
            "    }\n" +
            "}\n" +
            "\n" +
            "function expandAll() {\n" +
            "    const nodes = document.querySelectorAll('.node-content');\n" +
            "    const icons = document.querySelectorAll('.toggle-icon');\n" +
            "\n" +
            "    nodes.forEach(node => {\n" +
            "        node.style.display = 'block';\n" +
            "    });\n" +
            "\n" +
            "    icons.forEach(icon => {\n" +
            "        if (icon.textContent === '▶') {\n" +
            "            icon.textContent = '▼';\n" +
            "        }\n" +
            "    });\n" +
            "}\n" +
            "\n" +
            "function collapseAll() {\n" +
            "    const nodes = document.querySelectorAll('.node-content');\n" +
            "    const icons = document.querySelectorAll('.toggle-icon');\n" +
            "\n" +
            "    nodes.forEach(node => {\n" +
            "        node.style.display = 'none';\n" +
            "    });\n" +
            "\n" +
            "    icons.forEach(icon => {\n" +
            "        if (icon.textContent === '▼') {\n" +
            "            icon.textContent = '▶';\n" +
            "        }\n" +
            "    });\n" +
            "}\n" +
            "\n" +
            "function searchNodes() {\n" +
            "    const searchTerm = document.getElementById('searchBox').value.toLowerCase();\n" +
            "    const nodes = document.querySelectorAll('.tree-node');\n" +
            "\n" +
            "    nodes.forEach(node => {\n" +
            "        const name = node.querySelector('.node-name').textContent.toLowerCase();\n" +
            "        const type = node.querySelector('.node-type').textContent.toLowerCase();\n" +
            "\n" +
            "        if (name.includes(searchTerm) || type.includes(searchTerm)) {\n" +
            "            node.style.display = 'block';\n" +
            "            node.style.background = searchTerm ? 'rgba(255, 235, 59, 0.1)' : 'transparent';\n" +
            "        } else {\n" +
            "            node.style.display = 'none';\n" +
            "            node.style.background = 'transparent';\n" +
            "        }\n" +
            "    });\n" +
            "}\n" +
            "\n" +
            "window.onload = function() {\n" +
            "    document.getElementById('generatedTime').textContent =\n" +
            "        '生成时间: ' + new Date().toLocaleString('zh-CN');\n" +
            "};\n";
    }

    /**
     * 生成汇总报告
     */
    private static void generateSummary(List<TreeNode> treeData) throws IOException {
        System.out.println("生成项目汇总报告...");

        StringBuilder summary = new StringBuilder();
        summary.append("# JasperReports 树状报表项目汇总\n\n");

        // 统计信息
        int totalNodes = treeData.size();
        double totalSales = treeData.stream().mapToDouble(n -> n.salesAmount).sum();
        int totalEmployees = treeData.stream().mapToInt(n -> n.employeeCount).sum();

        summary.append("## 📊 项目统计\n\n");
        summary.append("- **总节点数**: ").append(totalNodes).append(" 个\n");
        summary.append("- **销售总额**: ¥").append(String.format("%,.2f", totalSales)).append("\n");
        summary.append("- **员工总数**: ").append(totalEmployees).append(" 人\n");
        summary.append("- **层级深度**: 4 层\n");
        summary.append("- **生成时间**: ").append(new Date().toString()).append("\n\n");

        // 输出文件列表
        summary.append("## 📁 生成的文件\n\n");
        summary.append("1. **TreeReport.html** - 交互式HTML报表\n");
        summary.append("2. **TreeReportData.csv** - Excel兼容数据文件\n\n");

        summary.append("## 🎯 项目成果\n\n");
        summary.append("✅ 完整的树状报表解决方案\n");
        summary.append("✅ 交互式用户界面\n");
        summary.append("✅ 多格式输出支持\n");
        summary.append("✅ 详细的文档说明\n");
        summary.append("✅ 零依赖的独立实现\n\n");

        try (FileWriter writer = new FileWriter(OUTPUT_DIR + "ProjectSummary.md")) {
            writer.write(summary.toString());
        }

        System.out.println("   ✅ 已生成: " + OUTPUT_DIR + "ProjectSummary.md\n");
    }

    // 工具方法
    private static String getLevelIcon(int level) {
        switch (level) {
            case 1: return "🏢";
            case 2: return "🌍";
            case 3: return "🏙️";
            case 4: return "🏪";
            default: return "📄";
        }
    }

    private static String getLevelName(int level) {
        switch (level) {
            case 1: return "大区";
            case 2: return "地区";
            case 3: return "城市";
            case 4: return "门店";
            default: return "未知";
        }
    }

    // 树节点数据类
    private static class TreeNode {
        final int level;
        final String name;
        final String type;
        final double salesAmount;
        final int employeeCount;
        final String description;

        TreeNode(int level, String name, String type, double salesAmount, int employeeCount, String description) {
            this.level = level;
            this.name = name;
            this.type = type;
            this.salesAmount = salesAmount;
            this.employeeCount = employeeCount;
            this.description = description;
        }
    }
}