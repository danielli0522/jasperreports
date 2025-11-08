# JasperReports 分页实现分析

## 概述
JasperReports实现了一个复杂的分页系统，处理报表填充过程中的分页符、列分隔符和溢出管理。该系统以填充引擎为中心，管理内容在页面和列之间的流动。

---

## 1. 核心架构

### 关键类

#### 1.1 填充引擎核心
- **BaseReportFiller** (`BaseReportFiller.java`)
  - 所有填充器实现的抽象基类
  - 管理报表范围的配置和状态
  - 关键属性：
    - `pageHeight`: 页面高度（默认来自报表定义）
    - `pageWidth`: 页面宽度
    - `columnCount`: 报表中的列数
    - `ignorePagination`: 完全禁用分页的标志
    - `isCreatingNewPage`: 检测无限页面创建循环的标志

- **JRBaseFiller** (`JRBaseFiller.java`)
  - 继承 `BaseReportFiller`
  - 垂直和水平填充器的抽象基类
  - 管理带定义（标题、页眉、页脚、详情、摘要等）
  - 跟踪元素范围，用于保持在一起和孤立页脚防护
  - 关键常量：
    - `PAGE_HEIGHT_PAGINATION_IGNORED = 0x7d000000`: 禁用分页时的特殊值

#### 1.2 具体填充器实现
- **JRVerticalFiller** (`JRVerticalFiller.java`)
  - 垂直填充报表（从上到下）
  - 大多数报表中使用的主要填充器
  - 实现分页和列分隔逻辑
  - 关键方法：`fillDetail()`、`fillPageBreak()`、`fillColumnBreak()`

- **JRHorizontalFiller** (`JRHorizontalFiller.java`)
  - 水平填充报表（从左到右）
  - 处理多列布局

---

## 2. 页面高度和溢出管理

### 2.1 页面高度计算
位于 `JRVerticalFiller.setPageHeight()`：

```java
protected void setPageHeight(int pageHeight)
{
    this.pageHeight = pageHeight;
    // 计算列页脚的可用空间
    columnFooterOffsetY = pageHeight - bottomMargin - pageFooter.getHeight() - columnFooter.getHeight();
    // 计算最后一页的可用空间（可能有不同的页脚高度）
    lastPageColumnFooterOffsetY = pageHeight - bottomMargin - lastPageFooter.getHeight() - columnFooter.getHeight();
}
```

### 2.2 可用高度计算
引擎持续检查内容是否适合：
```
availableHeight = columnFooterOffsetY - offsetY
```

其中：
- `columnFooterOffsetY`: 列页脚必须开始的Y坐标（从pageHeight计算）
- `offsetY`: 页面上的当前垂直偏移量
- 结果：页面/列上的剩余垂直空间

### 2.3 溢出检测
内容溢出时：
```
band.getBreakHeight() > availableHeight
```

当溢出发生时：
1. 如果不在最后一列，触发列分隔
2. 如果在最后一列，触发分页
3. 在新页面/列上重新填充带

---

## 3. 分页控制机制

### 3.1 组级别分页

**JRGroup 接口**（`JRGroup.java` 中的第70-193行）：

#### 配置选项：

1. **isStartNewPage**（第177行）
   - 强制组标题在新页面上开始
   - 在 `JRVerticalFiller.fillGroupHeader()` 中检查（第596行）：
   ```java
   if ((group.isStartNewPage() || group.isResetPageNumber()) && !isNewPage)
   {
       fillPageBreak(group.isResetPageNumber(), ...);
   }
   ```

2. **isStartNewColumn**（第165行）
   - 强制组标题在新列中开始
   - 在 `JRVerticalFiller.fillGroupHeader()` 中检查（第605行）：
   ```java
   else if (group.isStartNewColumn() && !isNewColumn)
   {
       fillColumnBreak(...);
   }
   ```

3. **isResetPageNumber**（第190行）
   - 组中断时重置页面计数器
   - 为true时传递给 `fillPageBreak(true, ...)`
   - 导致 `ResetTypeEnum.PAGE` 初始化

4. **getMinHeightToStartNewPage()**（第228行）
   - 在当前页面上开始组所需的最小剩余空间
   - 防止小组孤立在前一页上
   - 在 `JRVerticalFiller.fillGroupHeader()` 中检查（第626-628行）：
   ```java
   while (groupHeaderBand.getBreakHeight() > columnFooterOffsetY - offsetY ||
          (isFirstHeaderBandToPrint && group.getMinHeightToStartNewPage() > columnFooterOffsetY - offsetY))
   {
       fillColumnBreak(...);
   }
   ```

