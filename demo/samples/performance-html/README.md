# JasperReports 性能评估系统 - HTML动态分页

## 项目简介

这是一个全面的JasperReports性能评估系统，用于测试在不同数据量和虚拟化配置下的HTML动态分页性能。

**核心特性**:
- ✅ 支持4个数据量级别 (5K, 10K, 100K, 500K)
- ✅ 4种虚拟化方案对比 (无、File、Swap、Gzip)
- ✅ 20字段订单明细报表 + 总计
- ✅ HTML动态分页（前后端分离）
- ✅ 实时性能监控
- ✅ Web可视化测试控制台

**性能指标**:
- 报表填充时间
- **首页渲染时间** (用户体验关键指标)
- 完全渲染时间
- 峰值内存占用
- 处理速度 (条/秒)

---

## 快速开始

### 1. 环境要求

- **JDK**: 1.8+
- **Maven**: 3.6+
- **内存**: 建议8GB以上

### 2. 编译项目

```bash
cd demo/samples/performance-html
mvn clean compile
```

### 3. 启动Web服务器

```bash
# 使用内置Tomcat（推荐）
export MAVEN_OPTS="-Xmx4g -Xms1g -XX:+UseG1GC"
mvn tomcat7:run

# 服务器将在 http://localhost:8080/performance-html 启动
```

### 4. 访问测试控制台

打开浏览器访问：
```
http://localhost:8080/performance-html/performance-dashboard.html
```

### 5. 运行测试

1. **选择数据量**: 点击按钮选择 (5K / 10K / 100K / 500K)
2. **选择虚拟化**: 选择方案 (无 / File / Swap / Gzip)
3. **启动测试**: 点击"启动测试"按钮
4. **监控进度**: 观察实时进度条和性能数据
5. **查看结果**: 测试完成后查看性能指标和生成的报表

---

## 项目结构

```
demo/samples/performance-html/
├── src/
│   ├── datasource/
│   │   └── OrderPerformanceDataSource.java    # 流式数据源（20字段）
│   ├── engine/
│   │   ├── PerformanceEvaluator.java         # 测试引擎核心
│   │   ├── VirtualizerFactory.java           # 虚拟化配置工厂
│   │   ├── PerformanceMetrics.java           # 性能指标类
│   │   ├── TestSession.java                  # 测试会话
│   │   └── TestStatus.java                   # 测试状态枚举
│   └── servlets/
│       ├── PerformanceTestServlet.java       # 测试控制API
│       └── ReportViewerServlet.java          # 分页查看API
├── reports/
│   └── OrderDetailReport.jrxml               # 报表模板（20列）
├── web/
│   ├── performance-dashboard.html            # 测试控制台
│   ├── report-viewer.html                    # 报表查看器
│   ├── css/                                  # 样式文件
│   └── js/                                   # JavaScript脚本
├── output/                                    # 输出目录
│   ├── reports/                              # 生成的报表
│   ├── results/                              # JSON结果
│   └── logs/                                 # 日志
├── pom.xml                                   # Maven配置
├── README.md                                 # 本文件
├── QUICKSTART.md                             # 快速开始指南
└── PERFORMANCE_EVALUATION_PLAN.md            # 详细技术方案
```

---

## API接口

### 测试控制接口

#### POST `/api/test/start` - 启动测试
```json
请求:
{
    "recordCount": 100000,
    "virtualizer": "file"
}

响应:
{
    "testId": "test-20250108-143025-1234",
    "status": "STARTED",
    "message": "测试已启动"
}
```

#### GET `/api/test/progress/{testId}` - 查询进度
```json
响应:
{
    "testId": "test-20250108-143025-1234",
    "status": "FILLING",
    "statusDescription": "填充报表",
    "currentRecords": 45200,
    "totalRecords": 100000,
    "percentage": 45.2,
    "recordsPerSecond": 6485.3,
    "elapsedTime": 6970
}
```

#### GET `/api/test/results/{testId}` - 获取结果
```json
响应:
{
    "testId": "test-20250108-143025-1234",
    "recordCount": 100000,
    "virtualizerType": "FILE",
    "fillTime": 15420,
    "firstPageRenderTime": 234,
    "fullRenderTime": 18650,
    "totalTime": 34070,
    "peakMemory": 1258291200,
    "recordsPerSecond": 6485.3,
    "totalPages": 334
}
```

### 报表查看接口

