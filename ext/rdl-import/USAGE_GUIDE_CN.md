# JasperReports RDL 导入扩展 - 使用指南

## 简介

这个扩展允许 JasperReports 直接读取和转换 Microsoft RDL (Report Definition Language) 格式的报表文件。

## 快速开始

### 1. 构建扩展

```bash
# 在 JasperReports 根目录执行
cd /path/to/jasperreports-master
mvn clean install -pl ext/rdl-import
```

### 2. 使用扩展

扩展会自动注册到 JasperReports，无需额外配置：

```java
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;

// 直接加载 RDL 文件 - 会自动识别并转换
JasperDesign design = JRXmlLoader.load("myreport.rdl");

// 使用转换后的设计对象
System.out.println("报表名称: " + design.getName());
System.out.println("字段数量: " + design.getFields().length);
```

### 3. 转换 RDL 到 JRXML

```java
import net.sf.jasperreports.engine.xml.JRXmlWriter;

// 加载 RDL
JasperDesign design = JRXmlLoader.load("input.rdl");

// 保存为 JRXML
JRXmlWriter.writeReport(design, "output.jrxml", "UTF-8");
```

## 运行示例

项目包含一个示例测试程序：

```bash
cd ext/rdl-import
mvn exec:java -Dexec.mainClass="net.sf.jasperreports.rdl.RdlImportTest"
```

这将：
1. 加载 `src/test/resources/sample-orders-report.rdl`
2. 转换为 JasperDesign 对象
3. 保存为 `sample-orders-converted.jrxml`

## 支持的功能

### ✅ 已支持

- **报表结构**: 页面尺寸、边距
- **数据定义**: DataSet、Fields、Query
- **文本框**:
  - 静态文本（标题、标签等）
  - 动态数据绑定 `=Fields!FieldName.Value` → `$F{FieldName}`
- **尺寸转换**: in（英寸）、cm（厘米）、mm（毫米）、pt（点）
- **类型映射**: String, Integer, Long, Decimal, DateTime 等

### ❌ 暂不支持

- 表格/矩阵（Tablix）
- 图表
- 分组和排序
- 参数
- 子报表
- 复杂样式和格式

## RDL 示例

创建一个简单的 RDL 文件 `orders.rdl`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<Report xmlns="http://schemas.microsoft.com/sqlserver/reporting/2016/01/reportdefinition">
  <DataSets>
    <DataSet Name="OrdersDS">
      <Query>
        <CommandText>SELECT OrderID, CustomerName FROM Orders</CommandText>
      </Query>
      <Fields>
        <Field Name="OrderID">
          <DataField>OrderID</DataField>
        </Field>
        <Field Name="CustomerName">
          <DataField>CustomerName</DataField>
        </Field>
      </Fields>
    </DataSet>
  </DataSets>
  <Body>
    <ReportItems>
      <!-- 标题 -->
      <Textbox Name="Title">
        <Paragraphs>
          <Paragraph>
            <TextRuns>
              <TextRun>
                <Value>订单列表</Value>
              </TextRun>
            </TextRuns>
          </Paragraph>
        </Paragraphs>
        <Top>0.1in</Top>
        <Left>0.5in</Left>
        <Height>0.3in</Height>
        <Width>3in</Width>
      </Textbox>

      <!-- 数据字段 -->
      <Textbox Name="OrderID">
        <Paragraphs>
          <Paragraph>
            <TextRuns>
              <TextRun>
                <Value>=Fields!OrderID.Value</Value>
              </TextRun>
            </TextRuns>
          </Paragraph>
        </Paragraphs>
        <Top>0.5in</Top>
        <Left>0.5in</Left>
        <Height>0.25in</Height>
        <Width>1in</Width>
      </Textbox>
    </ReportItems>
  </Body>
  <Width>8in</Width>
