# JasperReports 销售区域层次分析报表

这是一个完整的JasperReports销售区域层次分析报表示例，展示了如何创建具有4级层次结构的树型报表。

## 📋 功能特性

### 🌳 树型层次结构
- ✅ **4级层次**: 大区 → 省份 → 城市 → 门店
- ✅ **多格式输出**: PDF书签、Excel大纲、HTML锚点
- ✅ **智能缩进**: 根据层级自动调整显示位置
- ✅ **视觉区分**: 不同层级使用不同样式和颜色

### 📊 数据分析
- ✅ **销售指标**: 销售额、目标额、完成率
- ✅ **运营数据**: 门店数量、员工数量
- ✅ **管理信息**: 区域负责人、区域编码
- ✅ **统计汇总**: 自动计算各层级统计数据

### 📄 多格式输出
1. **PDF格式** (推荐)
   - 可展开/折叠的书签导航
   - 点击书签直接跳转到对应内容
   - 适合正式报告和文档存档

2. **Excel格式**
   - 支持Excel大纲功能
   - 可展开/折叠层级数据
   - 支持数据分析和图表制作

3. **HTML格式**
   - 锚点导航功能
   - 浏览器友好的显示效果
   - 适合网页展示和移动端查看

## 📁 项目结构

```
sales-hierarchy/
├── src/
│   ├── SalesRegionData.java           # 数据模型类
│   ├── SalesHierarchyDataSource.java  # 数据源类
│   └── SalesHierarchyReportRunner.java # 报表生成器
├── reports/
│   └── SalesHierarchyReport.jrxml     # 报表模板
├── output/                            # 生成文件目录
├── compile-and-run.sh                 # 编译运行脚本
├── pom.xml                           # Maven配置文件
└── README.md                         # 说明文档
```

## 🚀 快速开始

### 方法1: 使用脚本（推荐）

```bash
cd demo/samples/sales-hierarchy
./compile-and-run.sh
```

### 方法2: 使用Maven

```bash
cd demo/samples/sales-hierarchy
mvn clean compile exec:java
```

### 方法3: 手动编译运行

```bash
cd demo/samples/sales-hierarchy

# 编译Java代码
javac -cp ".:../../../dist/jasperreports-7.0.3.jar:../../../lib/*" -d . src/*.java

# 运行报表生成器
java -cp ".:../../../dist/jasperreports-7.0.3.jar:../../../lib/*:../../../ext/*/target/*:." \
     net.sf.jasperreports.samples.saleshierarchy.SalesHierarchyReportRunner
```

## 📊 数据结构

### 层次结构
```
Level 1: 大区 (华东、华北、华南、西南)
  ├─ Level 2: 省份 (江苏、浙江、上海等)
  │   ├─ Level 3: 城市 (南京、苏州、杭州等)
  │   │   ├─ Level 4: 门店 (朝阳大悦城店、西湖店等)
```

### 数据字段
- **level**: 层级级别 (1-4)
- **regionCode**: 区域编码 (如: CN-01-01-01)
- **regionName**: 区域名称
- **regionType**: 区域类型 (大区/省份/城市/门店)
- **salesAmount**: 销售额
- **targetAmount**: 目标销售额
- **achievementRate**: 完成率
- **storeCount**: 门店数量
- **employeeCount**: 员工数量
- **managerName**: 负责人姓名

## 🎯 核心技术实现

### PDF书签树实现

```xml
<!-- 启用书签创建 -->
<property name="net.sf.jasperreports.print.create.bookmarks" value="true"/>

<!-- Level 1 书签 -->
<element kind="textField" bookmarkLevel="1">
    <expression><![CDATA[$F{regionName}]]></expression>
    <anchorNameExpression><![CDATA["region_" + $F{regionCode}]]></anchorNameExpression>
</element>
```

### Excel大纲分组实现