5. **getMinDetailsToStartFromTop()**（第241行）
   - 在中断前当前列上所需的最小详情记录数
   - 防止详情不足的组移到新列

6. **isKeepTogether**（第265行）
   - 防止组在第一次中断尝试时分割
   - 如果不适合，将整个组移动到新页面/列
   - 使用 `ElementRange` 跟踪和移动内容

7. **isReprintHeaderOnEachPage**（第203行）
   - 当组跨越多页时，在每页上重新打印组标题
   - 在 `JRVerticalFiller.fillGroupHeadersReprint()` 中检查（第722行）

8. **isReprintHeaderOnEachColumn**（第210行）
   - 在每列上重新打印组标题（对于多列报表）

9. **getFooterPosition()**（第253行）
   - 控制组页脚出现的位置：
     - **Normal**: 紧跟在前一节之后
     - **StackAtBottom**: 在页面底部（多个页脚堆叠）
     - **ForceAtBottom**: 强制页脚后的内容到下一页
     - **CollateAtBottom**: 弱底部定位（被正常位置覆盖）

10. **isPreventOrphanFooter**（第277行）
    - 防止组页脚在没有详情的情况下出现在新页面的顶部
    - 使用 `orphanGroupFooterDetailElementRange` 跟踪和移动内容

---

### 3.2 分隔符元素

**JRBreak 接口**（`JRBreak.java`）：

- 可以放置在带中的内联分隔符元素
- 可以使用 `printWhenExpression` 条件显示
- 如果 `positionType="Float"`，可以在带内浮动

#### 分隔符类型（BreakTypeEnum）：
- **PAGE**: 创建分页符
- **COLUMN**: 创建列分隔符

#### 行为：
- 标记分隔符Y位置的不可见元素
- 在带渲染期间处理
- 尊重 `printWhenExpression` 评估

#### 分页处理：
- 属性：`PROPERTY_PAGE_BREAK_NO_PAGINATION`
  - `PAGE_BREAK_NO_PAGINATION_IGNORE`: 在非分页报表中忽略分隔符（默认）
  - `PAGE_BREAK_NO_PAGINATION_APPLY`: 即使没有分页也应用分隔符

---

## 4. 填充过程和分页决策逻辑

### 4.1 报表填充流程

**JRVerticalFiller.fillReport()**（第113-127行）：

```java
if (next()) {
    fillReportStart();        // 标题 + 页眉 + 列标题 + 初始组标题
    while (next()) {
        fillReportContent();  // 处理详情记录
    }
    fillReportEnd();          // 组页脚 + 摘要
}
```

### 4.2 详情记录处理

**JRVerticalFiller.fillReportContent()**（第288-301行）：

```java
fillGroupHeaders(false);  // 当组改变时
fillDetail();             // 详情带
fillGroupFooters(false);  // 当组改变时
```

### 4.3 组变化检测

组使用 `hasChanged()` 检测表达式值何时变化：
- 在 `fillGroupHeaders()` 中检查（第572行）：
  ```java
  if (isFillAll || group.hasChanged())
  {
      fillGroupHeader(group);
  }
  ```
- 在 `fillGroupFooters()` 中检查（第904行）：
  ```java
  if (isFillAll || group.hasChanged())
  {
      fillGroupFooter(group, evaluation);
  }
  ```

### 4.4 分页决策树

**JRVerticalFiller.fillGroupHeader()**（第596-611行）：

```
1. 检查 group.isStartNewPage() OR group.isResetPageNumber()：
   - 是：调用 fillPageBreak() 并带重置标志
   - 评估列页脚、页眉、解析绑定元素
   - 初始化页面变量
   - 创建新页面
   - 填充页眉、列标题、重新打印组标题

2. 否则检查 group.isStartNewColumn() AND 不在新列中：
   - 是：调用 fillColumnBreak()
   - 类似分页但是列范围

3. 检查组标题带高度 vs 可用空间：
   - 当 (groupHeaderBand.breakHeight > availableSpace)：
     - fillColumnBreak()（可能内部触发fillPageBreak）

4. 检查 minHeightToStartNewPage：
   - 当 (minHeightToStartNewPage > availableSpace)：
     - fillColumnBreak()
```

### 4.5 详情渲染

**JRVerticalFiller.fillDetail()**（第772-885行）：