</Report>
```

然后在代码中使用：

```java
JasperDesign design = JRXmlLoader.load("orders.rdl");
JRXmlWriter.writeReport(design, "orders.jrxml", "UTF-8");
```

## 表达式转换

| RDL 表达式 | JRXML 表达式 | 说明 |
|-----------|-------------|-----|
| `=Fields!OrderID.Value` | `$F{OrderID}` | 字段引用 |
| `Order ID` | `Order ID` | 静态文本 |

## 项目结构

```
ext/rdl-import/
├── pom.xml                          # Maven 配置
├── README.md                         # 英文文档
├── USAGE_GUIDE_CN.md                # 中文使用指南
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── net/sf/jasperreports/rdl/
│   │   │       ├── model/           # RDL 对象模型
│   │   │       │   ├── RdlReport.java
│   │   │       │   ├── RdlDataSet.java
│   │   │       │   ├── RdlField.java
│   │   │       │   ├── RdlTextbox.java
│   │   │       │   └── ...
│   │   │       ├── RdlXmlParser.java           # XML 解析器
│   │   │       ├── RdlToJasperConverter.java   # 核心转换器
│   │   │       ├── RdlReportLoader.java        # ReportLoader 实现
│   │   │       └── RdlExtensionsRegistryFactory.java  # 扩展注册
│   │   └── resources/
│   │       └── jasperreports_extension.properties     # 扩展配置
│   └── test/
│       ├── java/
│       │   └── net/sf/jasperreports/rdl/
│       │       └── RdlImportTest.java          # 测试示例
│       └── resources/
│           └── sample-orders-report.rdl        # RDL 示例文件
```

## 工作原理

1. **自动检测**: `RdlReportLoader` 检测 XML 根元素是否为 `<Report>` 且命名空间以 `http://schemas.microsoft.com/sqlserver/reporting/` 开头

2. **解析**: `RdlXmlParser` 使用 Jackson XML 将 RDL XML 解析为 Java 对象

3. **转换**: `RdlToJasperConverter` 将 RDL 对象模型转换为 JasperDesign：
   - 映射字段定义
   - 转换文本框到 TextField/StaticText
   - 处理表达式语法转换
   - 转换尺寸单位

4. **输出**: 返回标准的 JasperDesign 对象，可用于编译、填充或保存为 JRXML

## 常见问题

### Q: 如何验证扩展是否正确加载？

A: 可以在代码中打印扩展信息：

```java
JasperReportsContext context = DefaultJasperReportsContext.getInstance();
List<ReportLoader> loaders = context.getExtensions(ReportLoader.class);
for (ReportLoader loader : loaders) {
    System.out.println("Loaded: " + loader.getClass().getName());
}
// 应该看到: net.sf.jasperreports.rdl.RdlReportLoader
```

### Q: 转换后的 JRXML 可以在 JasperSoft Studio 中打开吗？

A: 可以！转换后的 JRXML 是标准格式，完全兼容 JasperSoft Studio 和其他 JasperReports 工具。

### Q: 支持哪些 RDL 版本？

A: 当前实现支持 RDL 2016 命名空间，但由于只转换基本元素，应该兼容大多数 RDL 版本。

### Q: 如何扩展支持更多 RDL 元素？

A: 参考 README.md 中的"Contributing"部分：
1. 在 `model/` 包中添加新的 RDL 模型类
2. 在 `RdlToJasperConverter` 中添加转换逻辑
3. 添加测试和示例

## 技术细节

### 依赖项

```xml
<dependency>
    <groupId>com.fasterxml.jackson.dataformat</groupId>
    <artifactId>jackson-dataformat-xml</artifactId>
</dependency>
```

### 扩展注册

扩展通过 `jasperreports_extension.properties` 注册：

```properties
net.sf.jasperreports.extension.registry.factory.rdl=\
  net.sf.jasperreports.rdl.RdlExtensionsRegistryFactory
```

JasperReports 启动时会自动加载此扩展。

## 许可证

本扩展是 JasperReports 的一部分，遵循 LGPL v3 许可证。

## 反馈与贡献

欢迎提交问题和改进建议！

---

**作者**: JasperReports 社区
**版本**: 1.0
**最后更新**: 2025
