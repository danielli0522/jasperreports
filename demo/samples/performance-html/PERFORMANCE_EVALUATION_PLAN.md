# JasperReports HTML动态分页性能评估方案

## 文档信息

- **版本**: v1.0
- **日期**: 2025-01-08
- **目标**: 全面评估JasperReports在不同数据量和配置下的性能表现，为技术选型提供数据支撑

---

## 目录

1. [项目概述](#1-项目概述)
2. [测试范围](#2-测试范围)
3. [架构设计](#3-架构设计)
4. [数据模型设计](#4-数据模型设计)
5. [后端实现方案](#5-后端实现方案)
6. [前端实现方案](#6-前端实现方案)
7. [报表模板设计](#7-报表模板设计)
8. [性能指标体系](#8-性能指标体系)
9. [测试矩阵](#9-测试矩阵)
10. [API接口定义](#10-api接口定义)
11. [部署与运行](#11-部署与运行)
12. [预期成果](#12-预期成果)

---

## 1. 项目概述

### 1.1 背景

在选择报表引擎时，性能和稳定性是关键考量因素。本项目旨在通过系统化的性能测试，评估JasperReports在以下场景下的表现：

- 不同数据量级别（5K ~ 500K）
- 不同虚拟化配置
- HTML动态分页场景
- 明细报表 + 总计

### 1.2 核心目标

1. **量化性能指标**: 精确测量填充时间、渲染时间、内存占用等关键指标
2. **虚拟化方案对比**: 评估4种虚拟化器在50万数据下的表现差异
3. **用户体验评估**: 测量首页渲染时间、分页响应速度
4. **技术选型依据**: 为生产环境配置提供数据支撑和推荐方案

### 1.3 技术特点

- **流式数据源**: 按需生成数据，避免内存溢出
- **动态分页**: 后台服务按需返回每一页HTML
- **实时监控**: 前端实时显示测试进度和性能指标
- **可交互测试**: 通过Web界面触发测试，查看结果

---

## 2. 测试范围

### 2.1 数据量级别

| 级别 | 记录数 | 测试目的 |
|------|--------|---------|
| 小规模 | 5,000 | 基准测试，验证功能正确性 |
| 中规模 | 10,000 | 常规业务场景 |
| 大规模 | 100,000 | 高负载场景 |
| 超大规模 | 500,000 | 极限场景，测试虚拟化效果 |

### 2.2 虚拟化方案

针对**500,000条数据**，对比以下方案：

| 方案 | 类型 | 内存保留页数 | 存储方式 | 适用场景 |
|------|------|------------|---------|---------|
| **无虚拟化** | - | 全部 | 内存 | 小数据量（<10K） |
| **File** | JRFileVirtualizer | 2 | 多个临时文件 | 中等数据量（10K-50K） |
| **Swap** | JRSwapFileVirtualizer | 3 | 单个交换文件 | 大数据量（50K-100K） |
| **Gzip** | JRGzipVirtualizer | 5 | 内存压缩 | 超大数据量（100K+） |

### 2.3 报表类型

**订单明细报表** (Order Detail Report)

- **字段数量**: 20个业务字段
- **布局**: 横向A4 (Landscape)
- **总计**: 数量总和、金额总和、平均订单金额
- **输出格式**: HTML（支持动态分页）

### 2.4 测试矩阵

**总计7组测试**:

| 测试ID | 数据量 | 虚拟化 | 测试重点 |
|--------|--------|--------|---------|
| T1 | 5,000 | None | 基准性能 |
| T2 | 10,000 | None | 常规性能 |
| T3 | 100,000 | None | 高负载性能 |
| T4 | 500,000 | None | 无虚拟化极限 |
| T5 | 500,000 | File | 文件虚拟化效果 |
| T6 | 500,000 | Swap | 交换文件虚拟化效果 |
| T7 | 500,000 | Gzip | 压缩虚拟化效果 |

---

## 3. 架构设计

### 3.1 整体架构

```
┌─────────────────────────────────────────────────────┐
│                   浏览器客户端                         │
│  ┌───────────────────────────────────────────────┐  │
│  │         测试控制台 (Dashboard)                  │  │
│  │  ┌─────────────┐  ┌─────────────────────────┐ │  │
│  │  │ 测试配置面板 │  │  实时进度监控            │ │  │
│  │  │ - 数据量     │  │  ━━━━━━━━━ 45%         │ │  │
│  │  │ - 虚拟化     │  │  6,485 records/sec     │ │  │
│  │  │ - [启动测试] │  │  剩余时间: 8s           │ │  │
│  │  └─────────────┘  └─────────────────────────┘ │  │
│  │  ┌───────────────────────────────────────────┐ │  │
│  │  │  性能指标仪表盘                             │ │  │
│  │  │  - 填充时间: 15.42s                        │ │  │
│  │  │  - 首页渲染: 0.234s                        │ │  │
│  │  │  - 完全渲染: 18.65s                        │ │  │
│  │  │  - 峰值内存: 1.2GB                         │ │  │
│  │  └───────────────────────────────────────────┘ │  │
│  │  ┌───────────────────────────────────────────┐ │  │
│  │  │  测试结果对比表                             │ │  │
│  │  │  [数据量对比] [虚拟化对比]                  │ │  │
│  │  └───────────────────────────────────────────┘ │  │
│  └───────────────────────────────────────────────┘  │
│                                                      │
│  ┌───────────────────────────────────────────────┐  │
│  │       报表查看器 (Report Viewer)                │  │
│  │  ┌───────────────────────────────────────────┐ │  │
│  │  │ 分页导航                                   │ │  │
│  │  │ [首页][上一页] 1/334 [下一页][尾页]         │ │  │
│  │  │ 跳转: [___] [GO]  当前页渲染: 0.156s      │ │  │
│  │  └───────────────────────────────────────────┘ │  │
│  │  ┌───────────────────────────────────────────┐ │  │
│  │  │                                           │ │  │
│  │  │        报表内容区域                        │ │  │
│  │  │        (动态加载HTML)                      │ │  │
│  │  │                                           │ │  │
│  │  └───────────────────────────────────────────┘ │  │
│  └───────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────┘
                        ↕
              HTTP REST API (JSON)
                        ↕
┌─────────────────────────────────────────────────────┐
│              后台服务 (Java Servlets)                 │
│  ┌───────────────────────────────────────────────┐  │
│  │  PerformanceTestServlet                       │  │
│  │  - POST /api/test/start                       │  │
│  │  - GET  /api/test/progress/{testId}           │  │
│  │  - GET  /api/test/results/{testId}            │  │
│  └───────────────────────────────────────────────┘  │
│  ┌───────────────────────────────────────────────┐  │
│  │  ReportViewerServlet                          │  │
│  │  - GET /api/report/page/{testId}/{pageNum}    │  │
│  │  - GET /api/report/metrics/{testId}           │  │
│  └───────────────────────────────────────────────┘  │
│                        ↕                            │
│  ┌───────────────────────────────────────────────┐  │
│  │  PerformanceEvaluator (测试引擎)               │  │
│  │  - 管理测试生命周期                            │  │
│  │  - 记录性能指标                                │  │
│  │  - 缓存测试结果                                │  │
│  └───────────────────────────────────────────────┘  │
│                        ↕                            │
│  ┌───────────────────────────────────────────────┐  │
│  │  JasperReports引擎                             │  │
│  │  ┌─────────────────┐  ┌──────────────────┐    │  │
│  │  │ 数据源层         │  │ 虚拟化层          │    │  │
│  │  │ OrderPerformance│  │ VirtualizerFactory│    │  │
│  │  │ DataSource      │  │ - File/Swap/Gzip │    │  │
│  │  └─────────────────┘  └──────────────────┘    │  │
│  │  ┌─────────────────┐  ┌──────────────────┐    │  │
│  │  │ 报表填充         │  │ HTML导出          │    │  │
│  │  │ JasperFillMgr   │  │ HtmlExporter     │    │  │
│  │  └─────────────────┘  └──────────────────┘    │  │
│  └───────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────┘
```

### 3.2 技术栈

**后端**:
- JasperReports 6.x
- Java Servlet API 3.1+
- Gson (JSON序列化)
- SLF4J + Logback (日志)

**前端**:
- HTML5 + CSS3
- Vanilla JavaScript (ES6+)
- Chart.js (图表可视化)
- Fetch API (异步通信)

**构建工具**:
- Maven 3.6+
- Tomcat 7/8 (Servlet容器)

### 3.3 数据流

#### 测试流程
```
1. 用户操作
   └─> 选择配置(数据量、虚拟化) -> 点击[启动测试]

2. 前端处理
   └─> POST /api/test/start -> 轮询 /api/test/progress

3. 后端处理
   └─> PerformanceEvaluator.startTest()
       ├─> 创建数据源 (OrderPerformanceDataSource)
       ├─> 配置虚拟化器 (VirtualizerFactory)
       ├─> 填充报表 (记录填充时间)
       ├─> 导出HTML (记录导出时间、首页时间)
       └─> 保存结果 (PerformanceMetrics)

4. 结果展示
   └─> GET /api/test/results/{testId} -> 更新仪表盘
```

#### 分页查看流程
```
1. 用户操作
   └─> 点击[查看报表] -> 加载首页

2. 前端处理
   └─> GET /api/report/page/{testId}/1
       ├─> 记录开始时间
       ├─> 渲染HTML到DOM
       ├─> 计算渲染时间
       └─> 显示"首页渲染: 0.234s"

3. 用户翻页
   └─> 点击[下一页] -> GET /api/report/page/{testId}/2
       └─> 显示"当前页渲染: 0.156s"
```

---

## 4. 数据模型设计

### 4.1 订单明细数据结构

**20个字段** (Order Detail Fields):

| 序号 | 字段名 | 类型 | 说明 | 示例 |
|-----|--------|------|------|------|
| 1 | Id | Integer | 记录序号 | 1, 2, 3... |
| 2 | OrderId | String | 订单编号 | ORD00000001 |
| 3 | OrderDate | Date | 订单日期 | 2024-03-15 |
| 4 | CustomerName | String | 客户名称 | ABC Corporation |
| 5 | CustomerCode | String | 客户编码 | CUST1001 |
| 6 | ProductName | String | 产品名称 | Laptop Pro 15 |
| 7 | ProductCode | String | 产品编码 | PROD-LP-001 |
| 8 | Category | String | 产品类别 | Electronics |
| 9 | Quantity | Integer | 数量 | 5 |
| 10 | UnitPrice | BigDecimal | 单价 | 1299.99 |
| 11 | TotalAmount | BigDecimal | 总金额 | 6499.95 |
| 12 | Discount | BigDecimal | 折扣 | 0.10 (10%) |
| 13 | NetAmount | BigDecimal | 净额 | 5849.96 |
| 14 | SalesRep | String | 销售代表 | John Smith |
| 15 | Region | String | 地区 | North America |
| 16 | Status | String | 状态 | Shipped |
| 17 | Priority | String | 优先级 | High |
| 18 | ShippingMethod | String | 配送方式 | Express |
| 19 | DeliveryDate | Date | 交货日期 | 2024-03-20 |
| 20 | Warehouse | String | 仓库 | Warehouse-A |

**额外字段**（可选）:
- TrackingNumber: String - 追踪号码
- Weight: BigDecimal - 重量（kg）

### 4.2 总计字段

| 字段 | 计算方式 | 类型 |
|------|---------|------|
| TotalRecords | COUNT(*) | Integer |
| TotalQuantity | SUM(Quantity) | Long |
| TotalAmount | SUM(TotalAmount) | BigDecimal |
| TotalNetAmount | SUM(NetAmount) | BigDecimal |
| AverageOrderValue | AVG(NetAmount) | BigDecimal |

### 4.3 数据生成策略

**流式生成** (Streaming Generation):

```java
public class OrderPerformanceDataSource implements JRDataSource {
    private int currentRecord = -1;
    private final int totalRecords;

    // 预定义数据池（避免重复创建对象）
    private static final String[] CUSTOMER_NAMES = {
        "ABC Corporation", "XYZ Industries", "Global Tech",
        "Prime Solutions", "Elite Systems", ...
    };

    private static final String[] PRODUCT_NAMES = {
        "Laptop Pro 15", "Desktop Workstation", "Tablet Air",
        "Smartphone X", "Monitor 27\"", ...
    };

    private static final String[] REGIONS = {
        "North America", "Europe", "Asia Pacific", "Latin America"
    };

    @Override
    public boolean next() {
        currentRecord++;

        // 性能监控：每10000条记录报告进度
        if (currentRecord > 0 && currentRecord % 10000 == 0) {
            reportProgress();
        }

        return currentRecord < totalRecords;
    }

    @Override
    public Object getFieldValue(JRField field) {
        String fieldName = field.getName();

        // 使用记录ID作为随机种子，确保数据可重现
        Random rand = new Random(currentRecord * 31L);

        switch (fieldName) {
            case "Id":
                return currentRecord + 1;

            case "OrderId":
                return String.format("ORD%08d", currentRecord + 1);

            case "OrderDate":
                LocalDate baseDate = LocalDate.of(2024, 1, 1);
                return Date.from(baseDate.plusDays(rand.nextInt(365))
                    .atStartOfDay(ZoneId.systemDefault()).toInstant());

            case "CustomerName":
                return CUSTOMER_NAMES[rand.nextInt(CUSTOMER_NAMES.length)];

            case "Quantity":
                return rand.nextInt(100) + 1;

            case "UnitPrice":
                double price = 100 + rand.nextDouble() * 9900;
                return new BigDecimal(price).setScale(2, RoundingMode.HALF_UP);

            case "TotalAmount":
                int qty = rand.nextInt(100) + 1;
                double unitPrice = 100 + rand.nextDouble() * 9900;
                return new BigDecimal(qty * unitPrice)
                    .setScale(2, RoundingMode.HALF_UP);

            // ... 其他字段
        }
    }
}
```

**优势**:
1. **内存高效**: 不存储任何数据，按需生成
2. **可重现性**: 使用固定种子，每次测试数据一致
3. **性能监控**: 实时报告数据生成进度
4. **真实性**: 数据分布和值范围贴近实际业务

---

## 5. 后端实现方案

### 5.1 核心组件

#### 5.1.1 OrderPerformanceDataSource.java

**位置**: `src/datasource/OrderPerformanceDataSource.java`

**职责**:
- 实现JRDataSource接口
- 按需生成20字段订单数据
- 内置性能监控和进度报告

**关键代码**:
```java
public class OrderPerformanceDataSource implements JRDataSource {
    private int currentRecord = -1;
    private final int totalRecords;
    private long startTime;
    private long lastReportTime;

    // 性能监控回调
    private Consumer<ProgressInfo> progressCallback;

    public OrderPerformanceDataSource(int totalRecords) {
        this.totalRecords = totalRecords;
        this.startTime = System.currentTimeMillis();
        this.lastReportTime = startTime;
    }

    @Override
    public boolean next() throws JRException {
        currentRecord++;

        // 每10000条记录报告一次进度
        if (currentRecord > 0 && currentRecord % 10000 == 0) {
            reportProgress();
        }

        return currentRecord < totalRecords;
    }

    private void reportProgress() {
        long now = System.currentTimeMillis();
        long elapsed = now - lastReportTime;
        double speed = 10000.0 / (elapsed / 1000.0);

        if (progressCallback != null) {
            progressCallback.accept(new ProgressInfo(
                currentRecord,
                totalRecords,
                speed,
                now - startTime
            ));
        }

        lastReportTime = now;
    }

    @Override
    public Object getFieldValue(JRField field) throws JRException {
        // 数据生成逻辑（详见4.3节）
    }
}
```

#### 5.1.2 VirtualizerFactory.java

**位置**: `src/engine/VirtualizerFactory.java`

**职责**:
- 根据配置创建合适的虚拟化器
- 提供统一的虚拟化器接口

**代码**:
```java
public class VirtualizerFactory {

    public enum VirtualizerType {
        NONE,
        FILE,
        SWAP,
        GZIP
    }

    public static JRVirtualizer createVirtualizer(VirtualizerType type) {
        switch (type) {
            case FILE:
                // 内存中保留2页
                return new JRFileVirtualizer(2, "target/tmp");

            case SWAP:
                // 创建100MB初始交换文件
                JRSwapFile swapFile = new JRSwapFile(
                    "target/swap",
                    100 * 1024 * 1024,  // 100MB
                    1024                // 1KB blocks
                );
                return new JRSwapFileVirtualizer(3, swapFile, true);

            case GZIP:
                // 内存中保留5页，其他压缩
                return new JRGzipVirtualizer(5);

            case NONE:
            default:
                return null;
        }
    }

    public static void cleanup(JRVirtualizer virtualizer) {
        if (virtualizer != null) {
            virtualizer.cleanup();
        }
    }
}
```

#### 5.1.3 PerformanceMetrics.java

**位置**: `src/engine/PerformanceMetrics.java`

**职责**:
- 记录所有性能指标
- 提供JSON序列化

**数据结构**:
```java
public class PerformanceMetrics {
    private String testId;
    private int recordCount;
    private String virtualizerType;

    // 时间指标（毫秒）
    private long fillTime;              // 报表填充时间
    private long firstPageRenderTime;   // 首页渲染时间
    private long fullRenderTime;        // 完全渲染时间
    private long totalTime;             // 总耗时

    // 内存指标（字节）
    private long initialMemory;
    private long peakMemory;
    private long finalMemory;

    // 吞吐量指标
    private double recordsPerSecond;    // 记录/秒
    private double pagesPerSecond;      // 页面/秒

    // 输出指标
    private int totalPages;
    private long outputFileSize;        // 字节

    // 时间戳
    private long timestamp;

    // Getters and Setters...

    public String toJson() {
        return new Gson().toJson(this);
    }

    public static PerformanceMetrics fromJson(String json) {
        return new Gson().fromJson(json, PerformanceMetrics.class);
    }
}
```

#### 5.1.4 PerformanceEvaluator.java

**位置**: `src/engine/PerformanceEvaluator.java`

**职责**:
- 测试引擎核心
- 管理测试生命周期
- 记录性能指标

**关键方法**:
```java
public class PerformanceEvaluator {

    private static final Map<String, TestSession> activeSessions =
        new ConcurrentHashMap<>();

    /**
     * 启动性能测试
     */
    public String startTest(int recordCount, VirtualizerType virtualizerType) {
        String testId = generateTestId();
        TestSession session = new TestSession(testId, recordCount, virtualizerType);
        activeSessions.put(testId, session);

        // 在后台线程执行测试
        new Thread(() -> executeTest(session)).start();

        return testId;
    }

    /**
     * 执行测试
     */
    private void executeTest(TestSession session) {
        PerformanceMetrics metrics = new PerformanceMetrics();
        metrics.setTestId(session.getTestId());
        metrics.setRecordCount(session.getRecordCount());
        metrics.setVirtualizerType(session.getVirtualizerType().name());

        JRVirtualizer virtualizer = null;

        try {
            session.setStatus(TestStatus.PREPARING);

            // 记录初始内存
            Runtime runtime = Runtime.getRuntime();
            runtime.gc();
            long initialMemory = runtime.totalMemory() - runtime.freeMemory();
            metrics.setInitialMemory(initialMemory);

            // 1. 创建数据源
            session.setStatus(TestStatus.CREATING_DATASOURCE);
            OrderPerformanceDataSource dataSource =
                new OrderPerformanceDataSource(session.getRecordCount());

            // 设置进度回调
            dataSource.setProgressCallback(progress -> {
                session.setProgress(progress);
            });

            // 2. 配置虚拟化器
            virtualizer = VirtualizerFactory.createVirtualizer(
                session.getVirtualizerType()
            );

            // 3. 准备报表参数
            Map<String, Object> parameters = new HashMap<>();
            if (virtualizer != null) {
                parameters.put(JRParameter.REPORT_VIRTUALIZER, virtualizer);
            }

            // 4. 加载报表模板
            session.setStatus(TestStatus.LOADING_TEMPLATE);
            String reportPath = "reports/OrderDetailReport.jasper";

            // 5. 填充报表
            session.setStatus(TestStatus.FILLING);
            long fillStartTime = System.currentTimeMillis();

            JasperPrint jasperPrint = JasperFillManager.fillReport(
                reportPath, parameters, dataSource
            );

            long fillTime = System.currentTimeMillis() - fillStartTime;
            metrics.setFillTime(fillTime);
            metrics.setTotalPages(jasperPrint.getPages().size());

            // 记录峰值内存
            long peakMemory = runtime.totalMemory() - runtime.freeMemory();
            metrics.setPeakMemory(peakMemory);

            // 6. 导出HTML（首页）
            session.setStatus(TestStatus.EXPORTING_FIRST_PAGE);
            long firstPageStart = System.currentTimeMillis();

            String firstPageHtml = exportPage(jasperPrint, 0);

            long firstPageTime = System.currentTimeMillis() - firstPageStart;
            metrics.setFirstPageRenderTime(firstPageTime);

            // 7. 导出完整HTML（可选：仅导出分页索引）
            session.setStatus(TestStatus.EXPORTING_FULL);
            long fullExportStart = System.currentTimeMillis();

            exportFullReport(jasperPrint, session.getTestId());

            long fullRenderTime = System.currentTimeMillis() - fullExportStart;
            metrics.setFullRenderTime(fullRenderTime);

            // 8. 计算总耗时
            metrics.setTotalTime(fillTime + fullRenderTime);

            // 9. 计算吞吐量
            double recordsPerSec = session.getRecordCount() / (fillTime / 1000.0);
            metrics.setRecordsPerSecond(recordsPerSec);

            double pagesPerSec = jasperPrint.getPages().size() /
                                (fullRenderTime / 1000.0);
            metrics.setPagesPerSecond(pagesPerSec);

            // 10. 保存JasperPrint到session
            session.setJasperPrint(jasperPrint);
            session.setMetrics(metrics);
            session.setStatus(TestStatus.COMPLETED);

        } catch (Exception e) {
            session.setStatus(TestStatus.FAILED);
            session.setError(e.getMessage());
            e.printStackTrace();
        } finally {
            // 清理虚拟化器
            if (virtualizer != null) {
                VirtualizerFactory.cleanup(virtualizer);
            }
        }
    }

    /**
     * 导出单页HTML
     */
    private String exportPage(JasperPrint jasperPrint, int pageIndex)
            throws JRException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        HtmlExporter exporter = new HtmlExporter();

        // 配置导出参数
        SimpleExporterInput input = new SimpleExporterInput(jasperPrint);
        exporter.setExporterInput(input);

        SimpleHtmlExporterOutput output =
            new SimpleHtmlExporterOutput(outputStream);
        exporter.setExporterOutput(output);

        SimpleHtmlExporterConfiguration configuration =
            new SimpleHtmlExporterConfiguration();
        configuration.setHtmlHeader("");  // 不输出完整HTML头
        configuration.setHtmlFooter("");  // 不输出HTML尾
        configuration.setBetweenPagesHtml("");

        // 只导出指定页
        configuration.setPageIndex(pageIndex);

        exporter.setConfiguration(configuration);
        exporter.exportReport();

        return outputStream.toString("UTF-8");
    }

    /**
     * 获取测试进度
     */
    public ProgressInfo getProgress(String testId) {
        TestSession session = activeSessions.get(testId);
        if (session == null) {
            return null;
        }
        return session.getProgress();
    }

    /**
     * 获取测试结果
     */
    public PerformanceMetrics getResults(String testId) {
        TestSession session = activeSessions.get(testId);
        if (session == null || session.getMetrics() == null) {
            return null;
        }
        return session.getMetrics();
    }

    /**
     * 获取报表页面
     */
    public String getReportPage(String testId, int pageNumber)
            throws JRException {
        TestSession session = activeSessions.get(testId);
        if (session == null || session.getJasperPrint() == null) {
            return null;
        }

        JasperPrint jasperPrint = session.getJasperPrint();
        if (pageNumber < 1 || pageNumber > jasperPrint.getPages().size()) {
            throw new IllegalArgumentException("Invalid page number");
        }

        return exportPage(jasperPrint, pageNumber - 1);
    }
}
```

#### 5.1.5 TestSession.java

**辅助类**:
```java
public class TestSession {
    private String testId;
    private int recordCount;
    private VirtualizerType virtualizerType;
    private TestStatus status;
    private ProgressInfo progress;
    private PerformanceMetrics metrics;
    private JasperPrint jasperPrint;
    private String error;

    // Getters and Setters...
}

public enum TestStatus {
    PREPARING,
    CREATING_DATASOURCE,
    LOADING_TEMPLATE,
    FILLING,
    EXPORTING_FIRST_PAGE,
    EXPORTING_FULL,
    COMPLETED,
    FAILED
}

public class ProgressInfo {
    private int currentRecords;
    private int totalRecords;
    private double recordsPerSecond;
    private long elapsedTime;
    private double percentage;

    // Getters, Setters, Constructor...
}
```

### 5.2 Servlet实现

#### 5.2.1 PerformanceTestServlet.java

**位置**: `src/servlets/PerformanceTestServlet.java`

```java
@WebServlet("/api/test/*")
public class PerformanceTestServlet extends HttpServlet {

    private PerformanceEvaluator evaluator = new PerformanceEvaluator();
    private Gson gson = new Gson();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String pathInfo = req.getPathInfo();

        if ("/start".equals(pathInfo)) {
            handleStartTest(req, resp);
        } else {
            resp.sendError(404);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String pathInfo = req.getPathInfo();

        if (pathInfo != null && pathInfo.startsWith("/progress/")) {
            String testId = pathInfo.substring("/progress/".length());
            handleGetProgress(testId, resp);
        } else if (pathInfo != null && pathInfo.startsWith("/results/")) {
            String testId = pathInfo.substring("/results/".length());
            handleGetResults(testId, resp);
        } else {
            resp.sendError(404);
        }
    }

    private void handleStartTest(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        // 解析请求参数
        BufferedReader reader = req.getReader();
        JsonObject json = gson.fromJson(reader, JsonObject.class);

        int recordCount = json.get("recordCount").getAsInt();
        String virtualizerStr = json.get("virtualizer").getAsString();

        VirtualizerType virtualizerType =
            VirtualizerType.valueOf(virtualizerStr.toUpperCase());

        // 启动测试
        String testId = evaluator.startTest(recordCount, virtualizerType);

        // 返回测试ID
        JsonObject response = new JsonObject();
        response.addProperty("testId", testId);
        response.addProperty("status", "STARTED");

        sendJsonResponse(resp, response);
    }

    private void handleGetProgress(String testId, HttpServletResponse resp)
            throws IOException {

        ProgressInfo progress = evaluator.getProgress(testId);

        if (progress == null) {
            resp.sendError(404, "Test not found");
            return;
        }

        JsonObject response = new JsonObject();
        response.addProperty("testId", testId);
        response.addProperty("status", progress.getStatus().name());
        response.addProperty("currentRecords", progress.getCurrentRecords());
        response.addProperty("totalRecords", progress.getTotalRecords());
        response.addProperty("percentage", progress.getPercentage());
        response.addProperty("recordsPerSecond", progress.getRecordsPerSecond());
        response.addProperty("elapsedTime", progress.getElapsedTime());

        sendJsonResponse(resp, response);
    }

    private void handleGetResults(String testId, HttpServletResponse resp)
            throws IOException {

        PerformanceMetrics metrics = evaluator.getResults(testId);

        if (metrics == null) {
            resp.sendError(404, "Test results not found");
            return;
        }

        sendJsonResponse(resp, gson.toJsonTree(metrics));
    }

    private void sendJsonResponse(HttpServletResponse resp, Object data)
            throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(gson.toJson(data));
    }
}
```

#### 5.2.2 ReportViewerServlet.java

**位置**: `src/servlets/ReportViewerServlet.java`

```java
@WebServlet("/api/report/*")
public class ReportViewerServlet extends HttpServlet {

    private PerformanceEvaluator evaluator = new PerformanceEvaluator();
    private Gson gson = new Gson();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        String pathInfo = req.getPathInfo();

        if (pathInfo != null && pathInfo.startsWith("/page/")) {
            handleGetPage(pathInfo, resp);
        } else if (pathInfo != null && pathInfo.startsWith("/metrics/")) {
            String testId = pathInfo.substring("/metrics/".length());
            handleGetMetrics(testId, resp);
        } else {
            resp.sendError(404);
        }
    }

    private void handleGetPage(String pathInfo, HttpServletResponse resp)
            throws IOException {

        // 解析路径: /page/{testId}/{pageNumber}
        String[] parts = pathInfo.substring(6).split("/");
        if (parts.length != 2) {
            resp.sendError(400, "Invalid path");
            return;
        }

        String testId = parts[0];
        int pageNumber = Integer.parseInt(parts[1]);

        try {
            long startTime = System.currentTimeMillis();

            String htmlContent = evaluator.getReportPage(testId, pageNumber);

            long renderTime = System.currentTimeMillis() - startTime;

            if (htmlContent == null) {
                resp.sendError(404, "Report not found");
                return;
            }

            // 返回JSON响应
            JsonObject response = new JsonObject();
            response.addProperty("pageNumber", pageNumber);
            response.addProperty("htmlContent", htmlContent);
            response.addProperty("renderTime", renderTime);

            sendJsonResponse(resp, response);

        } catch (Exception e) {
            resp.sendError(500, e.getMessage());
        }
    }

    private void handleGetMetrics(String testId, HttpServletResponse resp)
            throws IOException {

        PerformanceMetrics metrics = evaluator.getResults(testId);

        if (metrics == null) {
            resp.sendError(404, "Test not found");
            return;
        }

        JsonObject response = new JsonObject();
        response.addProperty("totalPages", metrics.getTotalPages());
        response.addProperty("totalRecords", metrics.getRecordCount());
        response.addProperty("recordsPerPage",
            metrics.getRecordCount() / metrics.getTotalPages());
        response.addProperty("fileSize", metrics.getOutputFileSize());
        response.addProperty("generatedAt", metrics.getTimestamp());

        sendJsonResponse(resp, response);
    }

    private void sendJsonResponse(HttpServletResponse resp, Object data)
            throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(gson.toJson(data));
    }
}
```

---

## 6. 前端实现方案

### 6.1 测试控制台 (performance-dashboard.html)

**位置**: `web/performance-dashboard.html`

**功能区域**:
1. 测试配置面板
2. 实时进度监控
3. 性能指标仪表盘
4. 测试结果对比表

**HTML结构**:
```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>JasperReports 性能评估控制台</title>
    <link rel="stylesheet" href="css/dashboard.css">
</head>
<body>
    <div class="container">
        <header>
            <h1>JasperReports 性能评估系统</h1>
            <p>HTML动态分页性能测试</p>
        </header>

        <!-- 测试配置面板 -->
        <section class="config-panel">
            <h2>测试配置</h2>

            <div class="config-group">
                <label>数据量:</label>
                <div class="button-group" id="recordCountGroup">
                    <button class="btn" data-value="5000">5,000</button>
                    <button class="btn active" data-value="10000">10,000</button>
                    <button class="btn" data-value="100000">100,000</button>
                    <button class="btn" data-value="500000">500,000</button>
                </div>
            </div>

            <div class="config-group">
                <label>虚拟化方案:</label>
                <div class="button-group" id="virtualizerGroup">
                    <button class="btn active" data-value="none">无</button>
                    <button class="btn" data-value="file">File</button>
                    <button class="btn" data-value="swap">Swap</button>
                    <button class="btn" data-value="gzip">Gzip</button>
                </div>
            </div>

            <button id="startTestBtn" class="btn btn-primary btn-large">
                启动测试
            </button>
        </section>

        <!-- 实时进度监控 -->
        <section class="progress-panel" id="progressPanel" style="display:none;">
            <h2>测试进度</h2>

            <div class="progress-info">
                <div class="status-badge" id="statusBadge">准备中...</div>
                <div class="test-id">测试ID: <span id="currentTestId"></span></div>
            </div>

            <div class="progress-bar-container">
                <div class="progress-bar" id="progressBar">
                    <div class="progress-fill" id="progressFill" style="width: 0%;">
                        <span id="progressText">0%</span>
                    </div>
                </div>
            </div>

            <div class="progress-stats">
                <div class="stat">
                    <span class="stat-label">已处理记录:</span>
                    <span class="stat-value" id="currentRecords">0</span>
                    <span class="stat-unit">/ <span id="totalRecords">0</span></span>
                </div>
                <div class="stat">
                    <span class="stat-label">处理速度:</span>
                    <span class="stat-value" id="recordsPerSecond">0</span>
                    <span class="stat-unit">条/秒</span>
                </div>
                <div class="stat">
                    <span class="stat-label">已耗时:</span>
                    <span class="stat-value" id="elapsedTime">0</span>
                    <span class="stat-unit">秒</span>
                </div>
            </div>
        </section>

        <!-- 性能指标仪表盘 -->
        <section class="metrics-panel" id="metricsPanel" style="display:none;">
            <h2>性能指标</h2>

            <div class="metrics-grid">
                <div class="metric-card">
                    <div class="metric-icon">⏱️</div>
                    <div class="metric-label">报表填充时间</div>
                    <div class="metric-value" id="fillTime">-</div>
                    <div class="metric-unit">秒</div>
                </div>

                <div class="metric-card highlight">
                    <div class="metric-icon">🚀</div>
                    <div class="metric-label">首页渲染时间</div>
                    <div class="metric-value" id="firstPageTime">-</div>
                    <div class="metric-unit">秒</div>
                </div>

                <div class="metric-card">
                    <div class="metric-icon">📄</div>
                    <div class="metric-label">完全渲染时间</div>
                    <div class="metric-value" id="fullRenderTime">-</div>
                    <div class="metric-unit">秒</div>
                </div>

                <div class="metric-card">
                    <div class="metric-icon">📊</div>
                    <div class="metric-label">总页数</div>
                    <div class="metric-value" id="totalPages">-</div>
                    <div class="metric-unit">页</div>
                </div>

                <div class="metric-card">
                    <div class="metric-icon">💾</div>
                    <div class="metric-label">峰值内存</div>
                    <div class="metric-value" id="peakMemory">-</div>
                    <div class="metric-unit">MB</div>
                </div>

                <div class="metric-card">
                    <div class="metric-icon">⚡</div>
                    <div class="metric-label">处理速度</div>
                    <div class="metric-value" id="throughput">-</div>
                    <div class="metric-unit">条/秒</div>
                </div>
            </div>

            <div class="action-buttons">
                <button id="viewReportBtn" class="btn btn-success">
                    查看生成的报表
                </button>
                <button id="runAnotherTestBtn" class="btn">
                    运行另一个测试
                </button>
            </div>
        </section>

        <!-- 测试结果对比表 -->
        <section class="results-panel">
            <h2>测试结果对比</h2>

            <div class="tabs">
                <button class="tab-btn active" data-tab="dataSize">数据量对比</button>
                <button class="tab-btn" data-tab="virtualizer">虚拟化对比</button>
            </div>

            <div class="tab-content active" id="dataSizeTab">
                <table class="results-table">
                    <thead>
                        <tr>
                            <th>数据量</th>
                            <th>填充时间</th>
                            <th>首页渲染</th>
                            <th>完全渲染</th>
                            <th>总页数</th>
                            <th>峰值内存</th>
                            <th>处理速度</th>
                            <th>操作</th>
                        </tr>
                    </thead>
                    <tbody id="dataSizeResults">
                        <!-- 动态填充 -->
                    </tbody>
                </table>
            </div>

            <div class="tab-content" id="virtualizerTab">
                <p class="info-text">50万数据量下的虚拟化方案对比</p>
                <table class="results-table">
                    <thead>
                        <tr>
                            <th>虚拟化方案</th>
                            <th>填充时间</th>
                            <th>首页渲染</th>
                            <th>完全渲染</th>
                            <th>峰值内存</th>
                            <th>内存节省</th>
                            <th>推荐度</th>
                        </tr>
                    </thead>
                    <tbody id="virtualizerResults">
                        <!-- 动态填充 -->
                    </tbody>
                </table>
            </div>
        </section>
    </div>

    <script src="js/dashboard.js"></script>
</body>
</html>
```

**JavaScript (dashboard.js)**:

```javascript
class PerformanceTestController {
    constructor() {
        this.currentTestId = null;
        this.selectedRecordCount = 10000;
        this.selectedVirtualizer = 'none';
        this.pollInterval = null;
        this.testResults = [];

        this.init();
    }

    init() {
        // 绑定事件
        this.bindEvents();

        // 加载历史测试结果
        this.loadHistoricalResults();
    }

    bindEvents() {
        // 数据量选择
        document.querySelectorAll('#recordCountGroup .btn').forEach(btn => {
            btn.addEventListener('click', (e) => {
                this.selectButton('#recordCountGroup', e.target);
                this.selectedRecordCount = parseInt(e.target.dataset.value);
            });
        });

        // 虚拟化选择
        document.querySelectorAll('#virtualizerGroup .btn').forEach(btn => {
            btn.addEventListener('click', (e) => {
                this.selectButton('#virtualizerGroup', e.target);
                this.selectedVirtualizer = e.target.dataset.value;
            });
        });

        // 启动测试
        document.getElementById('startTestBtn').addEventListener('click', () => {
            this.startTest();
        });

        // 查看报表
        document.getElementById('viewReportBtn').addEventListener('click', () => {
            this.viewReport();
        });

        // 运行另一个测试
        document.getElementById('runAnotherTestBtn').addEventListener('click', () => {
            this.resetUI();
        });

        // 标签页切换
        document.querySelectorAll('.tab-btn').forEach(btn => {
            btn.addEventListener('click', (e) => {
                this.switchTab(e.target.dataset.tab);
            });
        });
    }

    selectButton(groupSelector, button) {
        document.querySelectorAll(`${groupSelector} .btn`).forEach(btn => {
            btn.classList.remove('active');
        });
        button.classList.add('active');
    }

    async startTest() {
        try {
            // 显示进度面板
            document.getElementById('progressPanel').style.display = 'block';
            document.getElementById('metricsPanel').style.display = 'none';

            // 禁用启动按钮
            const startBtn = document.getElementById('startTestBtn');
            startBtn.disabled = true;
            startBtn.textContent = '测试进行中...';

            // 调用API启动测试
            const response = await fetch('/api/test/start', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify({
                    recordCount: this.selectedRecordCount,
                    virtualizer: this.selectedVirtualizer
                })
            });

            const data = await response.json();
            this.currentTestId = data.testId;

            // 显示测试ID
            document.getElementById('currentTestId').textContent = this.currentTestId;

            // 开始轮询进度
            this.startProgressPolling();

        } catch (error) {
            alert('启动测试失败: ' + error.message);
            this.resetUI();
        }
    }

    startProgressPolling() {
        this.pollInterval = setInterval(async () => {
            try {
                const response = await fetch(`/api/test/progress/${this.currentTestId}`);
                const progress = await response.json();

                this.updateProgress(progress);

                // 检查是否完成
                if (progress.status === 'COMPLETED') {
                    this.stopProgressPolling();
                    this.loadResults();
                } else if (progress.status === 'FAILED') {
                    this.stopProgressPolling();
                    alert('测试失败');
                    this.resetUI();
                }

            } catch (error) {
                console.error('Failed to fetch progress:', error);
            }
        }, 500);  // 每500ms轮询一次
    }

    stopProgressPolling() {
        if (this.pollInterval) {
            clearInterval(this.pollInterval);
            this.pollInterval = null;
        }
    }

    updateProgress(progress) {
        // 更新状态徽章
        document.getElementById('statusBadge').textContent =
            this.getStatusText(progress.status);

        // 更新进度条
        const percentage = progress.percentage || 0;
        document.getElementById('progressFill').style.width = `${percentage}%`;
        document.getElementById('progressText').textContent =
            `${percentage.toFixed(1)}%`;

        // 更新统计信息
        document.getElementById('currentRecords').textContent =
            this.formatNumber(progress.currentRecords || 0);
        document.getElementById('totalRecords').textContent =
            this.formatNumber(progress.totalRecords || 0);
        document.getElementById('recordsPerSecond').textContent =
            this.formatNumber(Math.round(progress.recordsPerSecond || 0));
        document.getElementById('elapsedTime').textContent =
            ((progress.elapsedTime || 0) / 1000).toFixed(1);
    }

    getStatusText(status) {
        const statusMap = {
            'PREPARING': '准备中',
            'CREATING_DATASOURCE': '创建数据源',
            'LOADING_TEMPLATE': '加载模板',
            'FILLING': '填充报表',
            'EXPORTING_FIRST_PAGE': '导出首页',
            'EXPORTING_FULL': '导出完整报表',
            'COMPLETED': '完成',
            'FAILED': '失败'
        };
        return statusMap[status] || status;
    }

    async loadResults() {
        try {
            const response = await fetch(`/api/test/results/${this.currentTestId}`);
            const metrics = await response.json();

            this.displayMetrics(metrics);
            this.saveTestResult(metrics);
            this.updateComparisonTables();

            // 显示指标面板
            document.getElementById('progressPanel').style.display = 'none';
            document.getElementById('metricsPanel').style.display = 'block';

        } catch (error) {
            alert('加载结果失败: ' + error.message);
        }
    }

    displayMetrics(metrics) {
        document.getElementById('fillTime').textContent =
            (metrics.fillTime / 1000).toFixed(2);
        document.getElementById('firstPageTime').textContent =
            (metrics.firstPageRenderTime / 1000).toFixed(3);
        document.getElementById('fullRenderTime').textContent =
            (metrics.fullRenderTime / 1000).toFixed(2);
        document.getElementById('totalPages').textContent =
            this.formatNumber(metrics.totalPages);
        document.getElementById('peakMemory').textContent =
            (metrics.peakMemory / 1024 / 1024).toFixed(1);
        document.getElementById('throughput').textContent =
            this.formatNumber(Math.round(metrics.recordsPerSecond));
    }

    saveTestResult(metrics) {
        this.testResults.push(metrics);
        localStorage.setItem('testResults', JSON.stringify(this.testResults));
    }

    loadHistoricalResults() {
        const stored = localStorage.getItem('testResults');
        if (stored) {
            this.testResults = JSON.parse(stored);
            this.updateComparisonTables();
        }
    }

    updateComparisonTables() {
        this.updateDataSizeTable();
        this.updateVirtualizerTable();
    }

    updateDataSizeTable() {
        const tbody = document.getElementById('dataSizeResults');
        tbody.innerHTML = '';

        // 按数据量分组
        const byRecordCount = {};
        this.testResults.forEach(result => {
            if (result.virtualizerType === 'NONE') {
                byRecordCount[result.recordCount] = result;
            }
        });

        // 排序并显示
        Object.keys(byRecordCount)
            .sort((a, b) => a - b)
            .forEach(recordCount => {
                const result = byRecordCount[recordCount];
                const row = this.createDataSizeRow(result);
                tbody.appendChild(row);
            });
    }

    createDataSizeRow(result) {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td>${this.formatNumber(result.recordCount)}</td>
            <td>${(result.fillTime / 1000).toFixed(2)}s</td>
            <td class="highlight">${(result.firstPageRenderTime / 1000).toFixed(3)}s</td>
            <td>${(result.fullRenderTime / 1000).toFixed(2)}s</td>
            <td>${this.formatNumber(result.totalPages)}</td>
            <td>${(result.peakMemory / 1024 / 1024).toFixed(1)} MB</td>
            <td>${this.formatNumber(Math.round(result.recordsPerSecond))}</td>
            <td>
                <button class="btn btn-small" onclick="controller.viewReportById('${result.testId}')">
                    查看
                </button>
            </td>
        `;
        return tr;
    }

    updateVirtualizerTable() {
        const tbody = document.getElementById('virtualizerResults');
        tbody.innerHTML = '';

        // 筛选50万数据的测试
        const results500k = this.testResults.filter(r => r.recordCount === 500000);

        if (results500k.length === 0) return;

        // 找到无虚拟化的基准
        const baseline = results500k.find(r => r.virtualizerType === 'NONE');

        results500k.forEach(result => {
            const row = this.createVirtualizerRow(result, baseline);
            tbody.appendChild(row);
        });
    }

    createVirtualizerRow(result, baseline) {
        const tr = document.createElement('tr');

        let memorySavings = '-';
        if (baseline && result.virtualizerType !== 'NONE') {
            const savings = (1 - result.peakMemory / baseline.peakMemory) * 100;
            memorySavings = `${savings.toFixed(1)}%`;
        }

        const recommendation = this.getRecommendation(result.virtualizerType);

        tr.innerHTML = `
            <td><strong>${result.virtualizerType}</strong></td>
            <td>${(result.fillTime / 1000).toFixed(2)}s</td>
            <td>${(result.firstPageRenderTime / 1000).toFixed(3)}s</td>
            <td>${(result.fullRenderTime / 1000).toFixed(2)}s</td>
            <td>${(result.peakMemory / 1024 / 1024).toFixed(1)} MB</td>
            <td class="highlight">${memorySavings}</td>
            <td>${recommendation}</td>
        `;
        return tr;
    }

    getRecommendation(virtualizerType) {
        const recommendations = {
            'NONE': '⭐ (仅适用于小数据)',
            'FILE': '⭐⭐⭐',
            'SWAP': '⭐⭐⭐⭐',
            'GZIP': '⭐⭐⭐⭐⭐'
        };
        return recommendations[virtualizerType] || '-';
    }

    viewReport() {
        if (this.currentTestId) {
            window.open(`report-viewer.html?testId=${this.currentTestId}`, '_blank');
        }
    }

    viewReportById(testId) {
        window.open(`report-viewer.html?testId=${testId}`, '_blank');
    }

    resetUI() {
        document.getElementById('progressPanel').style.display = 'none';
        document.getElementById('metricsPanel').style.display = 'none';

        const startBtn = document.getElementById('startTestBtn');
        startBtn.disabled = false;
        startBtn.textContent = '启动测试';

        this.currentTestId = null;
    }

    switchTab(tabName) {
        // 更新标签按钮状态
        document.querySelectorAll('.tab-btn').forEach(btn => {
            btn.classList.remove('active');
        });
        document.querySelector(`[data-tab="${tabName}"]`).classList.add('active');

        // 切换内容
        document.querySelectorAll('.tab-content').forEach(content => {
            content.classList.remove('active');
        });
        document.getElementById(`${tabName}Tab`).classList.add('active');
    }

    formatNumber(num) {
        return num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, ',');
    }
}

// 初始化控制器
const controller = new PerformanceTestController();
```

### 6.2 报表查看器 (report-viewer.html)

**位置**: `web/report-viewer.html`

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>报表查看器</title>
    <link rel="stylesheet" href="css/viewer.css">
</head>
<body>
    <div class="viewer-container">
        <header class="viewer-header">
            <h1>订单明细报表</h1>
            <div class="header-info">
                <span id="testIdDisplay"></span>
            </div>
        </header>

        <!-- 性能指标栏 -->
        <div class="metrics-bar">
            <div class="metric-item">
                <span class="metric-label">首页渲染:</span>
                <span class="metric-value" id="firstPageRenderTime">-</span>
            </div>
            <div class="metric-item">
                <span class="metric-label">当前页渲染:</span>
                <span class="metric-value" id="currentPageRenderTime">-</span>
            </div>
            <div class="metric-item">
                <span class="metric-label">总页数:</span>
                <span class="metric-value" id="totalPagesDisplay">-</span>
            </div>
            <div class="metric-item">
                <span class="metric-label">总记录数:</span>
                <span class="metric-value" id="totalRecordsDisplay">-</span>
            </div>
        </div>

        <!-- 分页导航栏（顶部） -->
        <nav class="pagination-nav">
            <button id="firstPageBtn" class="nav-btn">首页</button>
            <button id="prevPageBtn" class="nav-btn">上一页</button>

            <div class="page-info">
                第 <span id="currentPageTop">1</span> / <span id="totalPagesTop">1</span> 页
            </div>

            <button id="nextPageBtn" class="nav-btn">下一页</button>
            <button id="lastPageBtn" class="nav-btn">尾页</button>

            <div class="page-jump">
                跳转到: <input type="number" id="pageJumpInput" min="1" value="1">
                <button id="pageJumpBtn" class="nav-btn">GO</button>
            </div>
        </nav>

        <!-- 报表内容区域 -->
        <div class="report-content-wrapper">
            <div id="loadingOverlay" class="loading-overlay" style="display:none;">
                <div class="spinner"></div>
                <div>加载中...</div>
            </div>

            <div id="reportContent" class="report-content">
                <!-- 动态加载的HTML内容 -->
            </div>
        </div>

        <!-- 分页导航栏（底部） -->
        <nav class="pagination-nav pagination-nav-bottom">
            <button id="firstPageBtnBottom" class="nav-btn">首页</button>
            <button id="prevPageBtnBottom" class="nav-btn">上一页</button>

            <div class="page-info">
                第 <span id="currentPageBottom">1</span> / <span id="totalPagesBottom">1</span> 页
            </div>

            <button id="nextPageBtnBottom" class="nav-btn">下一页</button>
            <button id="lastPageBtnBottom" class="nav-btn">尾页</button>
        </nav>
    </div>

    <script src="js/report-viewer.js"></script>
</body>
</html>
```

**JavaScript (report-viewer.js)**:

```javascript
class ReportViewer {
    constructor() {
        this.testId = null;
        this.currentPage = 1;
        this.totalPages = 1;
        this.firstPageRenderTime = null;

        this.init();
    }

    init() {
        // 从URL获取testId
        const params = new URLSearchParams(window.location.search);
        this.testId = params.get('testId');

        if (!this.testId) {
            alert('缺少测试ID参数');
            return;
        }

        // 显示测试ID
        document.getElementById('testIdDisplay').textContent = `测试ID: ${this.testId}`;

        // 绑定事件
        this.bindEvents();

        // 加载报表元数据
        this.loadMetadata();

        // 加载首页
        this.loadPage(1);
    }

    bindEvents() {
        // 首页按钮
        document.getElementById('firstPageBtn').addEventListener('click', () => {
            this.navigateToPage(1);
        });
        document.getElementById('firstPageBtnBottom').addEventListener('click', () => {
            this.navigateToPage(1);
        });

        // 上一页按钮
        document.getElementById('prevPageBtn').addEventListener('click', () => {
            this.navigateToPage(this.currentPage - 1);
        });
        document.getElementById('prevPageBtnBottom').addEventListener('click', () => {
            this.navigateToPage(this.currentPage - 1);
        });

        // 下一页按钮
        document.getElementById('nextPageBtn').addEventListener('click', () => {
            this.navigateToPage(this.currentPage + 1);
        });
        document.getElementById('nextPageBtnBottom').addEventListener('click', () => {
            this.navigateToPage(this.currentPage + 1);
        });

        // 尾页按钮
        document.getElementById('lastPageBtn').addEventListener('click', () => {
            this.navigateToPage(this.totalPages);
        });
        document.getElementById('lastPageBtnBottom').addEventListener('click', () => {
            this.navigateToPage(this.totalPages);
        });

        // 跳转按钮
        document.getElementById('pageJumpBtn').addEventListener('click', () => {
            const pageNum = parseInt(document.getElementById('pageJumpInput').value);
            this.navigateToPage(pageNum);
        });

        // 回车键跳转
        document.getElementById('pageJumpInput').addEventListener('keypress', (e) => {
            if (e.key === 'Enter') {
                const pageNum = parseInt(e.target.value);
                this.navigateToPage(pageNum);
            }
        });
    }

    async loadMetadata() {
        try {
            const response = await fetch(`/api/report/metrics/${this.testId}`);
            const metadata = await response.json();

            this.totalPages = metadata.totalPages;

            // 更新显示
            document.getElementById('totalPagesTop').textContent = this.totalPages;
            document.getElementById('totalPagesBottom').textContent = this.totalPages;
            document.getElementById('totalPagesDisplay').textContent =
                this.formatNumber(this.totalPages);
            document.getElementById('totalRecordsDisplay').textContent =
                this.formatNumber(metadata.totalRecords);

            // 更新跳转输入框的最大值
            document.getElementById('pageJumpInput').max = this.totalPages;

        } catch (error) {
            console.error('Failed to load metadata:', error);
        }
    }

    async loadPage(pageNumber) {
        // 验证页码
        if (pageNumber < 1 || pageNumber > this.totalPages) {
            return;
        }

        try {
            // 显示加载中
            this.showLoading();

            // 记录开始时间（前端渲染时间）
            const frontendStartTime = performance.now();

            // 请求页面数据
            const response = await fetch(`/api/report/page/${this.testId}/${pageNumber}`);
            const data = await response.json();

            // 渲染HTML到DOM
            document.getElementById('reportContent').innerHTML = data.htmlContent;

            // 计算前端渲染时间
            const frontendRenderTime = performance.now() - frontendStartTime;

            // 隐藏加载中
            this.hideLoading();

            // 更新当前页码
            this.currentPage = pageNumber;
            this.updatePageInfo();

            // 显示渲染时间
            const totalRenderTime = frontendRenderTime;
            document.getElementById('currentPageRenderTime').textContent =
                `${totalRenderTime.toFixed(0)}ms`;

            // 如果是首页，记录首页渲染时间
            if (pageNumber === 1 && this.firstPageRenderTime === null) {
                this.firstPageRenderTime = totalRenderTime;
                document.getElementById('firstPageRenderTime').textContent =
                    `${this.firstPageRenderTime.toFixed(0)}ms`;
            }

            // 滚动到顶部
            window.scrollTo({ top: 0, behavior: 'smooth' });

        } catch (error) {
            this.hideLoading();
            alert('加载页面失败: ' + error.message);
        }
    }

    navigateToPage(pageNumber) {
        if (pageNumber >= 1 && pageNumber <= this.totalPages) {
            this.loadPage(pageNumber);
        }
    }

    updatePageInfo() {
        // 更新页码显示
        document.getElementById('currentPageTop').textContent = this.currentPage;
        document.getElementById('currentPageBottom').textContent = this.currentPage;
        document.getElementById('pageJumpInput').value = this.currentPage;

        // 更新按钮状态
        const isFirstPage = this.currentPage === 1;
        const isLastPage = this.currentPage === this.totalPages;

        document.getElementById('firstPageBtn').disabled = isFirstPage;
        document.getElementById('firstPageBtnBottom').disabled = isFirstPage;
        document.getElementById('prevPageBtn').disabled = isFirstPage;
        document.getElementById('prevPageBtnBottom').disabled = isFirstPage;

        document.getElementById('lastPageBtn').disabled = isLastPage;
        document.getElementById('lastPageBtnBottom').disabled = isLastPage;
        document.getElementById('nextPageBtn').disabled = isLastPage;
        document.getElementById('nextPageBtnBottom').disabled = isLastPage;
    }

    showLoading() {
        document.getElementById('loadingOverlay').style.display = 'flex';
    }

    hideLoading() {
        document.getElementById('loadingOverlay').style.display = 'none';
    }

    formatNumber(num) {
        return num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, ',');
    }
}

// 初始化查看器
const viewer = new ReportViewer();
```

---

## 7. 报表模板设计

### 7.1 OrderDetailReport.jrxml

**位置**: `reports/OrderDetailReport.jrxml`

**设计要点**:
- 横向A4布局（Landscape, 297x210mm）
- 20列明细数据
- 条件样式（状态颜色、优先级高亮）
- 汇总字段（页面小计、总计）
- HTML导出优化属性

**JRXML结构** (简化版):

```xml
<?xml version="1.0" encoding="UTF-8"?>
<jasperReport xmlns="http://jasperreports.sourceforge.net/jasperreports"
              name="OrderDetailReport"
              pageWidth="842" pageHeight="595"
              orientation="Landscape"
              columnWidth="802" leftMargin="20" rightMargin="20"
              topMargin="20" bottomMargin="20">

    <!-- HTML导出优化属性 -->
    <property name="net.sf.jasperreports.export.html.embed.image" value="true"/>
    <property name="net.sf.jasperreports.export.html.responsive" value="true"/>
    <property name="net.sf.jasperreports.export.html.size.unit" value="px"/>
    <property name="net.sf.jasperreports.print.keep.full.text" value="true"/>

    <!-- 字段定义（20个） -->
    <field name="Id" class="java.lang.Integer"/>
    <field name="OrderId" class="java.lang.String"/>
    <field name="OrderDate" class="java.util.Date"/>
    <field name="CustomerName" class="java.lang.String"/>
    <field name="CustomerCode" class="java.lang.String"/>
    <field name="ProductName" class="java.lang.String"/>
    <field name="ProductCode" class="java.lang.String"/>
    <field name="Category" class="java.lang.String"/>
    <field name="Quantity" class="java.lang.Integer"/>
    <field name="UnitPrice" class="java.math.BigDecimal"/>
    <field name="TotalAmount" class="java.math.BigDecimal"/>
    <field name="Discount" class="java.math.BigDecimal"/>
    <field name="NetAmount" class="java.math.BigDecimal"/>
    <field name="SalesRep" class="java.lang.String"/>
    <field name="Region" class="java.lang.String"/>
    <field name="Status" class="java.lang.String"/>
    <field name="Priority" class="java.lang.String"/>
    <field name="ShippingMethod" class="java.lang.String"/>
    <field name="DeliveryDate" class="java.util.Date"/>
    <field name="Warehouse" class="java.lang.String"/>

    <!-- 变量定义（总计） -->
    <variable name="TotalRecords" class="java.lang.Integer" calculation="Count">
        <variableExpression><![CDATA[$F{Id}]]></variableExpression>
    </variable>
    <variable name="TotalQuantity" class="java.lang.Long" calculation="Sum">
        <variableExpression><![CDATA[$F{Quantity}]]></variableExpression>
    </variable>
    <variable name="TotalAmount" class="java.math.BigDecimal" calculation="Sum">
        <variableExpression><![CDATA[$F{TotalAmount}]]></variableExpression>
    </variable>
    <variable name="TotalNetAmount" class="java.math.BigDecimal" calculation="Sum">
        <variableExpression><![CDATA[$F{NetAmount}]]></variableExpression>
    </variable>
    <variable name="AverageOrderValue" class="java.math.BigDecimal" calculation="Average">
        <variableExpression><![CDATA[$F{NetAmount}]]></variableExpression>
    </variable>

    <!-- 页面小计变量 -->
    <variable name="PageQuantity" class="java.lang.Long" resetType="Page" calculation="Sum">
        <variableExpression><![CDATA[$F{Quantity}]]></variableExpression>
    </variable>
    <variable name="PageNetAmount" class="java.math.BigDecimal" resetType="Page" calculation="Sum">
        <variableExpression><![CDATA[$F{NetAmount}]]></variableExpression>
    </variable>

    <!-- 标题区域 -->
    <title>
        <band height="50">
            <staticText>
                <reportElement x="0" y="10" width="802" height="30"/>
                <textElement textAlignment="Center">
                    <font size="20" isBold="true"/>
                </textElement>
                <text><![CDATA[订单明细报表]]></text>
            </staticText>
        </band>
    </title>

    <!-- 页眉区域 -->
    <pageHeader>
        <band height="30">
            <textField>
                <reportElement x="0" y="0" width="400" height="20"/>
                <textFieldExpression>
                    <![CDATA["生成时间: " + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date())]]>
                </textFieldExpression>
            </textField>
            <textField>
                <reportElement x="650" y="0" width="152" height="20"/>
                <textElement textAlignment="Right"/>
                <textFieldExpression>
                    <![CDATA["第 " + $V{PAGE_NUMBER} + " 页"]]>
                </textFieldExpression>
            </textField>
        </band>
    </pageHeader>

    <!-- 列标题 -->
    <columnHeader>
        <band height="30">
            <staticText><reportElement x="0" y="0" width="30" height="30"/><text>序号</text></staticText>
            <staticText><reportElement x="30" y="0" width="70" height="30"/><text>订单号</text></staticText>
            <staticText><reportElement x="100" y="0" width="60" height="30"/><text>日期</text></staticText>
            <staticText><reportElement x="160" y="0" width="80" height="30"/><text>客户</text></staticText>
            <staticText><reportElement x="240" y="0" width="100" height="30"/><text>产品</text></staticText>
            <staticText><reportElement x="340" y="0" width="50" height="30"/><text>类别</text></staticText>
            <staticText><reportElement x="390" y="0" width="40" height="30"/><text>数量</text></staticText>
            <staticText><reportElement x="430" y="0" width="60" height="30"/><text>单价</text></staticText>
            <staticText><reportElement x="490" y="0" width="70" height="30"/><text>总金额</text></staticText>
            <staticText><reportElement x="560" y="0" width="60" height="30"/><text>净额</text></staticText>
            <staticText><reportElement x="620" y="0" width="60" height="30"/><text>销售</text></staticText>
            <staticText><reportElement x="680" y="0" width="50" height="30"/><text>地区</text></staticText>
            <staticText><reportElement x="730" y="0" width="40" height="30"/><text>状态</text></staticText>
            <!-- 其他列... -->
        </band>
    </columnHeader>

    <!-- 明细区域 -->
    <detail>
        <band height="20">
            <textField><reportElement x="0" y="0" width="30" height="20"/><textFieldExpression>$F{Id}</textFieldExpression></textField>
            <textField><reportElement x="30" y="0" width="70" height="20"/><textFieldExpression>$F{OrderId}</textFieldExpression></textField>
            <textField pattern="yyyy-MM-dd"><reportElement x="100" y="0" width="60" height="20"/><textFieldExpression>$F{OrderDate}</textFieldExpression></textField>
            <textField><reportElement x="160" y="0" width="80" height="20"/><textFieldExpression>$F{CustomerName}</textFieldExpression></textField>
            <textField><reportElement x="240" y="0" width="100" height="20"/><textFieldExpression>$F{ProductName}</textFieldExpression></textField>
            <textField><reportElement x="340" y="0" width="50" height="20"/><textFieldExpression>$F{Category}</textFieldExpression></textField>
            <textField><reportElement x="390" y="0" width="40" height="20"/><textFieldExpression>$F{Quantity}</textFieldExpression></textField>
            <textField pattern="#,##0.00"><reportElement x="430" y="0" width="60" height="20"/><textFieldExpression>$F{UnitPrice}</textFieldExpression></textField>
            <textField pattern="#,##0.00"><reportElement x="490" y="0" width="70" height="20"/><textFieldExpression>$F{TotalAmount}</textFieldExpression></textField>
            <textField pattern="#,##0.00"><reportElement x="560" y="0" width="60" height="20"/><textFieldExpression>$F{NetAmount}</textFieldExpression></textField>
            <textField><reportElement x="620" y="0" width="60" height="20"/><textFieldExpression>$F{SalesRep}</textFieldExpression></textField>
            <textField><reportElement x="680" y="0" width="50" height="20"/><textFieldExpression>$F{Region}</textFieldExpression></textField>

            <!-- 状态字段（条件样式） -->
            <textField>
                <reportElement x="730" y="0" width="40" height="20">
                    <printWhenExpression>$F{Status}.equals("Shipped")</printWhenExpression>
                </reportElement>
                <textElement><font color="#00AA00"/></textElement>
                <textFieldExpression>$F{Status}</textFieldExpression>
            </textField>
            <!-- 其他列... -->
        </band>
    </detail>

    <!-- 页面小计 -->
    <pageFooter>
        <band height="30">
            <staticText><reportElement x="340" y="5" width="50" height="20"/><text>页小计:</text></staticText>
            <textField><reportElement x="390" y="5" width="40" height="20"/><textFieldExpression>$V{PageQuantity}</textFieldExpression></textField>
            <textField pattern="#,##0.00"><reportElement x="560" y="5" width="60" height="20"/><textFieldExpression>$V{PageNetAmount}</textFieldExpression></textField>
        </band>
    </pageFooter>

    <!-- 总计区域 -->
    <summary>
        <band height="80">
            <staticText><reportElement x="0" y="10" width="100" height="25"/><text><![CDATA[总计]]></text></staticText>

            <staticText><reportElement x="0" y="40" width="100" height="20"/><text>总记录数:</text></staticText>
            <textField><reportElement x="100" y="40" width="100" height="20"/><textFieldExpression>$V{TotalRecords}</textFieldExpression></textField>

            <staticText><reportElement x="200" y="40" width="100" height="20"/><text>总数量:</text></staticText>
            <textField><reportElement x="300" y="40" width="100" height="20"/><textFieldExpression>$V{TotalQuantity}</textFieldExpression></textField>

            <staticText><reportElement x="400" y="40" width="100" height="20"/><text>总金额:</text></staticText>
            <textField pattern="¥#,##0.00"><reportElement x="500" y="40" width="100" height="20"/><textFieldExpression>$V{TotalNetAmount}</textFieldExpression></textField>

            <staticText><reportElement x="600" y="40" width="100" height="20"/><text>平均订单金额:</text></staticText>
            <textField pattern="¥#,##0.00"><reportElement x="700" y="40" width="100" height="20"/><textFieldExpression>$V{AverageOrderValue}</textFieldExpression></textField>
        </band>
    </summary>

</jasperReport>
```

---

## 8. 性能指标体系

### 8.1 时间指标

| 指标 | 英文名称 | 测量点 | 单位 | 目标值 |
|------|---------|--------|------|-------|
| 报表填充时间 | Fill Time | JasperFillManager.fillReport() | ms | <50ms/千条 |
| 首页渲染时间 | First Page Render Time | 第1页HTML生成 + 浏览器渲染 | ms | <500ms |
| 完全渲染时间 | Full Render Time | 所有页面HTML生成 | ms | <100ms/千条 |
| 分页加载时间 | Page Load Time | 异步请求 + DOM渲染 | ms | <200ms |

### 8.2 内存指标

| 指标 | 计算方式 | 单位 | 意义 |
|------|---------|------|------|
| 初始内存 | Runtime.totalMemory() - freeMemory() | MB | 测试开始时的基线 |
| 峰值内存 | 测试过程中的最大内存 | MB | 内存占用上限 |
| 最终内存 | 测试结束时的内存 | MB | 清理后的内存 |
| 内存节省率 | (无虚拟化峰值 - 虚拟化峰值) / 无虚拟化峰值 | % | 虚拟化效果 |

### 8.3 吞吐量指标

| 指标 | 计算方式 | 单位 | 意义 |
|------|---------|------|------|
| 记录处理速度 | 总记录数 / 填充时间(秒) | 条/秒 | 数据处理能力 |
| 页面生成速度 | 总页数 / 导出时间(秒) | 页/秒 | 渲染能力 |

### 8.4 输出指标

| 指标 | 说明 | 单位 | 用途 |
|------|-----|------|------|
| 总页数 | jasperPrint.getPages().size() | 页 | 分页规划 |
| 输出文件大小 | HTML文件字节数 | MB | 网络传输评估 |
| 平均每页记录数 | 总记录数 / 总页数 | 条/页 | 页面密度 |

---

## 9. 测试矩阵

### 9.1 完整测试矩阵

| 测试ID | 数据量 | 虚拟化 | 预期页数 | 预期峰值内存 | 测试重点 |
|--------|--------|--------|---------|------------|---------|
| T1 | 5,000 | None | ~17页 | ~50MB | 基准性能、功能验证 |
| T2 | 10,000 | None | ~34页 | ~80MB | 常规业务场景 |
| T3 | 100,000 | None | ~334页 | ~500MB | 高负载性能 |
| T4 | 500,000 | None | ~1,670页 | ~2.5GB | 无虚拟化极限（可能OOM） |
| T5 | 500,000 | File | ~1,670页 | ~150MB | 文件虚拟化效果 |
| T6 | 500,000 | Swap | ~1,670页 | ~120MB | 交换文件虚拟化效果 |
| T7 | 500,000 | Gzip | ~1,670页 | ~200MB | 压缩虚拟化效果 |

**备注**:
- 页数按照每页约300条记录估算
- 内存占用为经验值，实际可能有差异

### 9.2 执行顺序

**阶段1**: 基准测试
- T1 (5K) → T2 (10K) → T3 (100K)
- 目的：建立性能基线，验证功能正确性

**阶段2**: 极限测试
- T4 (500K, None)
- 目的：测试无虚拟化的极限，可能触发OOM

**阶段3**: 虚拟化对比
- T5 (500K, File) → T6 (500K, Swap) → T7 (500K, Gzip)
- 目的：对比不同虚拟化方案的效果

### 9.3 成功标准

| 测试ID | 填充时间 | 首页渲染 | 峰值内存 | 状态 |
|--------|---------|---------|---------|------|
| T1 | <1s | <300ms | <100MB | ✅ 通过 |
| T2 | <2s | <400ms | <150MB | ✅ 通过 |
| T3 | <20s | <500ms | <800MB | ✅ 通过 |
| T4 | <200s | <800ms | <3GB | ⚠️ 可能失败 |
| T5 | <250s | <800ms | <300MB | ✅ 通过 |
| T6 | <250s | <800ms | <250MB | ✅ 通过 |
| T7 | <250s | <800ms | <350MB | ✅ 通过 |

---

## 10. API接口定义

### 10.1 测试控制接口

#### POST /api/test/start

**描述**: 启动性能测试

**请求**:
```json
{
    "recordCount": 100000,
    "virtualizer": "file"
}
```

**响应**:
```json
{
    "testId": "test-20250108-143025-abc123",
    "status": "STARTED"
}
```

#### GET /api/test/progress/{testId}

**描述**: 查询测试进度

**响应**:
```json
{
    "testId": "test-20250108-143025-abc123",
    "status": "FILLING",
    "currentRecords": 45200,
    "totalRecords": 100000,
    "percentage": 45.2,
    "recordsPerSecond": 6485,
    "elapsedTime": 6970
}
```

#### GET /api/test/results/{testId}

**描述**: 获取测试结果

**响应**:
```json
{
    "testId": "test-20250108-143025-abc123",
    "recordCount": 100000,
    "virtualizerType": "FILE",
    "fillTime": 15420,
    "firstPageRenderTime": 234,
    "fullRenderTime": 18650,
    "totalTime": 34070,
    "initialMemory": 52428800,
    "peakMemory": 1258291200,
    "finalMemory": 104857600,
    "recordsPerSecond": 6485.3,
    "pagesPerSecond": 17.9,
    "totalPages": 334,
    "outputFileSize": 25690112,
    "timestamp": 1704705025000
}
```

### 10.2 报表查看接口

#### GET /api/report/page/{testId}/{pageNumber}

**描述**: 获取指定页面的HTML内容

**示例**: `/api/report/page/test-20250108-143025-abc123/1`

**响应**:
```json
{
    "pageNumber": 1,
    "htmlContent": "<div class='report-page'>...</div>",
    "renderTime": 156
}
```

#### GET /api/report/metrics/{testId}

**描述**: 获取报表元数据

**响应**:
```json
{
    "totalPages": 334,
    "totalRecords": 100000,
    "recordsPerPage": 299,
    "fileSize": 25690112,
    "generatedAt": 1704705025000
}
```

---

## 11. 部署与运行

### 11.1 环境要求

**软件要求**:
- JDK 8+
- Maven 3.6+
- Tomcat 7/8 或其他Servlet容器

**硬件推荐**:
- CPU: 4核以上
- 内存: 8GB以上（建议16GB）
- 硬盘: 至少5GB可用空间

### 11.2 构建步骤

```bash
# 1. 进入项目目录
cd demo/samples/performance-html

# 2. 编译报表模板
# (如果使用Maven插件自动编译可跳过)

# 3. 打包项目
mvn clean package

# 4. 启动Tomcat
mvn tomcat7:run

# 或者部署到外部Tomcat
# cp target/performance-html.war $TOMCAT_HOME/webapps/
```

### 11.3 访问地址

**测试控制台**:
```
http://localhost:8080/performance-html/performance-dashboard.html
```

**API基础路径**:
```
http://localhost:8080/performance-html/api/
```

### 11.4 JVM参数配置

**开发/测试环境**:
```bash
export MAVEN_OPTS="-Xmx4g -Xms1g -XX:+UseG1GC -XX:MaxGCPauseMillis=200"
mvn tomcat7:run
```

**生产环境（Tomcat）**:
```bash
# catalina.sh 或 setenv.sh
JAVA_OPTS="$JAVA_OPTS -Xmx8g -Xms2g"
JAVA_OPTS="$JAVA_OPTS -XX:+UseG1GC"
JAVA_OPTS="$JAVA_OPTS -XX:MaxGCPauseMillis=200"
JAVA_OPTS="$JAVA_OPTS -XX:+UseStringDeduplication"
```

### 11.5 测试执行流程

1. **打开测试控制台**: 访问 `performance-dashboard.html`

2. **选择测试配置**:
   - 数据量: 点击按钮选择（5K/10K/100K/500K）
   - 虚拟化: 选择方案（无/File/Swap/Gzip）

3. **启动测试**: 点击"启动测试"按钮

4. **监控进度**: 观察进度条和实时统计

5. **查看结果**: 测试完成后查看性能指标

6. **查看报表**: 点击"查看生成的报表"，在新窗口打开分页查看器

7. **分页浏览**: 使用导航按钮或跳转功能浏览报表

8. **对比测试**: 运行多个测试，在对比表中查看结果

---

## 12. 预期成果

### 12.1 交付清单

1. **源代码**:
   - 完整的Java后端代码
   - 前端HTML/CSS/JavaScript
   - JRXML报表模板
   - Maven构建配置

2. **测试结果**:
   - 7组测试的详细性能数据（JSON格式）
   - 性能对比表（Excel/CSV）
   - 测试日志文件

3. **生成的报表**:
   - 每个测试生成的HTML报表示例
   - 首页截图
   - 分页导航演示

4. **文档**:
   - PERFORMANCE_EVALUATION_PLAN.md（本文档）
   - README.md（项目介绍）
   - QUICKSTART.md（快速开始指南）
   - API.md（接口文档）

### 12.2 性能基线（预期值）

| 数据量 | 填充时间 | 首页渲染 | 完全渲染 | 峰值内存 | 处理速度 |
|--------|---------|---------|---------|---------|---------|
| 5K | ~0.8s | ~0.25s | ~1.2s | ~50MB | ~6,000/s |
| 10K | ~1.5s | ~0.30s | ~2.5s | ~80MB | ~6,500/s |
| 100K | ~18s | ~0.45s | ~35s | ~500MB | ~5,500/s |
| 500K (None) | ~180s | ~0.80s | ~350s | ~2.5GB | ~2,800/s |
| 500K (File) | ~220s | ~0.80s | ~400s | ~150MB | ~2,300/s |
| 500K (Swap) | ~210s | ~0.80s | ~390s | ~120MB | ~2,400/s |
| 500K (Gzip) | ~230s | ~0.80s | ~420s | ~200MB | ~2,200/s |

### 12.3 推荐配置

**基于测试结果的推荐**:

| 数据量范围 | 推荐虚拟化方案 | 推荐JVM内存 | 预期性能 |
|-----------|--------------|------------|---------|
| < 10,000 | 无虚拟化 | -Xmx1g | 优秀 |
| 10,000 - 50,000 | 无虚拟化或File | -Xmx2g | 良好 |
| 50,000 - 100,000 | File或Swap | -Xmx4g | 良好 |
| 100,000 - 500,000 | Swap或Gzip | -Xmx8g | 可接受 |
| > 500,000 | Gzip + 分批处理 | -Xmx16g | 分批处理 |

### 12.4 技术选型建议

**适用场景**:
- ✅ 定期批量报表生成
- ✅ 数据量在100万以内的明细报表
- ✅ 需要多种输出格式（HTML/PDF/Excel）
- ✅ 复杂的报表布局和样式

**不适用场景**:
- ❌ 实时在线查询（响应时间要求<1s）
- ❌ 超大数据量（>100万条）的单一报表
- ❌ 高并发场景（>100 QPS）
- ❌ 简单的数据导出（CSV即可满足）

**优化方向**:
1. 使用虚拟化器处理大数据量
2. 简化报表模板，减少复杂表达式
3. 采用分批处理策略
4. 使用报表缓存机制
5. 优化数据源查询性能

---

## 附录

### A. 文件清单

```
demo/samples/performance-html/
├── src/
│   ├── datasource/
│   │   └── OrderPerformanceDataSource.java
│   ├── engine/
│   │   ├── PerformanceEvaluator.java
│   │   ├── VirtualizerFactory.java
│   │   ├── PerformanceMetrics.java
│   │   ├── TestSession.java
│   │   └── ProgressInfo.java
│   └── servlets/
│       ├── PerformanceTestServlet.java
│       └── ReportViewerServlet.java
├── reports/
│   └── OrderDetailReport.jrxml
├── web/
│   ├── performance-dashboard.html
│   ├── report-viewer.html
│   ├── css/
│   │   ├── dashboard.css
│   │   └── viewer.css
│   └── js/
│       ├── dashboard.js
│       └── report-viewer.js
├── output/
│   ├── reports/
│   ├── results/
│   └── logs/
├── pom.xml
├── README.md
├── QUICKSTART.md
├── API.md
└── PERFORMANCE_EVALUATION_PLAN.md
```

### B. 依赖项

**核心依赖**:
```xml
<dependencies>
    <!-- JasperReports -->
    <dependency>
        <groupId>net.sf.jasperreports</groupId>
        <artifactId>jasperreports</artifactId>
        <version>${jasperreports.version}</version>
    </dependency>

    <!-- Servlet API -->
    <dependency>
        <groupId>javax.servlet</groupId>
        <artifactId>javax.servlet-api</artifactId>
        <version>3.1.0</version>
        <scope>provided</scope>
    </dependency>

    <!-- Gson -->
    <dependency>
        <groupId>com.google.code.gson</groupId>
        <artifactId>gson</artifactId>
        <version>2.10.1</version>
    </dependency>

    <!-- Logging -->
    <dependency>
        <groupId>org.slf4j</groupId>
        <artifactId>slf4j-api</artifactId>
        <version>1.7.36</version>
    </dependency>
    <dependency>
        <groupId>ch.qos.logback</groupId>
        <artifactId>logback-classic</artifactId>
        <version>1.2.11</version>
    </dependency>
</dependencies>
```

### C. 术语表

| 术语 | 英文 | 说明 |
|------|------|------|
| 虚拟化器 | Virtualizer | JasperReports的内存管理机制 |
| 报表填充 | Report Fill | 将数据填充到报表模板的过程 |
| 报表导出 | Report Export | 将填充后的报表转换为输出格式 |
| 流式数据源 | Streaming DataSource | 按需生成数据的数据源 |
| 首页渲染时间 | First Page Render Time | 第一页可见所需的时间 |
| 完全渲染时间 | Full Render Time | 所有页面生成完成的时间 |

---

**文档结束**