```
1. 估计变量（用于printWhenExpression评估）
2. 检查详情带是否适合可用空间
3. 当 (detailBand.breakHeight > availableSpace)：
   - fillColumnBreak()
4. 计算变量（实际评估）
5. 对于每个详情带：
   - 评估printWhenExpression
   - 如果要打印：
     - 再次检查适合性
     - fillColumnBand() 渲染
     - 跟踪元素范围以防止孤立页脚
```

---

## 5. 页面和列分隔实现

### 5.1 fillPageBreak() 方法

**位置**：`JRVerticalFiller.java`（第2281-2451行）

**参数**：
- `isResetPageNumber`: 重置页面计数器
- `evalPrevPage`: 上一页内容的评估模式
- `evalNextPage`: 下一页内容的评估模式
- `isReprintGroupHeaders`: 在新页面上重新打印标题

**过程**：

1. **扩展元素范围**：跟踪可能需要移动到新页面的内容
   - `keepTogetherElementRange`: 组内容以防止分割
   - `orphanGroupFooterElementRange`: 孤立页脚防护
   - `groupFooterPositionElementRange`: 定位的组页脚

2. **填充当前页面底部**：
   - `fillColumnFooter(evalPrevPage)`
   - `fillPageFooter(evalPrevPage)`
   - 解析当前页面上的绑定元素
   - 使用 `ResetTypeEnum.PAGE` 初始化变量

3. **如果需要移动内容**：
   - 如果 `keepTogetherGroup` 存在：从当前页面移除其内容
   - 如果孤立页脚防护：移除孤立的页脚内容
   - 将移除的内容存储在内存中

4. **创建新页面**：
   - `addPage(isResetPageNumber)`
   - 增加页面计数器

5. **填充新页面顶部**：
   - `fillPageHeader(evalNextPage)`
   - `fillColumnHeader(evalNextPage)`
   - `fillGroupHeadersReprint(evalNextPage, true)`: 如果配置了则重新打印组标题

6. **添加移动的内容**：
   - `ElementRangeUtil.addContent()`: 将保持在一起或孤立的内容添加到新页面
   - 为重新定位的内容调整Y偏移量

7. **重置标志**：
   - 清除元素范围
   - 设置 `isCreatingNewPage = false`

### 5.2 fillColumnBreak() 方法

**位置**：`JRVerticalFiller.java`（第2458-2563行）

**过程**：

1. **如果是最后一列**：
   - 调用 `fillPageBreak()`（创建新页面）

2. **否则（不是最后一列）**：
   - 为当前列填充列页脚
   - 解析列范围的绑定元素
   - 使用 `ResetTypeEnum.COLUMN` 初始化变量
   - 如果需要移动内容（与分页相同）
   - 重置到第一列位置
   - `setFirstColumn()`

---

## 6. 元素范围管理

### 6.1 目的
跟踪可能需要移动到新页面/列的内容：
- 保持在一起的组
- 孤立的组页脚
- 浮动列页脚

### 6.2 关键类
- **ElementRange**: 跟踪Y位置范围的接口
- **SimpleElementRange**: 基本实现
- **SimpleGroupFooterElementRange**: 扩展页脚位置信息
- **ElementRangeUtil**: 移动内容的实用程序

### 6.3 操作
- **跟踪**: 在带开始时创建元素范围
- **扩展**: 延伸到带结束
- **移除**: 将元素从页面提取到内存中
- **添加**: 使用Y偏移量调整重新插入元素到新页面

---

## 7. 溢出和分割防护

### 7.1 带溢出处理

带可以使用 `isSplitPrevented()` 防止分割：

来自 `JRVerticalFiller.fillSummary()` 的示例（第1275-1310行）：
```java
if (summary.willOverflow() && summary.isSplitPrevented() && !summary.isSplitTypePreventInhibited())
{
    // 摘要不适合且不能分割
    fillColumnFooter();
    fillPageFooter();
    addPage(false);  // 开始新页面
    fillPageHeader();
    printBand = summary.refill(...);  // 在新页面上重新填充
}
```

### 7.2 保持在一起逻辑

当启用 `keepTogether` 时：
1. 整个组内容跟踪在 `keepTogetherElementRange` 中
2. 在第一次中断尝试时：
   - 内容移动到新页面而不是分割
   - 元素范围从当前页面移除
   - 重新添加到新页面并带Y偏移量
3. 同一组内的后续中断是允许的

### 7.3 孤立页脚防护

