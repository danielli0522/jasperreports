# 交互式 HTML 层级报表示例

## 项目简介

本示例展示如何使用 JasperReports 生成**完全交互式的 HTML 层级报表**，支持：

✅ **层级折叠/展开** - 点击一级节点可展开/折叠子节点
✅ **实时搜索过滤** - 输入关键词即时过滤数据
✅ **数据高亮显示** - 自动高亮高销售额数据
✅ **动画效果** - 流畅的展开/折叠动画
✅ **统计信息** - 实时显示可见/总计数据条数
✅ **元素 UUID 追踪** - 通过 `data-eluuid` 实现精确控制
✅ **响应式设计** - 适配各种屏幕尺寸
✅ **无第三方依赖** - 纯原生 JavaScript 实现

---

## 快速开始

### 1. 运行示例

```bash
# 进入 tree sample 目录
cd demo/samples/tree

# 添加执行权限
chmod +x run-interactive-html.sh

# 运行脚本
./run-interactive-html.sh
```

### 2. 查看结果

脚本运行成功后，会自动在浏览器中打开：
```
output/TreeReport_Interactive.html
```

---

## 项目结构

```
demo/samples/tree/
├── reports/
│   └── TreeReportHTML.jrxml              # HTML 专用报表模板
├── src/
│   ├── TreeReportData.java               # 数据模型
│   ├── TreeReportDataSource.java         # 数据源
│   └── InteractiveHtmlTreeRunner.java    # 主运行器
├── output/
│   ├── TreeReport_Base.html              # 基础 HTML（JasperReports 原生输出）
│   └── TreeReport_Interactive.html       # 完整交互式 HTML
├── run-interactive-html.sh               # 启动脚本
└── INTERACTIVE_HTML_README.md            # 本文档
```

---

## 核心技术实现

### 1. JRXML 配置

#### 启用元素 UUID（关键配置）

```xml
<jasperReport name="TreeReportHTML" ...>
    <!-- 启用元素 UUID：为每个元素生成唯一标识 -->
    <property name="net.sf.jasperreports.export.html.include.element.uuid" value="true"/>

    <!-- 内嵌图片：避免外部文件依赖 -->
    <property name="net.sf.jasperreports.export.html.embed.image" value="true"/>
</jasperReport>
```

#### 添加自定义属性

```xml
<!-- 一级节点：可折叠 -->
<element kind="textField" uuid="level1-name">
    <property name="data-level" value="1"/>
    <property name="data-group-id"><![CDATA[$V{groupId}]]></property>
    <expression><![CDATA["▼ " + $F{nodeName}]]></expression>
</element>

<!-- 二级节点：子节点 -->
<element kind="textField" uuid="level2-name">
    <property name="data-level" value="2"/>
    <property name="data-parent-id"><![CDATA["group_" + ($V{REPORT_COUNT} - 1)]]></property>
    <expression><![CDATA["  • " + $F{nodeName}]]></expression>
</element>
```

### 2. Java HTML 导出配置

```java
HtmlExporter exporter = new HtmlExporter();

// 关键配置
SimpleHtmlReportConfiguration reportConfig = new SimpleHtmlReportConfiguration();
reportConfig.setIncludeElementUUID(true);  // ✓ 必须启用
reportConfig.setEmbedImage(true);          // ✓ 内嵌图片
reportConfig.setBorderCollapse("collapse"); // ✓ 表格边框合并

exporter.setConfiguration(reportConfig);
```

### 3. JavaScript 交互逻辑

#### 核心类：InteractiveTreeReport

```javascript
class InteractiveTreeReport {
    constructor() {
        this.rows = [];
        this.groupStates = new Map();  // 存储展开/折叠状态
        this.init();
    }

    // 1. 解析报表结构
    parseReportStructure() {
        // 识别一级节点（data-level="1"）
        // 为子节点添加 data-parent-id
    }

    // 2. 绑定事件
    bindEvents() {
        // 点击展开/折叠
        // 搜索过滤
        // 高亮切换
    }

    // 3. 切换分组
    toggleGroup(groupRow) {
        const groupId = groupRow.getAttribute('data-group-id');
        const children = document.querySelectorAll(`tr[data-parent-id="${groupId}"]`);

        // 添加/删除 collapsed-row 类
        // 更新图标（▼ ⇄ ▶）
    }

    // 4. 搜索过滤
    handleSearch(keyword) {
        // 匹配节点名称
        // 高亮匹配文本
        // 隐藏不匹配行
    }
}
```