#### GET `/api/report/page/{testId}/{pageNumber}` - 获取指定页面
```json
响应:
{
    "pageNumber": 1,
    "htmlContent": "<div>...</div>",
    "renderTime": 156
}
```

#### GET `/api/report/metrics/{testId}` - 获取报表元数据
```json
响应:
{
    "totalPages": 334,
    "totalRecords": 100000,
    "recordsPerPage": 299,
    "generatedAt": 1704705025000
}
```

---

## 技术实现

### 数据源设计

**流式数据源** - `OrderPerformanceDataSource.java`
- ✅ 按需生成数据，不占用内存
- ✅ 使用固定种子，数据可重现
- ✅ 内置性能监控和进度报告
- ✅ 支持20个业务字段

**20个订单字段**:
1. Id（序号）
2. OrderId（订单号）
3. OrderDate（订单日期）
4. CustomerName（客户名称）
5. CustomerCode（客户编码）
6. ProductName（产品名称）
7. ProductCode（产品编码）
8. Category（类别）
9. Quantity（数量）
10. UnitPrice（单价）
11. TotalAmount（总金额）
12. Discount（折扣）
13. NetAmount（净额）
14. SalesRep（销售代表）
15. Region（地区）
16. Status（状态）
17. Priority（优先级）
18. ShippingMethod（配送方式）
19. DeliveryDate（交货日期）
20. Warehouse（仓库）

### 虚拟化方案

| 方案 | 内存保留 | 适用场景 |
|------|---------|---------|
| **无虚拟化** | 全部 | <10K记录 |
| **File** | 2页 | 10K-50K记录 |
| **Swap** | 3页 | 50K-100K记录 |
| **Gzip** | 5页 | 100K+记录 |

### 性能优化

1. **数据源优化**: 流式生成，避免内存溢出
2. **虚拟化**: 根据数据量自动推荐方案
3. **分页导出**: 按需生成HTML页面
4. **GC优化**: 使用G1 GC，减少停顿时间

---

## 测试场景

### 基准测试
```
T1: 5,000条 + 无虚拟化     → 建立性能基线
T2: 10,000条 + 无虚拟化    → 常规业务场景
T3: 100,000条 + 无虚拟化   → 高负载场景
```

### 虚拟化对比（50万数据）
```
T4: 500,000条 + 无虚拟化   → 极限测试
T5: 500,000条 + File       → 文件虚拟化
T6: 500,000条 + Swap       → 交换文件虚拟化
T7: 500,000条 + Gzip       → 压缩虚拟化
```

---

## 常见问题

### Q1: OutOfMemoryError
**原因**: JVM内存不足

**解决方案**:
```bash
# 增加内存配置
export MAVEN_OPTS="-Xmx8g -Xms2g -XX:+UseG1GC"
mvn tomcat7:run

# 或使用虚拟化方案
选择: File / Swap / Gzip
```

### Q2: 报表模板找不到
**原因**: 编译未完成

**解决方案**:
```bash
mvn clean compile
```

### Q3: 测试进度卡住
**原因**: 数据量过大或资源不足

**建议**:
- 从小数据量开始测试（5K → 10K → 100K）
- 使用虚拟化方案
- 监控系统资源使用情况

---

## 性能基准（参考值）

| 数据量 | 填充时间 | 首页渲染 | 峰值内存 | 处理速度 |
|--------|---------|---------|---------|---------|
| 5K | ~0.8s | ~0.25s | ~50MB | ~6,000/s |
| 10K | ~1.5s | ~0.30s | ~80MB | ~6,500/s |
| 100K | ~18s | ~0.45s | ~500MB | ~5,500/s |
| 500K (File) | ~220s | ~0.80s | ~150MB | ~2,300/s |
| 500K (Swap) | ~210s | ~0.80s | ~120MB | ~2,400/s |
| 500K (Gzip) | ~230s | ~0.80s | ~200MB | ~2,200/s |

---

## 相关文档

- **[PERFORMANCE_EVALUATION_PLAN.md](PERFORMANCE_EVALUATION_PLAN.md)** - 详细技术方案
- **[QUICKSTART.md](QUICKSTART.md)** - 快速开始指南
- **JasperReports官方文档** - https://jasperreports.sourceforge.net/

---

## 许可证

本项目遵循JasperReports的LGPL许可证。

---

## 技术支持

如有问题，请参考：
1. PERFORMANCE_EVALUATION_PLAN.md（详细技术方案）
2. JasperReports官方文档
3. 项目Issue追踪
