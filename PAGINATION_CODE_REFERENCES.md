# JasperReports Pagination - Code References and Examples

## Quick Reference Guide

### 1. Key File Paths

```
Fill Engine Core:
/core/src/main/java/net/sf/jasperreports/engine/fill/
  - BaseReportFiller.java          (Abstract base, ~200 lines)
  - JRBaseFiller.java              (Base filler, ~4000 lines)
  - JRVerticalFiller.java          (Main implementation, ~2600 lines)
  - JRHorizontalFiller.java        (Column-based implementation)

Group and Break Configuration:
/core/src/main/java/net/sf/jasperreports/engine/
  - JRGroup.java                   (Group interface definition)
  - JRBreak.java                   (Break element interface)
  - JRReport.java                  (Report interface)

Fill-Time Group and Band:
/core/src/main/java/net/sf/jasperreports/engine/fill/
  - JRFillGroup.java               (Fill-time group wrapper)
  - JRFillBand.java                (Fill-time band)
  - JRFillSection.java             (Fill-time section)

Element Range Management:
/core/src/main/java/net/sf/jasperreports/engine/fill/
  - ElementRange.java              (Interface)
  - SimpleElementRange.java        (Basic implementation)
  - ElementRangeUtil.java          (Utilities)
```

---

## 2. Code Snippets by Functionality

### 2.1 Detecting Group Change and Page Break Decision

**File**: `JRVerticalFiller.java` Lines 596-611

```java
if ((group.isStartNewPage() || group.isResetPageNumber()) && !isNewPage)
{
    // PAGE BREAK DECISION
    fillPageBreak(
        group.isResetPageNumber(),
        isCrtRecordOnPage ? JRExpression.EVALUATION_DEFAULT : JRExpression.EVALUATION_OLD,
        JRExpression.EVALUATION_DEFAULT,
        true
    );
}
else if (group.isStartNewColumn() && !isNewColumn)
{
    // COLUMN BREAK DECISION
    fillColumnBreak(
        isCrtRecordOnColumn ? JRExpression.EVALUATION_DEFAULT : JRExpression.EVALUATION_OLD,
        JRExpression.EVALUATION_DEFAULT
    );
}
```

### 2.2 Checking Available Space

**File**: `JRVerticalFiller.java` Line 794

```java
// Check if detail band fits in available space
while (detailBand.getBreakHeight() > columnFooterOffsetY - offsetY)
{
    fillColumnBreak(
        isCrtRecordOnColumn ? JRExpression.EVALUATION_DEFAULT : JRExpression.EVALUATION_OLD,
        JRExpression.EVALUATION_DEFAULT
    );
}
```

### 2.3 Minimum Height Check

**File**: `JRVerticalFiller.java` Lines 626-628

```java
// Group won't fit: need minimum space
while (groupHeaderBand.getBreakHeight() > columnFooterOffsetY - offsetY ||
       (isFirstHeaderBandToPrint && group.getMinHeightToStartNewPage() > columnFooterOffsetY - offsetY))
{
    fillColumnBreak(...);
}
```

### 2.4 Keep-Together Element Range Setup

**File**: `JRVerticalFiller.java` Lines 649-686

```java
ElementRange elementRange = null;

if ((group.isKeepTogether() && !isNewColumn) || group.getMinDetailsToStartFromTop() > 0)
{
    elementRange = group.getKeepTogetherElementRange();
    
    if (elementRange == null)
    {
        // Create element range to track group content
        elementRange = new SimpleElementRange(getCurrentPage(), columnIndex, offsetY);
        group.setKeepTogetherElementRange(elementRange);
    }
}

// Render group header
if (groupHeaderBand.isToPrint())
{
    fillColumnBand(groupHeaderBand, JRExpression.EVALUATION_DEFAULT, false);
    
    // Expand element range to include rendered content
    ElementRange newElementRange = new SimpleElementRange(getCurrentPage(), columnIndex, offsetY);
    ElementRangeUtil.expandOrIgnore(elementRange, newElementRange);
}
```

### 2.5 Page Break Implementation - Content Move

**File**: `JRVerticalFiller.java` Lines 2343-2431