---

## 功能详解

### 1. 层级折叠/展开

**实现原理：**
- 一级节点添加 `data-group-id` 属性
- 子节点添加 `data-parent-id` 属性指向父节点
- 点击时查找所有 `data-parent-id` 匹配的子节点
- 通过 CSS 类 `collapsed-row` 控制显示/隐藏

**使用方法：**
- 点击一级节点（蓝色背景行）展开/折叠
- 点击"全部展开"按钮展开所有分组
- 点击"全部折叠"按钮折叠所有分组

### 2. 实时搜索过滤

**实现原理：**
```javascript
handleSearch(keyword) {
    this.rows.forEach(row => {
        const nameCell = row.querySelector('td:first-child');
        const text = nameCell.textContent.toLowerCase();

        if (text.includes(keyword.toLowerCase())) {
            row.style.display = '';  // 显示
            // 高亮匹配文本
            nameCell.innerHTML = text.replace(
                new RegExp(`(${keyword})`, 'gi'),
                '<span class="search-match">$1</span>'
            );
        } else {
            row.style.display = 'none';  // 隐藏
        }
    });
}
```

**使用方法：**
- 在搜索框中输入关键词（如"上海"）
- 自动过滤并高亮匹配行
- 点击"清除"按钮重置搜索

### 3. 数据高亮

**实现原理：**
```javascript
applyHighlight() {
    this.rows.forEach(row => {
        const salesCell = row.querySelector('td[uuid*="sales"]');
        if (salesCell) {
            const value = parseFloat(salesCell.textContent.replace(/[^0-9.]/g, ''));

            if (value >= 1000000) {  // 销售额 >= 100万
                row.classList.add('highlight-row');  // 添加黄色高亮
            }
        }
    });
}
```

**使用方法：**
- 勾选"高亮高销售额"复选框
- 销售额 >= ¥100万的行自动黄色高亮
- 取消勾选清除高亮

### 4. 元素 UUID 追踪

**生成的 HTML 结构：**
```html
<tr data-level="1" data-group-id="group_0">
    <td uuid="level1-name-uuid123">华东区域</td>
    <td>区域</td>
    <td data-eluuid="e4f8a3b2-1234-5678">¥2,850,000.00</td>
</tr>

<tr data-level="2" data-parent-id="group_0">
    <td uuid="level2-name-uuid456">  • 上海分公司</td>
    <td>城市</td>
    <td data-eluuid="a1b2c3d4-5678-90ab">¥1,500,000.00</td>
</tr>
```

**应用场景：**
- 前端与后端的元素映射
- 点击钻取到明细数据
- 数据追踪和审计
- 动态数据更新

---

## 扩展功能示例

### 1. 添加导出功能

```javascript
class InteractiveTreeReport {
    // ... 现有代码 ...

    exportToCSV() {
        const rows = [];

        // 收集可见行数据
        this.rows.forEach(row => {
            if (row.style.display !== 'none' && !row.classList.contains('collapsed-row')) {
                const cells = row.querySelectorAll('td');
                const rowData = Array.from(cells).map(cell => cell.textContent.trim());
                rows.push(rowData.join(','));
            }
        });

        // 生成 CSV
        const csv = rows.join('\\n');
        const blob = new Blob([csv], { type: 'text/csv' });
        const url = URL.createObjectURL(blob);

        // 下载
        const a = document.createElement('a');
        a.href = url;
        a.download = 'report.csv';
        a.click();
    }
}

// 添加导出按钮
<button onclick="report.exportToCSV()">导出 CSV</button>
```

### 2. 添加钻取功能

