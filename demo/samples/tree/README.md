# JasperReports 树状报表示例

这是一个完整的JasperReports层次树状结构报表示例，展示了如何创建具有可展开/折叠功能的树状报表。

## 📋 功能特性

### 1. PDF书签树（⭐ 推荐）
- ✅ 4级层次结构书签
- ✅ PDF阅读器中可展开/折叠的导航树
- ✅ 点击书签直接跳转到对应内容
- ✅ 根据层级使用不同颜色和字体

### 2. Excel行分组
- ✅ Excel大纲级别1-4
- ✅ 在Excel中可展开/折叠各级数据
- ✅ 保留层次缩进
- ✅ 根据层级使用不同背景色

### 3. HTML锚点导航
- ✅ 锚点链接支持
- ✅ 页面内跳转

## 📁 文件结构

```
tree-report-samples/
├── src/
│   ├── TreeReportData.java           # 数据模型类
│   ├── TreeReportDataSource.java     # 数据源生成器（包含示例数据）
│   └── TreeReportRunner.java         # 报表运行器
├── reports/
│   ├── TreeReport.jrxml              # PDF书签树报表模板
│   ├── TreeReportTOC.jrxml           # 目录部分模板
│   └── TreeReportExcel.jrxml         # Excel分组报表模板
├── output/                            # 生成的报表文件（运行后创建）
│   ├── TreeReport.pdf
│   ├── TreeReportExcel.xlsx
│   └── TreeReport.html
├── compile-and-run.sh                 # 一键编译运行脚本
└── README.md                          # 本文件
```

## 🚀 快速开始

### 方法1: 使用脚本（推荐）

```bash
cd temp/tree-report-samples
./compile-and-run.sh
```

### 方法2: 手动运行

```bash
cd temp/tree-report-samples

# 1. 编译Java代码
javac -cp ".:../../dist/jasperreports-7.0.3.jar:../../lib/*" -d . src/*.java

# 2. 运行报表生成器
java -cp ".:../../dist/jasperreports-7.0.3.jar:../../lib/*:../../ext/*/target/*" TreeReportRunner

# 3. 查看生成的报表
open output/TreeReport.pdf  # macOS
# xdg-open output/TreeReport.pdf  # Linux
# start output\TreeReport.pdf  # Windows
```

## 📊 数据结构

示例使用4层销售组织层次结构：

```
Level 1: 中国区
  ├─ Level 2: 华东区
  │   ├─ Level 3: 上海
  │   │   ├─ Level 4: 浦东店
  │   │   └─ Level 4: 徐汇店
  │   └─ Level 3: 杭州
  │       └─ Level 4: 西湖店
  └─ Level 2: 华北区
      └─ Level 3: 北京
          ├─ Level 4: 朝阳店
          └─ Level 4: 海淀店
```

每个节点包含：
- **level**: 层次级别 (1-4)
- **nodeName**: 节点名称
- **nodeType**: 节点类型（大区/地区/城市/门店）
- **salesAmount**: 销售额
- **orderCount**: 订单数量
- **manager**: 负责人

## 🎯 核心实现原理

### 1. PDF书签树实现

在JRXML中使用 `bookmarkLevel` 属性：

```xml
<!-- 启用书签创建 -->
<property name="net.sf.jasperreports.print.create.bookmarks" value="true"/>

<!-- Level 1 书签 -->
<element kind="textField" bookmarkLevel="1">
    <expression><![CDATA[$F{nodeName}]]></expression>
    <anchorNameExpression><![CDATA[$F{nodeName}]]></anchorNameExpression>
</element>

<!-- Level 2 书签 -->
<element kind="textField" bookmarkLevel="2">
    <expression><![CDATA[$F{nodeName}]]></expression>
    <anchorNameExpression><![CDATA[$F{nodeName}]]></anchorNameExpression>
</element>
```

**关键点**：
- `bookmarkLevel`: 指定书签层级（1, 2, 3, 4...）
- `anchorNameExpression`: 设置锚点名称，用于导航
- 层级关系由bookmarkLevel的数字自动建立

### 2. Excel行分组实现

使用 `net.sf.jasperreports.export.xls.row.outline.level.X` 属性：

```xml
<!-- Level 1 开始 -->
<element>
    <property name="net.sf.jasperreports.export.xls.row.outline.level.1" value="Body"/>
</element>

<!-- Level 2 开始 -->
<element>
    <property name="net.sf.jasperreports.export.xls.row.outline.level.2" value="Body"/>
</element>
```

**关键点**：
- Excel支持1-7级大纲
- `value="Body"` 表示该行属于该级别的主体
- Excel会自动在左侧添加展开/折叠按钮

### 3. 视觉层次表示

使用缩进和样式区分层级：