```java
// Determine what content needs to move to new page
JRFillGroup keepTogetherGroup = getKeepTogetherGroup();

ElementRange elementRangeToMove = null;
ElementRange elementRangeToMove2 = null;
if (keepTogetherGroup != null)
{
    elementRangeToMove = keepTogetherGroup.getKeepTogetherElementRange();
}
else if (orphanGroupFooterDetailElementRange != null)
{
    elementRangeToMove = orphanGroupFooterDetailElementRange;
    elementRangeToMove2 = orphanGroupFooterElementRange;
}

// Remove elements from current page
ElementRangeContents elementsToMove2 = null;
if (elementRangeToMove2 != null)
{
    elementsToMove2 = ElementRangeUtil.removeContent(elementRangeToMove2, delayedActions);
}
ElementRangeContents elementsToMove = null;
if (elementRangeToMove != null)
{
    elementsToMove = ElementRangeUtil.removeContent(elementRangeToMove, delayedActions);
}

// Create new page
addPage(isResetPageNumber);

// Add elements to new page with Y-offset adjustment
if (elementRangeToMove != null)
{
    ElementRangeUtil.addContent(
        printPage,
        currentPageIndex(),
        elementsToMove,
        (columnIndex - elementRangeToMove.getColumnIndex()) * (columnSpacing + columnWidth),
        offsetY - elementRangeToMove.getTopY(),
        delayedActions
    );
    offsetY = offsetY + elementRangeToMove.getBottomY() - elementRangeToMove.getTopY();
}
```

### 2.6 Page Height Setup

**File**: `JRVerticalFiller.java` Lines 95-108

```java
@Override
protected void setPageHeight(int pageHeight)
{
    this.pageHeight = pageHeight;
    
    // Reserve space for footers at bottom of page
    columnFooterOffsetY = pageHeight - bottomMargin - pageFooter.getHeight() - columnFooter.getHeight();
    
    // Last page may have different footer height
    lastPageColumnFooterOffsetY = pageHeight - bottomMargin - lastPageFooter.getHeight() - columnFooter.getHeight();
    
    if (log.isDebugEnabled())
    {
        log.debug("Filler " + fillerId + " - pageHeight: " + pageHeight
                + ", columnFooterOffsetY: " + columnFooterOffsetY
                + ", lastPageColumnFooterOffsetY: " + lastPageColumnFooterOffsetY);
    }
}
```

### 2.7 Report Filling Main Loop

**File**: `JRVerticalFiller.java` Lines 113-127

```java
@continuable
protected synchronized void fillReport() throws JRException
{
    setLastPageFooter(false);
    
    if (next())
    {
        fillReportStart();        // Title, page header, column header, initial group headers
        
        while (next())
        {
            fillReportContent();  // For each data record: group headers, detail, group footers
        }
        
        fillReportEnd();          // Remaining group footers, summary
    }
    else
    {
        // Handle whenNoDataType (NO_DATA, BLANK_PAGE, ALL_SECTIONS_NO_DETAIL)
    }
}
```

### 2.8 Group Header and Footer Logic

**File**: `JRVerticalFiller.java` Lines 564-578 (Group Headers)

```java
private void fillGroupHeaders(boolean isFillAll) throws JRException
{
    if (groups != null && groups.length > 0)
    {
        for (int i = 0; i < groups.length; i++)
        {
            JRFillGroup group = groups[i];
            
            // Fill header only if all groups filling or this group changed
            if (isFillAll || group.hasChanged())
            {
                fillGroupHeader(group);  // Triggers page/column break if configured
            }
        }
    }
}
```

**File**: `JRVerticalFiller.java` Lines 892-964 (Group Footers)

```java
@continuable
private void fillGroupFooters(boolean isFillAll) throws JRException
{
    if (groups != null && groups.length > 0)
    {
        byte evaluation = (isFillAll) ? JRExpression.EVALUATION_DEFAULT : JRExpression.EVALUATION_OLD;
        
        // Process in reverse order (innermost to outermost)
        for (int i = groups.length - 1; i >= 0; i--)
        {
            JRFillGroup group = groups[i];
            
            if (isFillAll || group.hasChanged())
            {
                fillGroupFooter(group, evaluation);
                group.setKeepTogetherElementRange(null);
            }
        }
    }
}
```