```javascript
class InteractiveTreeReport {
    // ... 现有代码 ...

    bindEvents() {
        // 现有事件绑定 ...

        // 数值单元格点击钻取
        document.querySelectorAll('td[data-eluuid]').forEach(cell => {
            cell.addEventListener('click', (e) => {
                const uuid = e.target.getAttribute('data-eluuid');
                const value = e.target.textContent.trim();

                // 调用后端 API 获取明细
                fetch('/api/drill-down', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ uuid, value })
                })
                .then(response => response.json())
                .then(data => {
                    // 显示明细数据弹窗
                    this.showDetailModal(data);
                });
            });
        });
    }

    showDetailModal(data) {
        // 实现弹窗显示逻辑
        const modal = document.createElement('div');
        modal.className = 'modal';
        modal.innerHTML = `
            <div class="modal-content">
                <h3>明细数据</h3>
                <pre>${JSON.stringify(data, null, 2)}</pre>
                <button onclick="this.parentElement.parentElement.remove()">关闭</button>
            </div>
        `;
        document.body.appendChild(modal);
    }
}
```

### 3. 添加图表联动

```javascript
class InteractiveTreeReport {
    // ... 现有代码 ...

    updateChart() {
        // 收集当前可见数据
        const visibleData = [];

        this.rows.forEach(row => {
            if (row.getAttribute('data-level') === '1' &&
                row.style.display !== 'none') {
                const name = row.querySelector('td:first-child').textContent;
                const sales = parseFloat(
                    row.querySelector('td[uuid*="sales"]').textContent.replace(/[^0-9.]/g, '')
                );
                visibleData.push({ name, sales });
            }
        });

        // 使用 Chart.js 或 ECharts 绘制图表
        this.renderChart(visibleData);
    }

    renderChart(data) {
        // 使用图表库绘制
        // ...
    }
}
```

---

## 性能优化建议

### 1. 大数据量处理（>1000 行）

```javascript
class InteractiveTreeReport {
    constructor() {
        // 使用虚拟滚动
        this.virtualScrollEnabled = true;
        this.viewportSize = 50;  // 只渲染 50 行
        this.scrollTop = 0;
    }

    initVirtualScroll() {
        const container = document.querySelector('.report-container');

        container.addEventListener('scroll', () => {
            this.scrollTop = container.scrollTop;
            this.renderVisibleRows();
        });
    }

    renderVisibleRows() {
        const startIndex = Math.floor(this.scrollTop / this.rowHeight);
        const endIndex = startIndex + this.viewportSize;

        this.rows.forEach((row, index) => {
            if (index >= startIndex && index < endIndex) {
                row.style.display = '';
            } else {
                row.style.display = 'none';
            }
        });
    }
}
```

### 2. 搜索防抖

```javascript
class InteractiveTreeReport {
    bindEvents() {
        const searchInput = document.getElementById('searchInput');

        let debounceTimer;
        searchInput.addEventListener('input', (e) => {
            clearTimeout(debounceTimer);

            // 300ms 后执行搜索
            debounceTimer = setTimeout(() => {
                this.handleSearch(e.target.value);
            }, 300);
        });
    }
}
```

### 3. 使用 CSS Transform 优化动画

```css
/* 不推荐：使用 display */
tr.collapsed-row {
    display: none;
}

/* 推荐：使用 transform */
tr.collapsed-row {
    transform: scaleY(0);
    height: 0;
    opacity: 0;
    transition: all 0.3s;
}

tr.expanded-row {
    transform: scaleY(1);
    height: auto;
    opacity: 1;
    transition: all 0.3s;
}
```

---

## 与其他导出格式对比

| 特性 | HTML (本示例) | Excel | PDF |
|------|--------------|-------|-----|
| 层级折叠 | ✅ 完全交互式 | ✅ 原生支持 | ⚠️ 仅书签导航 |
| 搜索过滤 | ✅ 实时搜索 | ✅ 需手动 | ❌ 不支持 |
| 数据高亮 | ✅ 动态高亮 | ✅ 条件格式 | ⚠️ 静态高亮 |
| 响应式 | ✅ 自适应 | ❌ 固定尺寸 | ❌ 固定尺寸 |
| 动画效果 | ✅ 流畅动画 | ❌ 无动画 | ❌ 无动画 |
| 集成性 | ✅ Web 应用 | ⚠️ 需下载 | ⚠️ 需下载 |
| 打印 | ✅ 支持 | ✅ 支持 | ✅ 最佳 |
| 离线使用 | ✅ 单文件 | ✅ 单文件 | ✅ 单文件 |