```xml
<!-- Level 1 大纲 -->
<property name="net.sf.jasperreports.export.xls.row.outline.level.1" value="Body"/>

<!-- Level 2 大纲 -->
<property name="net.sf.jasperreports.export.xls.row.outline.level.2" value="Body"/>
```

### 层次缩进实现

```xml
<!-- Level 1: 无缩进 -->
<element x="5" width="195"/>

<!-- Level 2: 缩进20px -->
<element x="25" width="175"/>

<!-- Level 3: 缩进40px -->
<element x="45" width="155"/>

<!-- Level 4: 缩进60px -->
<element x="65" width="135"/>
```

## 📖 使用说明

### PDF报表查看
1. 使用PDF阅读器打开 `output/SalesHierarchyReport.pdf`
2. 查看左侧书签面板（需要开启书签视图）
3. 点击 ▶ 符号展开/折叠层级
4. 点击书签名称跳转到对应区域

### Excel报表查看
1. 使用Excel打开 `output/SalesHierarchyReport.xlsx`
2. 查看左侧的大纲符号 [1][2][3][4]
3. 点击 +/- 符号展开/折叠数据
4. 使用数字按钮快速展开到指定级别

### HTML报表查看
1. 在浏览器中打开 `output/SalesHierarchyReport.html`
2. 点击区域名称进行页面内跳转
3. 使用浏览器的搜索功能查找特定区域

## 🔧 自定义配置

### 修改层级数据

编辑 `SalesHierarchyDataSource.java` 中的 `createSampleData()` 方法：

```java
// 添加新的大区
data.add(new SalesRegionData(
    1, "CN-05", "西北大区", "大区", null,
    185000000.0, 45, 280, 200000000.0, "赵志明", "西北区域总负责人"
));
```

### 修改样式定义

编辑 `SalesHierarchyReport.jrxml` 中的样式部分：

```xml
<style name="Level1"
       fontName="DejaVu Sans"
       fontSize="14.0"
       bold="true"
       forecolor="#1B4F72"
       backcolor="#E8F6F3"/>
```

### 添加新的层级

1. 在数据源中添加 `level = 5` 的数据
2. 在JRXML中添加Level 5的元素定义
3. 设置 `bookmarkLevel="5"` 和对应的Excel大纲级别

## 📈 扩展功能建议

### 可以添加的功能：

1. **动态数据源**: 从数据库或API获取真实数据
2. **条件样式**: 根据完成率动态改变颜色
3. **图表集成**: 添加销售趋势图表
4. **交互式过滤**: 添加区域筛选功能
5. **多语言支持**: 支持中英文切换
6. **邮件发送**: 自动发送报表到指定邮箱
7. **定时生成**: 支持定时任务自动生成报表

### 性能优化建议：

1. **数据预排序**: 按层级预先排序数据
2. **分页处理**: 大数据量时采用分页策略
3. **缓存机制**: 缓存编译后的报表模板
4. **异步处理**: 采用异步方式生成报表

## 🐛 常见问题

### Q1: 编译失败，提示找不到类
**A**: 检查JasperReports JAR包是否正确添加到类路径中

### Q2: PDF中看不到书签
**A**: 确保：
- 启用了书签创建属性
- 使用支持书签的PDF阅读器（如Adobe Reader）
- 开启了书签面板视图

### Q3: Excel大纲功能不工作
**A**: 检查：
- 使用xlsx格式（不是xls）
- 正确设置了大纲级别属性
- Excel版本支持大纲功能

### Q4: 层次显示不正确
**A**: 验证：
- 数据按正确顺序排列
- bookmarkLevel数值正确
- printWhenExpression条件正确

## 📞 技术支持

如有问题，请参考：
1. [JasperReports官方文档](https://jasperreports.sourceforge.net/)
2. 项目中的其他示例：`demo/samples/tree/`
3. GitHub Issues 和社区论坛

---

**祝您使用愉快！** 🎉

*本示例基于JasperReports 7.0.3版本开发*