# 🚀 快速入门指南

## 5分钟生成你的第一个树状报表

### 步骤1: 进入项目目录

```bash
cd /Users/lshl124/Documents/daniel/git/code/opensource/jasperreports-master/temp/tree-report-samples
```

### 步骤2: 运行脚本

```bash
./compile-and-run.sh
```

### 步骤3: 查看报表

运行成功后，会在 `output/` 目录生成3个文件：

#### 📄 PDF报表（推荐）
```bash
open output/TreeReport.pdf
```

**如何查看树状结构**：
1. PDF打开后，查看左侧边栏
2. 点击书签图标（通常是一个书签📑或目录图标）
3. 看到类似这样的树状结构：

```
📂 中国区
  ├─ 📂 华东区
  │   ├─ 📂 上海
  │   │   ├─ 浦东店
  │   │   └─ 徐汇店
  │   └─ 📂 杭州
  │       └─ 西湖店
  └─ 📂 华北区
      └─ 📂 北京
          ├─ 朝阳店
          └─ 海淀店
```

4. 点击 **▶** 符号展开/折叠
5. 点击 **节点名称** 跳转到对应页面

#### 📊 Excel报表
```bash
open output/TreeReportExcel.xlsx
```

**如何使用分组功能**：
1. Excel打开后，查看左侧
2. 看到数字按钮 `[1][2][3][4]` 和 `+/-` 符号
3. 点击 `+` 展开，点击 `-` 折叠
4. 点击数字按钮快速展开到指定级别

#### 🌐 HTML报表
```bash
open output/TreeReport.html
```

## 🎯 核心概念

### bookmarkLevel - PDF书签的秘密

在JRXML中，这一行代码创建了树状书签：

```xml
<element kind="textField" bookmarkLevel="1">
    <expression><![CDATA[$F{nodeName}]]></expression>
    <anchorNameExpression><![CDATA[$F{nodeName}]]></anchorNameExpression>
</element>
```

**关键参数**：
- `bookmarkLevel="1"` → 第1级书签（父节点）
- `bookmarkLevel="2"` → 第2级书签（子节点）
- `bookmarkLevel="3"` → 第3级书签（孙节点）
- `anchorNameExpression` → 跳转锚点

JasperReports会**自动建立父子关系**：
- Level 1下的所有Level 2成为其子节点
- Level 2下的所有Level 3成为其子节点
- 以此类推...

### Excel行分组 - 展开/折叠的秘密

在JRXML中，这一行代码创建了Excel分组：

```xml
<property name="net.sf.jasperreports.export.xls.row.outline.level.1" value="Body"/>
```

**关键参数**：
- `level.1` → Excel大纲级别1
- `level.2` → Excel大纲级别2
- `value="Body"` → 该行属于该级别的主体

Excel会**自动添加展开/折叠按钮**！

## 🔧 快速修改

### 修改数据 - 30秒

编辑 `src/TreeReportDataSource.java`，找到 `createSampleData()` 方法：

```java
// 添加你的数据
data.add(new TreeReportData(
    1,              // 层级（1-4）
    "你的区域名",    // 名称
    "大区",          // 类型
    1000000.0,       // 销售额
    500,             // 订单数
    "负责人姓名"     // 负责人
));
```

保存后重新运行：
```bash
./compile-and-run.sh
```

### 修改颜色 - 1分钟

编辑 `reports/TreeReport.jrxml`，找到样式定义：

```xml
<style name="Level1Style"
       forecolor="#000080"      <!-- 改这里：字体颜色 -->
       backcolor="#E0E0FF"/>    <!-- 改这里：背景色 -->
```

颜色代码示例：
- `#FF0000` - 红色
- `#00FF00` - 绿色
- `#0000FF` - 蓝色
- `#FFD700` - 金色
- `#FF6347` - 番茄红

## ❓ 常见问题

### Q: 脚本执行失败？
```bash
# 检查权限
chmod +x compile-and-run.sh

# 查看错误信息
./compile-and-run.sh 2>&1 | more
```

### Q: PDF中看不到书签？
1. 使用Adobe Acrobat Reader（推荐）
2. 打开侧边栏 → 点击书签图标
3. 某些在线PDF查看器不支持书签

### Q: Excel分组不显示？
1. 确保使用.xlsx格式（不是.xls）
2. 确保使用Excel打开（不是Numbers或Google Sheets）
3. 查看左侧边栏

### Q: 想要更多层级？
在JRXML中添加 Level 5、6、7...：

```xml
<element kind="textField" bookmarkLevel="5">
    <printWhenExpression><![CDATA[$F{level} == 5]]></printWhenExpression>
    <expression><![CDATA[$F{nodeName}]]></expression>
    <anchorNameExpression><![CDATA[$F{nodeName}]]></anchorNameExpression>
</element>
```

## 📖 下一步

看完快速入门后，建议阅读：

1. [README.md](README.md) - 完整功能说明
2. [PROJECT_SUMMARY.md](PROJECT_SUMMARY.md) - 项目总结
3. 查看 `reports/*.jrxml` - 学习模板设计
4. 查看 `src/*.java` - 学习代码实现

## 💡 小技巧

### 技巧1: 快速测试修改
只修改数据？直接编辑 `TreeReportDataSource.java` 后运行：
```bash
./compile-and-run.sh
```

### 技巧2: 只生成PDF
如果只需要PDF，可以注释掉 `TreeReportRunner.java` 中的Excel和HTML生成部分。

### 技巧3: 自定义输出目录
修改 `TreeReportRunner.java` 中的：
```java
private static final String OUTPUT_DIR = "output/";
// 改为：
private static final String OUTPUT_DIR = "/Users/你的用户名/Documents/reports/";
```

## 🎉 成功！

如果你看到了PDF的书签树或Excel的分组，恭喜你已经掌握了JasperReports的树状报表功能！

**享受创建报表的乐趣吧！** 🚀

---

有问题？查看 [README.md](README.md) 的"常见问题"部分。