---

## 3. Configuration Examples

### 3.1 JRGroup Configuration (from JRGroup.java)

```java
// Starting a new page for a group
group.setStartNewPage(true);        // New page on group change
group.setResetPageNumber(true);     // Also reset page counter

// Or starting a new column
group.setStartNewColumn(true);

// Minimum space required on current page
group.setMinHeightToStartNewPage(100);

// Minimum details before moving to new column
group.setMinDetailsToStartFromTop(3);

// Prevent splitting group content
group.setKeepTogether(true);

// Prevent footer without detail
group.setPreventOrphanFooter(true);

// Reprint header when group spans pages/columns
// (configured in report, not settable)
group.isReprintHeaderOnEachPage();
group.isReprintHeaderOnEachColumn();

// Control footer position
group.setFooterPosition(FooterPositionEnum.NORMAL);      // Immediate
group.setFooterPosition(FooterPositionEnum.STACK_AT_BOTTOM);
group.setFooterPosition(FooterPositionEnum.FORCE_AT_BOTTOM);
group.setFooterPosition(FooterPositionEnum.COLLATE_AT_BOTTOM);
```

### 3.2 Break Element (from JRBreak.java)

```java
// Break element configuration
break.setType(BreakTypeEnum.PAGE);      // Page break
break.setType(BreakTypeEnum.COLUMN);    // Column break

// Conditional break
break.setPrintWhenExpression(
    new JRDesignExpression("$V{PAGE_NUMBER} > 1")
);

// Float within band
break.setPositionType(PositionTypeEnum.FLOAT);
```

---

## 4. State Variables During Filling

### 4.1 Offset and Position Tracking

```java
// Current vertical position on page/column (pixels from top)
protected int offsetY;

// Current horizontal position on page/column (pixels from left)
protected int offsetX;

// Current column index (0 = leftmost)
protected int columnIndex;

// Y-coordinate where column footer should appear
protected int columnFooterOffsetY;

// Y-coordinate for last page footer position
protected int lastPageColumnFooterOffsetY;
```

### 4.2 Break and Page Tracking

```java
// Flag to prevent infinite loops when creating pages
protected boolean isCreatingNewPage;

// Flag indicating we just created a new page
protected boolean isNewPage;

// Flag indicating we just created a new column
protected boolean isNewColumn;

// Flag indicating we're on the first band of entire report
protected boolean isFirstPageBand;

// Flag indicating we're on the first band of current column
protected boolean isFirstColumnBand;

// Flag indicating current record data has appeared on current page
protected boolean isCrtRecordOnPage;

// Flag indicating current record data has appeared on current column
protected boolean isCrtRecordOnColumn;
```

### 4.3 Element Range Tracking

```java
// Tracks group content for keep-together feature
protected ElementRange keepTogetherElementRange;

// Tracks detail for orphan footer prevention
protected ElementRange orphanGroupFooterDetailElementRange;

// Tracks orphan footer content
protected ElementRange orphanGroupFooterElementRange;

// Tracks floating column footer
protected ElementRange floatColumnFooterElementRange;

// Tracks group footer with special position
protected GroupFooterElementRange groupFooterPositionElementRange;
```

---

## 5. Evaluation Modes

From `JRExpression.java`:

```java
// Evaluation with current/new record data
public static final byte EVALUATION_DEFAULT = 0;

// Evaluation with previous record data (for footers)
public static final byte EVALUATION_OLD = 1;

// Estimated evaluation (for printWhenExpression preview)
public static final byte EVALUATION_ESTIMATED = 2;

// Used for deferred evaluations
public static final byte EVALUATION_DEFERRED = 3;
```

How they're used during page breaks:
- `fillPageBreak(evalPrevPage, evalNextPage)`: evalPrevPage fills footers with old data, evalNextPage fills headers with new data
- `fillGroupHeader()`: Uses EVALUATION_DEFAULT for group header variables
- `fillGroupFooter()`: Uses EVALUATION_OLD or EVALUATION_DEFAULT depending on context

---

## 6. Exception Messages

From `JRBaseFiller.java`:

