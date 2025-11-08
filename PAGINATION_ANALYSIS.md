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

## 4. The Filling Process and Page Break Decision Logic

### 4.1 Report Filling Flow

**JRVerticalFiller.fillReport()** (Lines 113-127):

```java
if (next()) {
    fillReportStart();        // Title + page header + column header + initial group headers
    while (next()) {
        fillReportContent();  // Process detail records
    }
    fillReportEnd();          // Group footers + summary
}
```

### 4.2 Detail Record Processing

**JRVerticalFiller.fillReportContent()** (Lines 288-301):

```java
fillGroupHeaders(false);  // When group changes
fillDetail();             // Detail bands
fillGroupFooters(false);  // When group changes
```

### 4.3 Group Change Detection

Groups use `hasChanged()` to detect when expression value changes:
- Checked in `fillGroupHeaders()` (Line 572):
  ```java
  if (isFillAll || group.hasChanged())
  {
      fillGroupHeader(group);
  }
  ```
- Checked in `fillGroupFooters()` (Line 904):
  ```java
  if (isFillAll || group.hasChanged())
  {
      fillGroupFooter(group, evaluation);
  }
  ```

### 4.4 Page Break Decision Tree

**JRVerticalFiller.fillGroupHeader()** (Lines 596-611):

```
1. Check if group.isStartNewPage() OR group.isResetPageNumber():
   - YES: Call fillPageBreak() with reset flag
   - Evaluates column footer, page footer, resolves bound elements
   - Initializes page variables
   - Creates new page
   - Fills page header, column header, reprints group headers

2. Else Check if group.isStartNewColumn() AND not already in new column:
   - YES: Call fillColumnBreak()
   - Similar to page break but column-scoped

3. Check group header band height vs available space:
   - While (groupHeaderBand.breakHeight > availableSpace):
     - fillColumnBreak() (may trigger fillPageBreak internally)
   
4. Check minHeightToStartNewPage:
   - While (minHeightToStartNewPage > availableSpace):
     - fillColumnBreak()
```

### 4.5 Detail Rendering

**JRVerticalFiller.fillDetail()** (Lines 772-885):

```
1. Estimate variables (for printWhenExpression evaluation)
2. Check if detail band fits in available space
3. While (detailBand.breakHeight > availableSpace):
   - fillColumnBreak()
4. Calculate variables (real evaluation)
5. For each detail band:
   - Evaluate printWhenExpression
   - If to print:
     - Check fit again
     - fillColumnBand() to render
     - Track element range for orphan footer prevention
```

---

## 5. Page and Column Break Implementation

### 5.1 fillPageBreak() Method

**Location**: `JRVerticalFiller.java` (Lines 2281-2451)

**Parameters**:
- `isResetPageNumber`: Reset page counter
- `evalPrevPage`: Evaluation mode for previous page content
- `evalNextPage`: Evaluation mode for next page content
- `isReprintGroupHeaders`: Reprint headers on new page

**Process**:

1. **Expand element ranges**: Track content that may need to move to new page
   - `keepTogetherElementRange`: Group content to prevent splitting
   - `orphanGroupFooterElementRange`: Orphan footer prevention
   - `groupFooterPositionElementRange`: Positioned group footers

2. **Fill current page bottom**:
   - `fillColumnFooter(evalPrevPage)`
   - `fillPageFooter(evalPrevPage)`
   - Resolve bound elements on current page
   - Initialize variables with `ResetTypeEnum.PAGE`

3. **Move content if needed**:
   - If `keepTogetherGroup` exists: Remove its content from current page
   - If orphan footer prevention: Remove orphaned footer content
   - Store removed content in memory

4. **Create new page**:
   - `addPage(isResetPageNumber)`
   - Increment page counter

5. **Fill new page top**:
   - `fillPageHeader(evalNextPage)`
   - `fillColumnHeader(evalNextPage)`
   - `fillGroupHeadersReprint(evalNextPage, true)`: Reprint group headers if configured

6. **Add moved content**:
   - `ElementRangeUtil.addContent()`: Add kept-together or orphan content to new page
   - Adjust Y-offset for relocated content

7. **Reset flags**:
   - Clear element ranges
   - Set `isCreatingNewPage = false`

### 5.2 fillColumnBreak() Method

**Location**: `JRVerticalFiller.java` (Lines 2458-2563)

**Process**:

1. **If last column**:
   - Call `fillPageBreak()` (creates new page)

2. **Else (not last column)**:
   - Fill column footer for current column
   - Resolve column-scoped bound elements
   - Initialize variables with `ResetTypeEnum.COLUMN`
   - Move content if needed (same as page break)
   - Reset to first column position
   - `setFirstColumn()`

---

## 6. Element Range Management

### 6.1 Purpose
Tracks content that may need to be moved to new pages/columns:
- Keep-together groups
- Orphaned group footers
- Floating column footers

### 6.2 Key Classes
- **ElementRange**: Interface for tracking Y-position ranges
- **SimpleElementRange**: Basic implementation
- **SimpleGroupFooterElementRange**: Extends with footer position info
- **ElementRangeUtil**: Utilities for moving content

### 6.3 Operations
- **Track**: Create element range at start of band
- **Expand**: Extend to end of band
- **Remove**: Extract elements from page into memory
- **Add**: Re-insert elements on new page with Y-offset adjustment

