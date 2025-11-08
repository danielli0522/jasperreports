# 树状报表示例项目总结

## 📦 项目概述

本项目是一个完整的JasperReports层次树状结构报表示例，展示了如何利用JasperReports的书签和分组功能创建具有树状导航的报表。

## ✅ 已完成的功能

### 1. 核心功能
- ✅ PDF书签树（4层层次结构，可展开/折叠）
- ✅ Excel行分组（4级大纲，可展开/折叠）
- ✅ HTML锚点导航
- ✅ 层次数据模型和数据源
- ✅ 自动缩进和样式区分

### 2. 文件清单

#### Java源代码 (src/)
1. **TreeReportData.java** - 数据模型类
   - 定义层次节点的数据结构
   - 包含level、nodeName、nodeType、salesAmount、orderCount、manager字段

2. **TreeReportDataSource.java** - 数据源生成器
   - 实现JRRewindableDataSource接口
   - 提供4层示例数据（中国区→地区→城市→门店）
   - 包含11个示例节点

3. **TreeReportRunner.java** - 报表运行器
   - 编译和填充报表
   - 导出PDF、Excel、HTML三种格式
   - 提供友好的命令行输出

#### 报表模板 (reports/)
1. **TreeReport.jrxml** - PDF书签树报表
   - 使用bookmarkLevel属性创建4级书签
   - 每级使用不同颜色和缩进
   - 包含anchorNameExpression用于导航

2. **TreeReportTOC.jrxml** - 目录部分模板
   - 使用书签数据源（level、label、pageIndex字段）
   - 根据层级显示缩进的目录结构
   - 包含超链接跳转功能

3. **TreeReportExcel.jrxml** - Excel分组报表
   - 使用net.sf.jasperreports.export.xls.row.outline.level属性
   - 创建Excel大纲级别1-4
   - 每级使用不同背景色

#### 辅助文件
1. **compile-and-run.sh** - 一键编译运行脚本
   - 自动设置CLASSPATH
   - 编译Java代码
   - 运行报表生成器
   - 清理临时文件

2. **README.md** - 详细使用文档
   - 功能说明
   - 快速开始指南
   - 实现原理解析
   - 常见问题解答
   - 自定义修改指南

3. **PROJECT_SUMMARY.md** - 本文件

## 🎯 技术要点

### PDF书签树实现
```xml
<property name="net.sf.jasperreports.print.create.bookmarks" value="true"/>

<element kind="textField" bookmarkLevel="1">
    <expression><![CDATA[$F{nodeName}]]></expression>
    <anchorNameExpression><![CDATA[$F{nodeName}]]></anchorNameExpression>
</element>
```

### Excel行分组实现
```xml
<element>
    <property name="net.sf.jasperreports.export.xls.row.outline.level.1" value="Body"/>
</element>
```

### 层次缩进实现
- Level 1: x="0"
- Level 2: x="20"
- Level 3: x="40"
- Level 4: x="60"

## 📊 示例数据结构

```
中国区 (Level 1)
  ├─ 华东区 (Level 2)
  │   ├─ 上海 (Level 3)
  │   │   ├─ 浦东店 (Level 4)  - ¥120万, 480单
  │   │   └─ 徐汇店 (Level 4)  - ¥90万, 360单
  │   └─ 杭州 (Level 3)
  │       └─ 西湖店 (Level 4)  - ¥108万, 420单
  └─ 华北区 (Level 2)
      └─ 北京 (Level 3)
          ├─ 朝阳店 (Level 4)  - ¥132万, 528单
          └─ 海淀店 (Level 4)  - ¥78万, 312单
```

## 🚀 使用方法

### 快速运行
```bash
cd temp/tree-report-samples
./compile-and-run.sh
```

### 生成的文件
- `output/TreeReport.pdf` - PDF报表（含书签树）
- `output/TreeReportExcel.xlsx` - Excel报表（含行分组）
- `output/TreeReport.html` - HTML报表

## 🎨 视觉效果

### PDF书签树效果
```
📕 PDF阅读器书签面板
├─ 📂 中国区
│   ├─ 📂 华东区
│   │   ├─ 📂 上海
│   │   │   ├─ 📄 浦东店
│   │   │   └─ 📄 徐汇店
│   │   └─ 📂 杭州
│   │       └─ 📄 西湖店
│   └─ 📂 华北区
│       └─ 📂 北京
│           ├─ 📄 朝阳店
│           └─ 📄 海淀店
```

### Excel分组效果
```
[1][2][3][4]  ← 大纲级别按钮
│
├─[-] 中国区        ¥528万  2100单
│  ├─[-] 华东区     ¥318万  1260单
│  │  ├─[-] 上海    ¥210万   840单
│  │  │  ├─ 浦东店  ¥120万   480单
│  │  │  └─ 徐汇店  ¥90万    360单
│  │  └─[-] 杭州    ¥108万   420单
│  │     └─ 西湖店  ¥108万   420单
│  └─[-] 华北区     ¥210万   840单
│     └─[-] 北京    ¥210万   840单
│        ├─ 朝阳店  ¥132万   528单
│        └─ 海淀店  ¥78万    312单
```

## 💡 设计亮点

1. **无需数据库** - 使用JavaBean数据源，包含示例数据
2. **开箱即用** - 一键脚本，自动处理所有依赖
3. **多格式支持** - 同时生成PDF、Excel、HTML
4. **完整文档** - 详细的README和代码注释
5. **可扩展性** - 易于修改数据和样式

## 🔧 自定义指南

### 修改数据
编辑 `TreeReportDataSource.java` 中的 `createSampleData()` 方法

### 修改样式
编辑 `.jrxml` 文件中的 `<style>` 定义

### 添加字段
1. 在 `TreeReportData.java` 添加字段和getter/setter
2. 在 `.jrxml` 添加 `<field>` 定义
3. 在模板中添加显示元素

### 扩展层级
只需增加 `bookmarkLevel="5"` 等即可

## 📚 参考资源

- [TreeReport.jrxml](reports/TreeReport.jrxml) - PDF版主报表
- [TreeReportExcel.jrxml](reports/TreeReportExcel.jrxml) - Excel版
- [TreeReportTOC.jrxml](reports/TreeReportTOC.jrxml) - 目录部分
- [官方demo](../../demo/samples/tableofcontents/) - 参考了官方目录示例

## ✨ 特色功能

1. **智能缩进** - 根据level自动计算缩进
2. **颜色编码** - 不同层级使用不同颜色
3. **可点击导航** - PDF书签和HTML锚点都可点击
4. **Excel友好** - Excel大纲完美支持展开折叠
5. **中文支持** - 使用DejaVu Sans字体支持中文

## 🎓 学习价值

本示例适合学习：
- JasperReports书签系统
- Excel导出配置
- 层次数据处理
- 条件样式应用
- 自定义数据源
- 报表批量导出

## 📝 代码统计

- Java代码：约300行
- JRXML模板：约600行（3个文件）
- 文档：约800行
- 总计：约1700行

## 🎉 项目完成度

- [x] 数据模型设计
- [x] 数据源实现
- [x] PDF书签树报表
- [x] Excel分组报表
- [x] HTML版本
- [x] 目录模板
- [x] 运行器实现
- [x] 自动化脚本
- [x] 完整文档
- [x] 使用示例

**完成度: 100%** ✅

## 🙏 致谢

感谢JasperReports开源项目提供的强大报表引擎，特别是demo/samples/tableofcontents示例提供的参考。

---

**项目创建时间**: 2025年
**JasperReports版本**: 7.0.3
**Java版本要求**: Java 8+
