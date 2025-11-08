import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.export.HtmlExporter;
import net.sf.jasperreports.export.*;
import net.sf.jasperreports.export.type.HtmlBorderCollapseEnum;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * 交互式 HTML 树状报表运行器
 * 生成支持展开/折叠、搜索、高亮等功能的 HTML 报表
 */
public class InteractiveHtmlTreeRunner {

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("交互式 HTML 树状报表生成器");
        System.out.println("========================================\n");

        try {
            // 1. 准备数据
            System.out.println("步骤 1/5: 准备数据...");
            List<TreeReportData> data = createSampleData();
            JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(data);
            System.out.println("✓ 数据准备完成，共 " + data.size() + " 条记录\n");

            // 2. 编译报表
            System.out.println("步骤 2/5: 编译报表模板...");
            String jrxmlPath = "reports/TreeReportHTML.jrxml";
            JasperReport jasperReport = JasperCompileManager.compileReport(jrxmlPath);
            System.out.println("✓ 报表编译完成\n");

            // 3. 填充报表
            System.out.println("步骤 3/5: 填充报表数据...");
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("REPORT_TITLE", "销售层级报表");
            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);
            System.out.println("✓ 报表填充完成\n");

            // 4. 导出基础 HTML（不含交互功能）
            System.out.println("步骤 4/5: 导出 HTML...");
            String outputDir = "output";
            new File(outputDir).mkdirs();

            String baseHtmlPath = outputDir + "/TreeReport_Base.html";
            exportToHtml(jasperPrint, baseHtmlPath);
            System.out.println("✓ 基础 HTML 已生成: " + baseHtmlPath);

            // 5. 生成完整的交互式 HTML
            System.out.println("\n步骤 5/5: 生成交互式 HTML...");
            String interactiveHtmlPath = outputDir + "/TreeReport_Interactive.html";
            generateInteractiveHtml(baseHtmlPath, interactiveHtmlPath);
            System.out.println("✓ 交互式 HTML 已生成: " + interactiveHtmlPath);