```xml
<!-- Level 1: 无缩进，深色背景 -->
<element x="0" mode="Opaque" backcolor="#E0E0FF"/>

<!-- Level 2: 缩进20px -->
<element x="20"/>

<!-- Level 3: 缩进40px -->
<element x="40"/>

<!-- Level 4: 缩进60px -->
<element x="60"/>
```

## 📖 使用说明

### PDF报表查看

1. 使用PDF阅读器打开 `output/TreeReport.pdf`
2. 查看左侧书签面板（通常需要点击侧边栏图标）
3. 点击书签前的 ▶ 符号展开/折叠子层级
4. 点击书签名称跳转到对应内容

**效果示意**：
```
📕 PDF书签面板
  ├─ 📂 中国区          [点击展开]
  │   ├─ 📂 华东区      [点击展开]
  │   │   ├─ 📂 上海    [点击展开]
  │   │   │   ├─ 📄 浦东店
  │   │   │   └─ 📄 徐汇店
  │   │   └─ 📂 杭州
  │   └─ 📂 华北区
  └─ ...
```

### Excel报表查看

1. 使用Excel打开 `output/TreeReportExcel.xlsx`
2. 查看左侧的分组符号（1 2 3 4 数字按钮 和 +/- 符号）
3. 点击 + 展开，点击 - 折叠
4. 点击数字按钮快速展开到指定级别

**效果示意**：
```
Excel左侧：
[1][2][3][4]
│
├─[-] 中国区
│  ├─[-] 华东区
│  │  ├─[-] 上海
│  │  │  ├─ 浦东店
│  │  │  └─ 徐汇店
│  │  └─ 杭州
│  └─ 华北区
```

## 🔧 自定义修改

### 修改层次数据

编辑 `TreeReportDataSource.java` 中的 `createSampleData()` 方法：

```java
// 添加新节点
data.add(new TreeReportData(
    1,              // 层级
    "华南区",       // 名称
    "地区",         // 类型
    1500000.0,      // 销售额
    600,            // 订单数
    "张经理"        // 负责人
));
```

### 修改样式

编辑 `.jrxml` 文件中的样式定义：

```xml
<style name="Level1Style"
       fontName="DejaVu Sans"
       fontSize="16.0"
       bold="true"
       forecolor="#000080"      <!-- 字体颜色 -->
       backcolor="#E0E0FF"/>    <!-- 背景色 -->
```

### 添加更多层级

只需在JRXML中添加相应的元素并设置 `bookmarkLevel="5"` 等。

## 💡 技巧和最佳实践

### 1. PDF书签优化

- **命名清晰**: 使用有意义的锚点名称
- **层级一致**: 确保bookmarkLevel连续（1,2,3,4...）
- **避免重复**: 锚点名称应该唯一

### 2. Excel分组优化

- **配色区分**: 不同层级使用不同背景色
- **缩进清晰**: 使用空格或缩进明确层级关系
- **数据对齐**: 数值右对齐，文本左对齐

### 3. 性能优化

- **数据预排序**: 如果数据量大，预先按层级排序
- **减少元素**: 合并相似样式的元素
- **使用缓存**: 在循环外初始化常量

## 🐛 常见问题

### Q1: PDF中看不到书签？
**A**: 确保：
1. 启用了书签创建属性
2. PDF阅读器支持书签（推荐使用Adobe Reader）
3. 已打开书签面板（通常在侧边栏）

### Q2: Excel分组不工作？
**A**: 检查：
1. 是否使用正确的属性名称
2. value是否设置为"Body"
3. 是否使用xlsx格式（不是xls）

### Q3: 层次结构显示不正确？
**A**: 验证：
1. bookmarkLevel数值是否连续
2. 数据是否按正确顺序排列
3. printWhenExpression是否正确

### Q4: 编译失败？
**A**: 确认：
1. CLASSPATH包含所有必需的jar包
2. JasperReports版本匹配
3. Java版本 >= 8

## 📚 参考资源

- [JasperReports官方文档](https://jasperreports.sourceforge.net/)
- [书签功能说明](core/src/main/java/net/sf/jasperreports/engine/JRAnchor.java)
- [Excel导出配置](core/src/main/java/net/sf/jasperreports/engine/export/ooxml/JRXlsxExporter.java)
- [demo/samples/tableofcontents](../../demo/samples/tableofcontents/) - 官方目录示例

## ✨ 扩展功能建议

### 可以尝试添加：

1. **目录页**：使用 `TreeReportTOC.jrxml` 生成带目录的PDF
2. **条件样式**：根据销售额高低动态改变颜色
3. **图表集成**：在各层级添加图表展示
4. **分页控制**：每个一级节点单独分页
5. **导出多格式**：同时导出Word、RTF等格式

## 📝 许可证

本示例基于JasperReports项目，遵循LGPL许可证。

## 🙋 支持

如有问题，请参考：
1. JasperReports官方文档
2. demo/samples目录中的其他示例
3. GitHub Issues

---

**祝您使用愉快！** 🎉