当启用 `preventOrphanFooter` 时：
1. 详情元素跟踪在 `orphanGroupFooterDetailElementRange` 中
2. 组页脚元素跟踪在 `orphanGroupFooterElementRange` 中
3. 在页面/列中断时：
   - 检查页脚是否在没有详情的情况下出现
   - 如果是：将页脚和详情都移动到新页面
   - 确保页脚有上下文

---

## 8. 配置属性

### 8.1 报表级别属性

**JRReport 接口**：
- `pageHeight`: 最大高度（像素）
- `pageWidth`: 最大宽度（像素）
- `columnCount`: 列数
- `columnSpacing`: 列之间的空间
- `isIgnorePagination()`: 完全禁用分页

### 8.2 组级别属性

**JRFillGroup**（从JRGroup初始化）：
- `startNewPage`: Group.isStartNewPage()
- `startNewColumn`: Group.isStartNewColumn()
- `resetPageNumber`: Group.isResetPageNumber()

### 8.3 元素级别属性

**JRElement**：
- `printWhenExpression`: 条件显示
- `positionType`: 浮动/固定定位

**JRBreak**：
- `type`: PAGE 或 COLUMN 分隔符
- `printWhenExpression`: 条件分隔符

---

## 9. 评估模式

JasperReports使用不同的评估上下文：

- **JRExpression.EVALUATION_DEFAULT**: 使用当前数据的正常评估
- **JRExpression.EVALUATION_OLD**: 前一条记录的数据（用于组页脚）
- **JRExpression.EVALUATION_ESTIMATED**: 估计值（用于打印时估计）

这些影响在新页面上重新填充带时使用哪个变量值。

---

## 10. 状态跟踪标志

**JRBaseFiller 维护**：
- `isCreatingNewPage`: 防止无限页面创建循环
- `isNewPage`: 分页后的第一个带
- `isNewColumn`: 列分隔后的第一个带
- `isFirstPageBand`: 整个报表的第一个带
- `isFirstColumnBand`: 列的第一个带
- `isCrtRecordOnPage`: 当前记录数据在页面上使用
- `isCrtRecordOnColumn`: 当前记录数据在列上使用
- `offsetY`: 当前垂直位置
- `columnIndex`: 当前列（0 = 最左侧）

---

## 11. 关键决策点摘要

| 决策 | 触发条件 | 动作 |
|------|----------|------|
| 分页 | `group.isStartNewPage()` | `fillPageBreak()` |
| 列分隔 | `group.isStartNewColumn()` | `fillColumnBreak()` |
| 自动分隔 | `内容高度 > 可用空间` | `fillPageBreak()` 或 `fillColumnBreak()` |
| 最小高度 | `可用空间 < minHeightToStartNewPage` | `fillColumnBreak()` |
| 保持在一起 | `keepTogether` 组中的第一次溢出 | 将整个组移动到新页面 |
| 孤立防护 | 页脚没有详情 | 将两者都移动到新页面 |
| 标题重打印 | `reprintHeaderOnEachPage` | 在新页面上重新填充标题 |
| 页脚位置 | `footerPosition` 设置 | 在正常/底部/强制位置定位 |

---

## 12. 文件摘要

### 核心填充引擎
- `/core/src/main/java/net/sf/jasperreports/engine/fill/BaseReportFiller.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/JRBaseFiller.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/JRVerticalFiller.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/JRHorizontalFiller.java`

### 域对象
- `/core/src/main/java/net/sf/jasperreports/engine/JRGroup.java`
- `/core/src/main/java/net/sf/jasperreports/engine/JRBreak.java`
- `/core/src/main/java/net/sf/jasperreports/engine/JRReport.java`

### 填充特定对象
- `/core/src/main/java/net/sf/jasperreports/engine/fill/JRFillGroup.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/JRFillBand.java`

### 元素范围管理
- `/core/src/main/java/net/sf/jasperreports/engine/fill/ElementRange.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/SimpleElementRange.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/ElementRangeUtil.java`

---

## 关键要点

1. **分页在多个级别受控**：报表配置、组设置、带属性和元素属性
2. **填充引擎基于可用空间做出动态决策**（`columnFooterOffsetY - offsetY`）
3. **元素范围允许复杂的内容管理**：将整个组或页脚移动到新页面
4. **组中断驱动大多数分页**：当组表达式变化时，配置决定是否发生分页
5. **多种防护措施防止错误的分页**：最小高度、保持在一起、孤立防护等
6. **评估模式确保在新页面上重新填充带时正确的变量值**