---

## 7. Overflow and Split Prevention

### 7.1 Band Overflow Handling

Bands can prevent splitting with `isSplitPrevented()`:

Example from `JRVerticalFiller.fillSummary()` (Lines 1275-1310):
```java
if (summary.willOverflow() && summary.isSplitPrevented() && !summary.isSplitTypePreventInhibited())
{
    // Summary won't fit and can't split
    fillColumnFooter();
    fillPageFooter();
    addPage(false);  // Start new page
    fillPageHeader();
    printBand = summary.refill(...);  // Refill on new page
}
```

### 7.2 Keep-Together Logic

When `keepTogether` is enabled:
1. Entire group content tracked in `keepTogetherElementRange`
2. On first break attempt:
   - Content moved to new page instead of splitting
   - Element range removed from current page
   - Re-added to new page with Y-offset
3. Subsequent breaks within same group are allowed

### 7.3 Orphan Footer Prevention

When `preventOrphanFooter` is enabled:
1. Detail elements tracked in `orphanGroupFooterDetailElementRange`
2. Group footer elements tracked in `orphanGroupFooterElementRange`
3. On page/column break:
   - Check if footer appears without detail
   - If yes: Move both footer and detail to new page
   - Ensures footer has context

---

## 8. Configuration Properties

### 8.1 Report-Level Properties

**JRReport Interface**:
- `pageHeight`: Maximum height in pixels
- `pageWidth`: Maximum width in pixels
- `columnCount`: Number of columns
- `columnSpacing`: Space between columns
- `isIgnorePagination()`: Disable pagination entirely

### 8.2 Group-Level Properties

**JRFillGroup** (initialized from JRGroup):
- `startNewPage`: Group.isStartNewPage()
- `startNewColumn`: Group.isStartNewColumn()
- `resetPageNumber`: Group.isResetPageNumber()

### 8.3 Element-Level Properties

**JRElement**:
- `printWhenExpression`: Conditional display
- `positionType`: Float/Fixed positioning

**JRBreak**:
- `type`: PAGE or COLUMN break
- `printWhenExpression`: Conditional break

---

## 9. Evaluation Modes

JasperReports uses different evaluation contexts:

- **JRExpression.EVALUATION_DEFAULT**: Normal evaluation with current data
- **JRExpression.EVALUATION_OLD**: Previous record's data (for group footers)
- **JRExpression.EVALUATION_ESTIMATED**: Estimated values (for print-when estimation)

These affect which variable values are used when refilling bands on new pages.

---

## 10. State Tracking Flags

**JRBaseFiller maintains**:
- `isCreatingNewPage`: Prevent infinite page creation loops
- `isNewPage`: First band after page break
- `isNewColumn`: First band after column break
- `isFirstPageBand`: First band of entire report
- `isFirstColumnBand`: First band of column
- `isCrtRecordOnPage`: Current record data used on page
- `isCrtRecordOnColumn`: Current record data used on column
- `offsetY`: Current vertical position
- `columnIndex`: Current column (0 = leftmost)

---

## 11. Summary of Key Decision Points

| Decision | Triggered By | Action |
|----------|-------------|--------|
| Page Break | `group.isStartNewPage()` | `fillPageBreak()` |
| Column Break | `group.isStartNewColumn()` | `fillColumnBreak()` |
| Auto Break | `content height > available space` | `fillPageBreak()` or `fillColumnBreak()` |
| Min Height | `available space < minHeightToStartNewPage` | `fillColumnBreak()` |
| Keep Together | First overflow in `keepTogether` group | Move entire group to new page |
| Orphan Prevention | Footer without detail | Move both to new page |
| Header Reprint | `reprintHeaderOnEachPage` | Refill header on new page |
| Footer Position | `footerPosition` setting | Position at normal/bottom/forced |

---

## 12. Files Summary

### Core Fill Engine
- `/core/src/main/java/net/sf/jasperreports/engine/fill/BaseReportFiller.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/JRBaseFiller.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/JRVerticalFiller.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/JRHorizontalFiller.java`

### Domain Objects
- `/core/src/main/java/net/sf/jasperreports/engine/JRGroup.java`
- `/core/src/main/java/net/sf/jasperreports/engine/JRBreak.java`
- `/core/src/main/java/net/sf/jasperreports/engine/JRReport.java`

### Fill-Specific Objects
- `/core/src/main/java/net/sf/jasperreports/engine/fill/JRFillGroup.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/JRFillBand.java`

### Element Range Management
- `/core/src/main/java/net/sf/jasperreports/engine/fill/ElementRange.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/SimpleElementRange.java`
- `/core/src/main/java/net/sf/jasperreports/engine/fill/ElementRangeUtil.java`

---

## Key Takeaways

1. **Pagination is controlled at multiple levels**: Report configuration, group settings, band properties, and element properties
2. **The fill engine makes dynamic decisions** based on available space (`columnFooterOffsetY - offsetY`)
3. **Element ranges allow sophisticated content management**: Moving entire groups or footers to new pages
4. **Group breaks drive most page breaks**: When group expression changes, configuration determines if page break occurs
5. **Multiple safeguards prevent bad page breaks**: Min height, keep-together, orphan prevention, etc.
6. **Evaluation modes ensure correct variable values** when refilling bands on new pages