```java
// Infinite loop creating pages (e.g., band larger than page)
EXCEPTION_MESSAGE_KEY_INFINITE_LOOP_CREATING_NEW_PAGE

// Page header won't fit on page
EXCEPTION_MESSAGE_KEY_PAGE_HEADER_OVERFLOW_INFINITE_LOOP

// Column header won't fit in column
EXCEPTION_MESSAGE_KEY_COLUMN_HEADER_OVERFLOW_INFINITE_LOOP

// Keep-together content doesn't fit on page
EXCEPTION_MESSAGE_KEY_KEEP_TOGETHER_CONTENT_DOES_NOT_FIT

// Circular dependency in element evaluation
EXCEPTION_MESSAGE_KEY_CIRCULAR_DEPENDENCY_FOUND
```

---

## 7. Properties for Pagination Control

### 7.1 Pagination Disabling

```
Property: net.sf.jasperreports.engine.fill.pagination
Values: true (default) or false
Effect: When false, ignores page height and creates single virtual page
```

### 7.2 Page Break in Non-Paginated Reports

```
Property: net.sf.jasperreports.page.break.no.pagination
Values: 
  - "ignore" (default): breaks ignored when pagination disabled
  - "apply": breaks still honored even without pagination
Scope: Context, Report, or Break element level
```

### 7.3 Band Overflow Handling

```
Band properties affect overflow:
- isSplitPrevented(): Prevents splitting, triggers new page instead
- isSplitTypePreventInhibited(): Allows split even if splitPrevented is true
```

---

## 8. Test Cases Reference

Sample test cases that demonstrate pagination:

```
/tests/src/test/java/net/sf/jasperreports/groups/startnewpage/
  - StartNewPageTest.java

/demo/samples/nopagebreak/
  - NoPageBreakApp.java

/tests/src/test/java/net/sf/jasperreports/async/
  - GroupKeepTogetherPageUpdateTest.java
```

---

## 9. Debug Logging

Enable debug logging to trace pagination:

```
Logger: net.sf.jasperreports.engine.fill.JRVerticalFiller
Examples of debug output:
  - "Fill <ID>: detail at <Y>"
  - "Filler <ID> - pageHeight: <height>, columnFooterOffsetY: <Y>"
  - "Fill <ID>: <groupName> header at <Y>"
```

---

## Key Method Call Sequences

### Sequence 1: Normal Record Processing
```
fillReportContent()
  -> fillGroupHeaders(false)
       -> fillGroupHeader() [if group changed]
            -> [if isStartNewPage] fillPageBreak() [creates new page]
            -> [if isStartNewColumn] fillColumnBreak() [creates new column]
            -> fillColumnBand() [render header]
  -> fillDetail() [render detail band]
       -> [if overflow] fillColumnBreak() [or fillPageBreak()]
       -> fillColumnBand() [render detail]
  -> fillGroupFooters(false)
       -> fillGroupFooter() [if group changed]
            -> fillColumnBand() [render footer]
            -> [if preventOrphanFooter] may trigger break
```

### Sequence 2: Summary Rendering
```
fillSummary()
  -> [various conditions check available space]
  -> fillSummaryNoLastFooterSamePage()
       -> [if doesn't fit] fillPageBreak()
       -> fillSummaryOverflow() [handle multiple pages]
```

### Sequence 3: Page Break Process
```
fillPageBreak(resetPageNumber, evalPrevPage, evalNextPage, reprintHeaders)
  -> fillColumnFooter(evalPrevPage)
  -> fillPageFooter(evalPrevPage)
  -> resolvePageBoundElements()
  -> ElementRangeUtil.removeContent() [extract keep-together or orphan content]
  -> addPage(resetPageNumber)
  -> fillPageHeader(evalNextPage)
  -> fillColumnHeader(evalNextPage)
  -> [if reprintHeaders] fillGroupHeadersReprint()
  -> ElementRangeUtil.addContent() [add moved content with Y-offset]
```

---

## Performance Considerations

1. **Element Range Operations**: O(n) where n = elements to move
2. **Group Expression Evaluation**: Once per record
3. **Page/Column Creation**: Amortized O(1)
4. **Variable Resolution**: O(v) where v = variables

Pagination performance is generally not a bottleneck unless:
- Very large reports with thousands of page breaks
- Keep-together with massive groups
- Custom variable resolution logic
