# 嵌套列头交叉报表示例

## 概述

本示例演示如何在 JasperReports 中创建具有嵌套列头结构的交叉报表。

**报表结构：**
- **一级列组**：年度（2021、2022、2023...）- 动态生成
- **二级列组**：财务指标（收入、支出）- 静态列
- **行组**：产品类别
- **度量值**：金额总和

## 项目结构

```
nestedcrosstab/
├── pom.xml                                    # Maven 项目配置
├── README.md                                  # 本文档
├── data/
│   └── financial_data.csv                     # 示例数据文件
├── reports/
│   └── YearRevenueExpenseReport.jrxml         # 交叉报表模板
├── src/
│   └── NestedCrosstabApp.java                 # 运行程序
└── build/
    └── reports/                               # 生成的报表输出目录
        ├── YearRevenueExpenseReport.jasper    # 编译后的报表
        ├── YearRevenueExpenseReport.jrprint   # 填充后的报表
        ├── YearRevenueExpenseReport.pdf       # PDF 输出
        └── YearRevenueExpenseReport.html      # HTML 输出
```

## 核心技术要点

### 1. 嵌套列组结构

在 JRXML 中，嵌套列组通过在父级 `columnGroup` 内部定义子级 `columnGroup` 实现：

```xml
<!-- 一级列组：年度（动态） -->
<columnGroup name="YearColumn" height="25" totalPosition="End">
    <bucket class="java.lang.Integer">
        <bucketExpression><![CDATA[$F{year}]]></bucketExpression>
    </bucket>
    <crosstabColumnHeader>
        <!-- 年度列头 -->
    </crosstabColumnHeader>

    <!-- 二级列组：财务指标（静态） -->
    <columnGroup name="MetricColumn" height="20">
        <bucket class="java.lang.String">
            <bucketExpression><![CDATA[$F{metricType}]]></bucketExpression>
        </bucket>
        <crosstabColumnHeader>
            <!-- 指标列头 -->
        </crosstabColumnHeader>
    </columnGroup>
</columnGroup>
```

### 2. 数据结构要求

CSV 数据文件必须包含以下字段：

| 字段名 | 类型 | 说明 | 示例值 |
|--------|------|------|--------|
| category | String | 产品类别（行分组） | 电子产品 |
| year | Integer | 年度（一级列分组） | 2021 |
| metricType | String | 指标类型（二级列分组） | 收入 / 支出 |
| value | Double | 金额（度量值） | 250000.00 |

**数据示例：**
```csv
category,year,metricType,value
电子产品,2021,收入,250000.00
电子产品,2021,支出,150000.00
电子产品,2022,收入,320000.00
电子产品,2022,支出,180000.00
```

**关键点：**
- 必须包含所有 category × year × metricType 的组合
- metricType 应包含固定的值："收入"、"支出"
- 数据按 category、year、metricType 排序可获得更好的性能

### 3. 列宽度计算规则

```
一级列头宽度 = 二级列数量 × 单个二级列宽度

示例：
- 二级列：收入(54px) + 支出(54px) = 108px
- 一级列头宽度必须设置为 108px
```

### 4. 列高度叠加规则

```
总表头高度 = 一级列 height + 二级列 height

示例：
- 年份列 height="25"
- 指标列 height="20"
- 总表头高度 = 45px
```

## 快速开始

### 环境要求

- Java 8 或更高版本
- Maven 3.x
- JasperReports 库（通过 Maven 自动获取）

### 运行步骤

#### 方法一：使用 Maven（推荐）

```bash
# 1. 进入项目目录
cd demo/samples/nestedcrosstab

# 2. 编译并运行
mvn clean compile exec:java
```

#### 方法二：手动编译运行

```bash
# 1. 进入项目目录
cd demo/samples/nestedcrosstab

# 2. 编译项目
mvn clean compile

# 3. 运行程序
java -cp "target/classes:target/lib/*" NestedCrosstabApp
```

### 运行结果

成功运行后，会在 `build/reports/` 目录下生成：
- `YearRevenueExpenseReport.pdf` - PDF 格式报表
- `YearRevenueExpenseReport.html` - HTML 格式报表

## 自定义修改

### 修改数据源

编辑 `data/financial_data.csv`，添加或修改数据行。确保数据格式符合要求。

### 修改报表样式

编辑 `reports/YearRevenueExpenseReport.jrxml`：

1. **修改颜色**：调整 `style` 标签中的 `backcolor` 属性
2. **修改字体**：调整 `element` 标签中的 `fontSize`、`bold` 属性
3. **修改单元格大小**：调整 `width`、`height` 属性
4. **添加更多列**：在数据中添加新的 `metricType` 值（如"利润"）

### 添加新的二级列

在 CSV 数据中添加新的指标类型：

```csv
category,year,metricType,value
电子产品,2021,收入,250000.00
电子产品,2021,支出,150000.00
电子产品,2021,利润,100000.00  ← 新增
```

JasperReports 会自动为新的 `metricType` 值创建新列。

## 技术细节

### 动态列 vs 静态列

本示例采用**数据驱动的"伪静态"列**方法：

- **一级列（年度）**：完全动态，根据数据中 `year` 字段的唯一值自动生成
- **二级列（收入/支出）**：虽然看起来是静态的，但实际上也是根据数据中 `metricType` 字段动态生成
- **优点**：灵活性高，易于扩展
- **注意**：数据必须包含所有必要的组合

### 单元格类型

报表中定义了多种单元格类型：

1. **基础单元格** `<crosstabCell>`：显示详细数据
2. **年度总计单元格** `columnTotalGroup="YearColumn"`：显示每年的总计
3. **类别总计单元格** `rowTotalGroup="CategoryRow"`：显示每个类别的总计
4. **总计单元格** `rowTotalGroup + columnTotalGroup`：显示全局总计

## 常见问题

### Q1: 如何更改列的排列顺序？

A: 在 CSV 数据中，确保数据按您期望的顺序排列，或在 bucket 中添加排序表达式。

### Q2: 如何添加更多级别的列头？

A: 在现有的二级 `columnGroup` 内部继续嵌套新的 `columnGroup`。

### Q3: 如何固定列的显示顺序？

A: 可以使用条件表达式创建独立的 columnGroup，或在数据源中使用固定的排序。

### Q4: 如何处理缺失数据？

A: JasperReports 会自动处理缺失组合，显示空单元格。如果需要显示 0 或其他默认值，需要在数据准备阶段补全数据。

## 相关参考

- [JasperReports 官方文档](http://jasperreports.sourceforge.net/)
- [交叉报表指南](http://jasperreports.sourceforge.net/sample.reference/crosstabs/index.html)
- 其他示例：
  - `demo/samples/crosstabs` - 基础交叉报表示例
  - `demo/samples/csvdatasource` - CSV 数据源示例

## 许可证

本示例遵循 JasperReports 的 LGPL v3 许可证。

---

**作者**: JasperReports Team
**版本**: 1.0
**最后更新**: 2025