            System.out.println("\n========================================");
            System.out.println("报表生成成功！");
            System.out.println("========================================");
            System.out.println("\n请在浏览器中打开以下文件查看效果：");
            System.out.println("  " + new File(interactiveHtmlPath).getAbsolutePath());
            System.out.println("\n功能说明：");
            System.out.println("  • 点击一级节点可展开/折叠子节点");
            System.out.println("  • 使用搜索框过滤数据");
            System.out.println("  • 点击\"全部展开\"或\"全部折叠\"按钮");
            System.out.println("  • 悬停在数值单元格上查看详情");

        } catch (Exception e) {
            System.err.println("✗ 错误: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 导出为基础 HTML
     */
    private static void exportToHtml(JasperPrint jasperPrint, String outputPath) throws JRException {
        HtmlExporter exporter = new HtmlExporter();

        // 配置输出
        SimpleHtmlExporterOutput output = new SimpleHtmlExporterOutput(outputPath);

        // 配置报表
        SimpleHtmlReportConfiguration reportConfig = new SimpleHtmlReportConfiguration();
        reportConfig.setEmbedImage(true);  // 内嵌图片
        reportConfig.setIncludeElementUUID(true);  // 包含元素 UUID（关键！）
        reportConfig.setWrapBreakWord(true);

        // 设置导出器
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(output);
        exporter.setConfiguration(reportConfig);

        // 执行导出
        exporter.exportReport();
    }

    /**
     * 生成完整的交互式 HTML（注入 JavaScript 和 CSS）
     */
    private static void generateInteractiveHtml(String baseHtmlPath, String outputPath) throws IOException {
        // 读取基础 HTML
        String baseHtml = new String(Files.readAllBytes(Paths.get(baseHtmlPath)), "UTF-8");

        // 构建完整的交互式 HTML
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n");
        html.append("<html>\n");
        html.append("<head>\n");
        html.append("    <meta charset=\"UTF-8\">\n");
        html.append("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
        html.append("    <title>交互式层级报表</title>\n");

        // 注入自定义 CSS
        html.append(getCustomCSS());

        html.append("</head>\n");
        html.append("<body>\n\n");

        // 添加控制面板
        html.append(getControlPanel());

        // 提取报表内容（去掉 JasperReports 生成的 <html> 标签）
        String reportContent = extractReportContent(baseHtml);
        html.append(reportContent);

        // 注入 JavaScript
        html.append(getCustomJavaScript());

        html.append("\n</body>\n");
        html.append("</html>");

        // 写入文件
        Files.write(Paths.get(outputPath), html.toString().getBytes("UTF-8"));
    }

    /**
     * 提取报表内容（去掉外层 HTML 标签）
     */
    private static String extractReportContent(String html) {
        // 简单提取 body 内容
        int bodyStart = html.indexOf("<body");
        int bodyEnd = html.lastIndexOf("</body>");

        if (bodyStart != -1 && bodyEnd != -1) {
            bodyStart = html.indexOf(">", bodyStart) + 1;
            return html.substring(bodyStart, bodyEnd);
        }

        return html;
    }

    /**
     * 获取控制面板 HTML
     */
    private static String getControlPanel() {
        return
            "<!-- 控制面板 -->\n" +
            "<div id=\"control-panel\">\n" +
            "    <div class=\"control-group\">\n" +
            "        <button id=\"expandAll\" class=\"btn btn-primary\">📂 全部展开</button>\n" +
            "        <button id=\"collapseAll\" class=\"btn btn-secondary\">📁 全部折叠</button>\n" +
            "    </div>\n" +
            "    <div class=\"control-group\">\n" +
            "        <input type=\"text\" id=\"searchInput\" placeholder=\"🔍 搜索节点名称...\" />\n" +
            "        <button id=\"clearSearch\" class=\"btn btn-outline\">✕ 清除</button>\n" +
            "    </div>\n" +
            "    <div class=\"control-group\">\n" +
            "        <label>\n" +
            "            <input type=\"checkbox\" id=\"highlightHigh\" checked />\n" +
            "            高亮高销售额（≥¥100万）\n" +
            "        </label>\n" +
            "    </div>\n" +
            "    <div id=\"stats\" class=\"stats-panel\">\n" +
            "        显示: <span id=\"visibleCount\">-</span> / <span id=\"totalCount\">-</span> 项\n" +
            "    </div>\n" +
            "</div>\n\n";
    }

    /**
     * 获取自定义 CSS
     */
    private static String getCustomCSS() {
        return
            "<style>\n" +
            "    /* 全局样式 */\n" +
            "    * {\n" +
            "        box-sizing: border-box;\n" +
            "    }\n" +
            "    \n" +
            "    body {\n" +
            "        font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;\n" +
            "        margin: 0;\n" +
            "        padding: 20px;\n" +
            "        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);\n" +
            "        min-height: 100vh;\n" +
            "    }\n" +
            "    \n" +
            "    /* 控制面板 */\n" +
            "    #control-panel {\n" +
            "        background: white;\n" +
            "        padding: 20px;\n" +
            "        border-radius: 10px;\n" +
            "        box-shadow: 0 4px 6px rgba(0,0,0,0.1);\n" +
            "        margin-bottom: 20px;\n" +
            "        display: flex;\n" +
            "        flex-wrap: wrap;\n" +
            "        gap: 15px;\n" +
            "        align-items: center;\n" +
            "    }\n" +
            "    \n" +
            "    .control-group {\n" +
            "        display: flex;\n" +
            "        gap: 10px;\n" +
            "        align-items: center;\n" +
            "    }\n" +
            "    \n" +
            "    /* 按钮样式 */\n" +
            "    .btn {\n" +
            "        padding: 10px 20px;\n" +
            "        border: none;\n" +
            "        border-radius: 5px;\n" +
            "        cursor: pointer;\n" +
            "        font-size: 14px;\n" +
            "        font-weight: 500;\n" +
            "        transition: all 0.3s;\n" +
            "        outline: none;\n" +
            "    }\n" +
            "    \n" +
            "    .btn-primary {\n" +
            "        background: #4CAF50;\n" +
            "        color: white;\n" +
            "    }\n" +
            "    \n" +
            "    .btn-primary:hover {\n" +
            "        background: #45a049;\n" +
            "        transform: translateY(-2px);\n" +
            "        box-shadow: 0 4px 8px rgba(0,0,0,0.2);\n" +
            "    }\n" +
            "    \n" +
            "    .btn-secondary {\n" +
            "        background: #ff9800;\n" +
            "        color: white;\n" +
            "    }\n" +
            "    \n" +
            "    .btn-secondary:hover {\n" +
            "        background: #e68900;\n" +
            "        transform: translateY(-2px);\n" +
            "        box-shadow: 0 4px 8px rgba(0,0,0,0.2);\n" +
            "    }\n" +
            "    \n" +
            "    .btn-outline {\n" +
            "        background: white;\n" +
            "        color: #666;\n" +
            "        border: 1px solid #ddd;\n" +
            "    }\n" +
            "    \n" +
            "    .btn-outline:hover {\n" +
            "        background: #f5f5f5;\n" +
            "    }\n" +
            "    \n" +
            "    /* 搜索框 */\n" +
            "    #searchInput {\n" +
            "        padding: 10px 15px;\n" +
            "        border: 2px solid #ddd;\n" +
            "        border-radius: 5px;\n" +
            "        font-size: 14px;\n" +
            "        width: 300px;\n" +
            "        transition: border-color 0.3s;\n" +
            "    }\n" +
            "    \n" +
            "    #searchInput:focus {\n" +
            "        outline: none;\n" +
            "        border-color: #4CAF50;\n" +
            "    }\n" +
            "    \n" +
            "    /* 统计信息 */\n" +
            "    .stats-panel {\n" +
            "        margin-left: auto;\n" +
            "        padding: 10px 15px;\n" +
            "        background: #f0f0f0;\n" +
            "        border-radius: 5px;\n" +
            "        font-size: 14px;\n" +
            "        color: #666;\n" +
            "    }\n" +
            "    \n" +
            "    .stats-panel span {\n" +
            "        font-weight: bold;\n" +
            "        color: #333;\n" +
            "    }\n" +
            "    \n" +
            "    /* 报表容器 */\n" +
            "    table {\n" +
            "        background: white !important;\n" +
            "        border-radius: 10px;\n" +
            "        overflow: hidden;\n" +
            "        box-shadow: 0 4px 6px rgba(0,0,0,0.1);\n" +
            "    }\n" +
            "    \n" +
            "    /* 一级节点样式 */\n" +
            "    tr.level-1-row {\n" +
            "        cursor: pointer;\n" +
            "        transition: all 0.3s;\n" +
            "    }\n" +
            "    \n" +
            "    tr.level-1-row:hover {\n" +
            "        background: #BBDEFB !important;\n" +
            "        transform: scale(1.01);\n" +
            "    }\n" +
            "    \n" +
            "    /* 折叠状态 */\n" +
            "    tr.collapsed-row {\n" +
            "        display: none;\n" +
            "        animation: fadeOut 0.3s;\n" +
            "    }\n" +
            "    \n" +
            "    tr.expanded-row {\n" +
            "        display: table-row;\n" +
            "        animation: fadeIn 0.3s;\n" +
            "    }\n" +
            "    \n" +
            "    /* 高亮样式 */\n" +
            "    tr.highlight-row {\n" +
            "        background: #FFF9C4 !important;\n" +
            "        border-left: 4px solid #FFC107 !important;\n" +
            "    }\n" +
            "    \n" +
            "    /* 搜索匹配高亮 */\n" +
            "    .search-match {\n" +
            "        background: yellow;\n" +
            "        font-weight: bold;\n" +
            "        padding: 2px 4px;\n" +
            "        border-radius: 3px;\n" +
            "    }\n" +
            "    \n" +
            "    /* 动画 */\n" +
            "    @keyframes fadeIn {\n" +
            "        from { opacity: 0; transform: translateY(-10px); }\n" +
            "        to { opacity: 1; transform: translateY(0); }\n" +
            "    }\n" +
            "    \n" +
            "    @keyframes fadeOut {\n" +
            "        from { opacity: 1; transform: translateY(0); }\n" +
            "        to { opacity: 0; transform: translateY(-10px); }\n" +
            "    }\n" +
            "    \n" +
            "    /* 数值单元格悬停提示 */\n" +
            "    td[data-eluuid]:hover {\n" +
            "        background: #E8F5E9 !important;\n" +
            "        cursor: help;\n" +
            "        position: relative;\n" +
            "    }\n" +
            "    \n" +
            "    /* Tooltip */\n" +
            "    .tooltip {\n" +
            "        position: absolute;\n" +
            "        background: #333;\n" +
            "        color: white;\n" +
            "        padding: 8px 12px;\n" +
            "        border-radius: 5px;\n" +
            "        font-size: 12px;\n" +
            "        z-index: 1000;\n" +
            "        white-space: nowrap;\n" +
            "        pointer-events: none;\n" +
            "        opacity: 0;\n" +
            "        transition: opacity 0.3s;\n" +
            "    }\n" +
            "    \n" +
            "    .tooltip.show {\n" +
            "        opacity: 1;\n" +
            "    }\n" +
            "</style>\n";
    }

    /**
     * 获取自定义 JavaScript
     */
    private static String getCustomJavaScript() {
        return
            "\n<script>\n" +
            "/**\n" +
            " * 交互式层级报表控制器\n" +
            " */\n" +
            "class InteractiveTreeReport {\n" +
            "    constructor() {\n" +
            "        this.rows = [];\n" +
            "        this.groupStates = new Map();  // 存储每个分组的展开/折叠状态\n" +
            "        this.init();\n" +
            "    }\n" +
            "    \n" +
            "    init() {\n" +
            "        console.log('初始化交互式报表...');\n" +
            "        \n" +
            "        // 1. 解析报表结构\n" +
            "        this.parseReportStructure();\n" +
            "        \n" +
            "        // 2. 绑定事件\n" +
            "        this.bindEvents();\n" +
            "        \n" +
            "        // 3. 初始化统计\n" +
            "        this.updateStats();\n" +
            "        \n" +
            "        // 4. 应用高亮\n" +
            "        this.applyHighlight();\n" +
            "        \n" +
            "        console.log('初始化完成！');\n" +
            "    }\n" +
            "    \n" +
            "    /**\n" +
            "     * 解析报表结构\n" +
            "     */\n" +
            "    parseReportStructure() {\n" +
            "        const table = document.querySelector('table');\n" +
            "        if (!table) {\n" +
            "            console.error('未找到报表表格');\n" +
            "            return;\n" +
            "        }\n" +
            "        \n" +
            "        const allRows = Array.from(table.querySelectorAll('tr'));\n" +
            "        let currentGroupId = null;\n" +
            "        let groupRowIndex = 0;\n" +
            "        \n" +
            "        allRows.forEach((row, index) => {\n" +
            "            // 检查是否包含 level-1 的单元格（一级节点）\n" +
            "            const level1Cell = row.querySelector('td[uuid*=\"level1\"]');\n" +
            "            const level2Cell = row.querySelector('td[uuid*=\"level2\"]');\n" +
            "            const level3Cell = row.querySelector('td[uuid*=\"level3\"]');\n" +
            "            const level4Cell = row.querySelector('td[uuid*=\"level4\"]');\n" +
            "            \n" +
            "            if (level1Cell) {\n" +
            "                // 一级节点\n" +
            "                currentGroupId = 'group_' + groupRowIndex++;\n" +
            "                row.classList.add('level-1-row');\n" +
            "                row.setAttribute('data-group-id', currentGroupId);\n" +
            "                row.setAttribute('data-level', '1');\n" +
            "                this.groupStates.set(currentGroupId, true);  // 默认展开\n" +
            "            } else if (level2Cell || level3Cell || level4Cell) {\n" +
            "                // 子节点\n" +
            "                if (currentGroupId) {\n" +
            "                    row.setAttribute('data-parent-id', currentGroupId);\n" +
            "                    \n" +
            "                    if (level2Cell) row.setAttribute('data-level', '2');\n" +
            "                    else if (level3Cell) row.setAttribute('data-level', '3');\n" +
            "                    else if (level4Cell) row.setAttribute('data-level', '4');\n" +
            "                    \n" +
            "                    row.classList.add('child-row', 'expanded-row');\n" +
            "                }\n" +
            "            }\n" +
            "            \n" +
            "            this.rows.push(row);\n" +
            "        });\n" +
            "        \n" +
            "        console.log(`解析完成: ${this.groupStates.size} 个分组, ${this.rows.length} 行`);\n" +
            "    }\n" +
            "    \n" +
            "    /**\n" +
            "     * 绑定事件\n" +
            "     */\n" +
            "    bindEvents() {\n" +
            "        // 1. 一级节点点击事件\n" +
            "        document.querySelectorAll('.level-1-row').forEach(row => {\n" +
            "            row.addEventListener('click', () => this.toggleGroup(row));\n" +
            "        });\n" +
            "        \n" +
            "        // 2. 展开/折叠按钮\n" +
            "        document.getElementById('expandAll').addEventListener('click', () => this.expandAll());\n" +
            "        document.getElementById('collapseAll').addEventListener('click', () => this.collapseAll());\n" +
            "        \n" +
            "        // 3. 搜索功能\n" +
            "        const searchInput = document.getElementById('searchInput');\n" +
            "        searchInput.addEventListener('input', (e) => this.handleSearch(e.target.value));\n" +
            "        \n" +
            "        // 4. 清除搜索\n" +
            "        document.getElementById('clearSearch').addEventListener('click', () => {\n" +
            "            searchInput.value = '';\n" +
            "            this.handleSearch('');\n" +
            "        });\n" +
            "        \n" +
            "        // 5. 高亮切换\n" +
            "        document.getElementById('highlightHigh').addEventListener('change', (e) => {\n" +
            "            if (e.target.checked) {\n" +
            "                this.applyHighlight();\n" +
            "            } else {\n" +
            "                this.clearHighlight();\n" +
            "            }\n" +
            "        });\n" +
            "        \n" +
            "        // 6. 数值单元格悬停提示\n" +
            "        document.querySelectorAll('td[data-eluuid]').forEach(cell => {\n" +
            "            cell.addEventListener('mouseenter', (e) => this.showTooltip(e));\n" +
            "            cell.addEventListener('mouseleave', () => this.hideTooltip());\n" +
            "        });\n" +
            "    }\n" +
            "    \n" +
            "    /**\n" +
            "     * 切换分组展开/折叠\n" +
            "     */\n" +
            "    toggleGroup(groupRow) {\n" +
            "        const groupId = groupRow.getAttribute('data-group-id');\n" +
            "        const isExpanded = this.groupStates.get(groupId);\n" +
            "        \n" +
            "        // 查找所有子节点\n" +
            "        const children = document.querySelectorAll(`tr[data-parent-id=\"${groupId}\"]`);\n" +
            "        \n" +
            "        if (isExpanded) {\n" +
            "            // 折叠\n" +
            "            children.forEach(child => {\n" +
            "                child.classList.remove('expanded-row');\n" +
            "                child.classList.add('collapsed-row');\n" +
            "            });\n" +
            "            this.groupStates.set(groupId, false);\n" +
            "            \n" +
            "            // 更新图标\n" +
            "            const nameCell = groupRow.querySelector('td');\n" +
            "            if (nameCell) {\n" +
            "                nameCell.textContent = nameCell.textContent.replace('▼', '▶');\n" +
            "            }\n" +
            "        } else {\n" +
            "            // 展开\n" +
            "            children.forEach(child => {\n" +
            "                child.classList.remove('collapsed-row');\n" +
            "                child.classList.add('expanded-row');\n" +
            "            });\n" +
            "            this.groupStates.set(groupId, true);\n" +
            "            \n" +
            "            // 更新图标\n" +
            "            const nameCell = groupRow.querySelector('td');\n" +
            "            if (nameCell) {\n" +
            "                nameCell.textContent = nameCell.textContent.replace('▶', '▼');\n" +
            "            }\n" +
            "        }\n" +
            "        \n" +
            "        this.updateStats();\n" +
            "    }\n" +
            "    \n" +
            "    /**\n" +
            "     * 展开所有分组\n" +
            "     */\n" +
            "    expandAll() {\n" +
            "        document.querySelectorAll('.level-1-row').forEach(row => {\n" +
            "            const groupId = row.getAttribute('data-group-id');\n" +
            "            if (!this.groupStates.get(groupId)) {\n" +
            "                this.toggleGroup(row);\n" +
            "            }\n" +
            "        });\n" +
            "    }\n" +
            "    \n" +
            "    /**\n" +
            "     * 折叠所有分组\n" +
            "     */\n" +
            "    collapseAll() {\n" +
            "        document.querySelectorAll('.level-1-row').forEach(row => {\n" +
            "            const groupId = row.getAttribute('data-group-id');\n" +
            "            if (this.groupStates.get(groupId)) {\n" +
            "                this.toggleGroup(row);\n" +
            "            }\n" +
            "        });\n" +
            "    }\n" +
            "    \n" +
            "    /**\n" +
            "     * 搜索处理\n" +
            "     */\n" +
            "    handleSearch(keyword) {\n" +
            "        const lowerKeyword = keyword.toLowerCase().trim();\n" +
            "        \n" +
            "        this.rows.forEach(row => {\n" +
            "            const nameCell = row.querySelector('td:first-child');\n" +
            "            if (!nameCell) return;\n" +
            "            \n" +
            "            const originalText = nameCell.textContent || nameCell.innerText;\n" +
            "            \n" +
            "            if (lowerKeyword === '') {\n" +
            "                // 清除搜索\n" +
            "                row.style.display = '';\n" +
            "                nameCell.innerHTML = originalText;\n" +
            "            } else {\n" +
            "                // 搜索匹配\n" +
            "                if (originalText.toLowerCase().includes(lowerKeyword)) {\n" +
            "                    row.style.display = '';\n" +
            "                    \n" +
            "                    // 高亮匹配文本\n" +
            "                    const regex = new RegExp(`(${keyword})`, 'gi');\n" +
            "                    nameCell.innerHTML = originalText.replace(regex, '<span class=\"search-match\">$1</span>');\n" +
            "                } else {\n" +
            "                    row.style.display = 'none';\n" +
            "                }\n" +
            "            }\n" +
            "        });\n" +
            "        \n" +
            "        this.updateStats();\n" +
            "    }\n" +
            "    \n" +
            "    /**\n" +
            "     * 应用高亮（销售额 >= 100万）\n" +
            "     */\n" +
            "    applyHighlight() {\n" +
            "        this.rows.forEach(row => {\n" +
            "            const salesCell = row.querySelector('td[uuid*=\"sales\"]');\n" +
            "            if (salesCell) {\n" +
            "                const text = salesCell.textContent.replace(/[^0-9.]/g, '');\n" +
            "                const value = parseFloat(text);\n" +
            "                \n" +
            "                if (value >= 1000000) {\n" +
            "                    row.classList.add('highlight-row');\n" +
            "                }\n" +
            "            }\n" +
            "        });\n" +
            "    }\n" +
            "    \n" +
            "    /**\n" +
            "     * 清除高亮\n" +
            "     */\n" +
            "    clearHighlight() {\n" +
            "        document.querySelectorAll('.highlight-row').forEach(row => {\n" +
            "            row.classList.remove('highlight-row');\n" +
            "        });\n" +
            "    }\n" +
            "    \n" +
            "    /**\n" +
            "     * 更新统计信息\n" +
            "     */\n" +
            "    updateStats() {\n" +
            "        const total = this.rows.filter(row => row.getAttribute('data-level')).length;\n" +
            "        const visible = this.rows.filter(row => {\n" +
            "            const level = row.getAttribute('data-level');\n" +
            "            return level && row.style.display !== 'none' && !row.classList.contains('collapsed-row');\n" +
            "        }).length;\n" +
            "        \n" +
            "        document.getElementById('totalCount').textContent = total;\n" +
            "        document.getElementById('visibleCount').textContent = visible;\n" +
            "    }\n" +
            "    \n" +
            "    /**\n" +
            "     * 显示提示框\n" +
            "     */\n" +
            "    showTooltip(event) {\n" +
            "        const cell = event.target;\n" +
            "        const uuid = cell.getAttribute('data-eluuid');\n" +
            "        const value = cell.textContent.trim();\n" +
            "        \n" +
            "        const tooltip = document.createElement('div');\n" +
            "        tooltip.className = 'tooltip show';\n" +
            "        tooltip.textContent = `元素 UUID: ${uuid}\\n值: ${value}`;\n" +
            "        tooltip.style.left = (event.clientX + 10) + 'px';\n" +
            "        tooltip.style.top = (event.clientY + 10) + 'px';\n" +
            "        tooltip.id = 'active-tooltip';\n" +
            "        \n" +
            "        document.body.appendChild(tooltip);\n" +
            "    }\n" +
            "    \n" +
            "    /**\n" +
            "     * 隐藏提示框\n" +
            "     */\n" +
            "    hideTooltip() {\n" +
            "        const tooltip = document.getElementById('active-tooltip');\n" +
            "        if (tooltip) {\n" +
            "            tooltip.remove();\n" +
            "        }\n" +
            "    }\n" +
            "}\n" +
            "\n" +
            "// 页面加载完成后初始化\n" +
            "document.addEventListener('DOMContentLoaded', () => {\n" +
            "    console.log('页面加载完成，初始化交互功能...');\n" +
            "    new InteractiveTreeReport();\n" +
            "});\n" +
            "</script>\n";
    }

    /**
     * 创建示例数据
     */
    private static List<TreeReportData> createSampleData() {
        List<TreeReportData> data = new ArrayList<>();

        // 华东区域
        data.add(new TreeReportData(1, "华东区域", "区域", 2850000.0, 1250, "张伟"));
        data.add(new TreeReportData(2, "上海分公司", "城市", 1500000.0, 650, "李明"));
        data.add(new TreeReportData(3, "浦东门店", "门店", 800000.0, 350, "王强"));
        data.add(new TreeReportData(4, "张三", "销售员", 250000.0, 110, "张三"));
        data.add(new TreeReportData(4, "李四", "销售员", 320000.0, 140, "李四"));
        data.add(new TreeReportData(4, "王五", "销售员", 230000.0, 100, "王五"));
        data.add(new TreeReportData(3, "徐汇门店", "门店", 700000.0, 300, "赵敏"));
        data.add(new TreeReportData(4, "刘六", "销售员", 350000.0, 150, "刘六"));
        data.add(new TreeReportData(4, "陈七", "销售员", 350000.0, 150, "陈七"));

        data.add(new TreeReportData(2, "杭州分公司", "城市", 1350000.0, 600, "周杰"));
        data.add(new TreeReportData(3, "西湖门店", "门店", 900000.0, 400, "吴用"));
        data.add(new TreeReportData(4, "林冲", "销售员", 500000.0, 220, "林冲"));
        data.add(new TreeReportData(4, "武松", "销售员", 400000.0, 180, "武松"));
        data.add(new TreeReportData(3, "滨江门店", "门店", 450000.0, 200, "宋江"));
        data.add(new TreeReportData(4, "鲁智深", "销售员", 450000.0, 200, "鲁智深"));

        // 华北区域
        data.add(new TreeReportData(1, "华北区域", "区域", 3200000.0, 1400, "刘芳"));
        data.add(new TreeReportData(2, "北京分公司", "城市", 2000000.0, 900, "陈明"));
        data.add(new TreeReportData(3, "朝阳门店", "门店", 1200000.0, 550, "孙悟空"));
        data.add(new TreeReportData(4, "唐僧", "销售员", 600000.0, 275, "唐僧"));
        data.add(new TreeReportData(4, "猪八戒", "销售员", 600000.0, 275, "猪八戒"));
        data.add(new TreeReportData(3, "海淀门店", "门店", 800000.0, 350, "沙僧"));
        data.add(new TreeReportData(4, "白龙马", "销售员", 800000.0, 350, "白龙马"));

        data.add(new TreeReportData(2, "天津分公司", "城市", 1200000.0, 500, "黄飞鸿"));
        data.add(new TreeReportData(3, "南开门店", "门店", 700000.0, 300, "叶问"));
        data.add(new TreeReportData(4, "李小龙", "销售员", 700000.0, 300, "李小龙"));
        data.add(new TreeReportData(3, "河西门店", "门店", 500000.0, 200, "成龙"));
        data.add(new TreeReportData(4, "甄子丹", "销售员", 500000.0, 200, "甄子丹"));

        // 华南区域
        data.add(new TreeReportData(1, "华南区域", "区域", 2650000.0, 1150, "陈红"));
        data.add(new TreeReportData(2, "广州分公司", "城市", 1600000.0, 700, "林青"));
        data.add(new TreeReportData(3, "天河门店", "门店", 950000.0, 420, "郭靖"));
        data.add(new TreeReportData(4, "黄蓉", "销售员", 550000.0, 240, "黄蓉"));
        data.add(new TreeReportData(4, "杨过", "销售员", 400000.0, 180, "杨过"));
        data.add(new TreeReportData(3, "珠江门店", "门店", 650000.0, 280, "小龙女"));
        data.add(new TreeReportData(4, "张无忌", "销售员", 650000.0, 280, "张无忌"));

        data.add(new TreeReportData(2, "深圳分公司", "城市", 1050000.0, 450, "周星驰"));
        data.add(new TreeReportData(3, "南山门店", "门店", 600000.0, 250, "刘德华"));
        data.add(new TreeReportData(4, "张学友", "销售员", 600000.0, 250, "张学友"));
        data.add(new TreeReportData(3, "福田门店", "门店", 450000.0, 200, "郭富城"));
        data.add(new TreeReportData(4, "黎明", "销售员", 450000.0, 200, "黎明"));

        return data;
    }
}