---

## 常见问题

### Q1: 如何修改高亮阈值？

**A:** 编辑 `InteractiveHtmlTreeRunner.java` 中的 `applyHighlight()` 方法：

```javascript
applyHighlight() {
    this.rows.forEach(row => {
        const salesCell = row.querySelector('td[uuid*="sales"]');
        if (salesCell) {
            const value = parseFloat(salesCell.textContent.replace(/[^0-9.]/g, ''));

            // 修改这里的阈值
            if (value >= 500000) {  // 改为 50万
                row.classList.add('highlight-row');
            }
        }
    });
}
```

### Q2: 如何添加更多层级（如 5 级、6 级）？

**A:**
1. 在 `TreeReportHTML.jrxml` 中添加 Level 5、Level 6 的元素定义
2. 在 `parseReportStructure()` 中添加对应的层级识别逻辑
3. 在 CSS 中添加对应的样式

### Q3: 如何实现多列排序？

**A:** 添加排序功能：

```javascript
class InteractiveTreeReport {
    sortByColumn(columnIndex, direction = 'asc') {
        const tbody = document.querySelector('table tbody');
        const rows = Array.from(tbody.querySelectorAll('tr'));

        rows.sort((a, b) => {
            const aValue = a.cells[columnIndex].textContent.trim();
            const bValue = b.cells[columnIndex].textContent.trim();

            // 数值比较
            const aNum = parseFloat(aValue.replace(/[^0-9.]/g, ''));
            const bNum = parseFloat(bValue.replace(/[^0-9.]/g, ''));

            if (!isNaN(aNum) && !isNaN(bNum)) {
                return direction === 'asc' ? aNum - bNum : bNum - aNum;
            }

            // 字符串比较
            return direction === 'asc'
                ? aValue.localeCompare(bValue)
                : bValue.localeCompare(aValue);
        });

        // 重新添加到 tbody
        rows.forEach(row => tbody.appendChild(row));
    }
}

// 添加排序按钮到列头
<th onclick="report.sortByColumn(2, 'desc')">销售额 ↓</th>
```

### Q4: 如何部署到生产环境？

**A:**
1. **后端 Java Servlet：**
```java
@WebServlet("/report/interactive-tree")
public class InteractiveTreeReportServlet extends HttpServlet {
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // 编译报表
        JasperReport report = JasperCompileManager.compileReport("TreeReportHTML.jrxml");

        // 填充数据
        List<TreeReportData> data = getDataFromDatabase();
        JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(data);
        JasperPrint jasperPrint = JasperFillManager.fillReport(report, new HashMap<>(), dataSource);

        // 导出 HTML
        HtmlExporter exporter = new HtmlExporter();
        SimpleHtmlReportConfiguration config = new SimpleHtmlReportConfiguration();
        config.setIncludeElementUUID(true);

        exporter.setConfiguration(config);
        exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
        exporter.setExporterOutput(new SimpleHtmlExporterOutput(response.getWriter()));
        exporter.exportReport();
    }
}
```

2. **前端集成：**
```html
<!-- 在 Web 应用中嵌入 -->
<iframe src="/report/interactive-tree" width="100%" height="800px"></iframe>
```

---

## 技术栈

- **JasperReports 7.0.1** - 报表引擎
- **Java 8+** - 后端运行环境
- **Vanilla JavaScript (ES6)** - 前端交互逻辑
- **CSS3** - 样式和动画
- **HTML5** - 报表展示

---

## 许可证

本示例遵循 JasperReports 的 LGPL v3 许可证。

---

## 贡献

欢迎提交 Issue 和 Pull Request！

---

## 相关文档

- [JasperReports 官方文档](https://community.jaspersoft.com/documentation)
- [HTML 导出配置](https://jasperreports.sourceforge.net/api/net/sf/jasperreports/export/HtmlReportConfiguration.html)
- [元素 UUID 属性](https://jasperreports.sourceforge.net/config.reference.html#net.sf.jasperreports.export.html.include.element.uuid)
- [Tree Sample README](README.md)

---

## 联系方式

如有问题，请通过 GitHub Issues 联系。

**生成时间：** 2025-11-08
**JasperReports 版本：** 7.0.1
