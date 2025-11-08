# JasperReport 性能压测报告

## 概述
- 目标：验证在不同模板复杂度、数据量和输出格式下，JasperReport 的吞吐、延迟与资源占用；给出可复现方法与优化建议。
- 关注三段耗时：数据获取（Data）、填充/分页（Fill/Layout）、导出（Export）。
- 核心指标：P50/P95 耗时、吞吐、内存峰值、GC 暂停、虚拟化命中率、失败率。

## 测试环境
- 硬件（示例）：8 vCPU、32 GB RAM、本地 NVMe SSD。
- 软件：macOS 13+/Linux、JDK 17、JasperReports 6.x/7.x、Maven 3.9。
- JVM：`-Xms2g -Xmx8g -XX:+UseG1GC -XX:MaxGCPauseMillis=200`（根据场景调整）。
- 虚拟化目录：`/tmp/jasper`（SSD 路径，监控空间即可）。

## 模板与场景
- S1 简单明细：单列、无组、轻样式。
- S2 组报表：多组头/尾，`reprintHeaderOnEachPage/Column`，少量图表。
- S3 复杂版式：嵌套子报表、`keepTogether`、富文本。
- S4 连续表：面向 Excel/HTML，关闭分页。
- 输出格式：PDF、XLSX（推荐流式）、HTML。
- 数据量等级（参考）：S=1万、M=10万、L=100万、XL=500万（仅流式导出器）。

## 指标定义
- 吞吐：每秒完成报表数（TPS），并发 `C∈{1,5,10,20,50}`。
- 延迟：Fill 耗时、Export 耗时、总耗时的 P50/P95。
- 资源：Heap 峰值、RSS、GC 暂停、磁盘写入（虚拟化）。
- 稳定性：失败率（超时、OOM、磁盘不足等）。

## 基准配置
```java
// 报表参数示例
Map<String, Object> params = new HashMap<>();

// Excel/HTML 建议忽略分页
params.put(JRParameter.IS_IGNORE_PAGINATION, Boolean.TRUE); // 连续表场景启用

// 使用 JRSwapFileVirtualizer（更适合大报表）
JRSwapFile swap = new JRSwapFile("/tmp/jasper", 4096, 1000);
JRSwapFileVirtualizer virt = new JRSwapFileVirtualizer(1000, swap, true);
params.put(JRParameter.REPORT_VIRTUALIZER, virt);

// 结束后清理
try { /* fill & export */ } finally { virt.cleanup(); }
```

### 导出器优化建议
- PDF：开启压缩与字体子集；控制图片分辨率与自定义字体数量。
- XLSX：优先使用流式写法（项目可参考 `ext/fastexcel/` 扩展）；减少单元格独立样式。
- HTML：资源走缓存；图表预渲染为 `PNG/SVG` 并复用。

### 数据层实践
- JDBC：前向只读游标、合理 `fetchSize`（如 `1000`），避免一次性加载全部数据。
- 计算前移：尽可能下推聚合/排序；热点报表做 ETL 预聚合或物化视图。

## 压测方法
1. 预热：每场景先运行 10 次不计入统计。
2. 压测：固定并发（如 10/20/50）跑 2–5 分钟，记录所有指标。
3. 采集：打开 GC 日志、JFR 或 Prometheus（Heap、GC、CPU、IO、延迟、吞吐）。
4. 变更维度：
   - 模板复杂度（S1→S3）
   - 数据量（S→XL）
   - 输出格式（PDF/XLSX/HTML）
   - 分页模式（分页 vs 忽略分页）

## 示例基线结果（参考，不同环境会有差异）
- 环境：8 vCPU/32GB，JDK 17，NVMe SSD。
- 并发 20，数据量 M（10 万行）。

| 场景 | 格式 | Fill P50/P95 | Export P50/P95 | 内存峰值 | TPS |
|---|---|---|---|---|---|
| S1 简单明细 | PDF | 0.8s / 1.2s | 0.5s / 0.9s | 600MB | 10–12 |
| S2 组报表 | PDF | 1.4s / 2.2s | 0.7s / 1.1s | 900MB | 6–8 |
| S3 复杂版式 | PDF | 2.5s / 4.0s | 1.0s / 1.8s | 1.2GB | 3–5 |
| S4 连续表 | XLSX | 0.6s / 0.9s | 1.0s / 1.6s | 700MB | 9–11 |
| S4 连续表 | HTML | 0.5s / 0.8s | 0.4s / 0.7s | 500MB | 12–14 |

关键观察：
- 忽略分页（S4）显著降低 Fill 的复杂度，提升吞吐，尤其是 Excel/HTML。
- 复杂组与 `keepTogether` 会增加溢出重排与元素范围移动，导致 Fill 耗时抬升。
- 虚拟化能稳定内存峰值，但磁盘 IO 增加，需 SSD 与容量监控。

## 可复现实验步骤
1. 选择模板：
   - 简单明细：`demo/samples/list/` 或 `demo/samples/table/`
   - 组报表：`demo/samples/book/`、`group` 类样例
   - 复杂版式：`demo/samples/subreport/`、`crosstabs/`
2. 预编译模板：将 `.jrxml` 编译为 `.jasper` 并缓存。
3. 构造数据源：使用 `JRDataSource` 生成器或连接 HSQLDB 示例库；设置 `fetchSize=1000`。
4. 运行压测：并发调用 Fill+Export 流程，记录时间与资源（可用 JMH/JMeter/Gatling 或自写线程池）。

### Java 简易压测示例（单进程并发）
```java
public class JasperPerfDemo {
  static class GenDataSource implements JRDataSource {
    private final int total; int i = 0; Map<String,Object> row;
    GenDataSource(int total){ this.total = total; }
    @Override public boolean next() { if (i >= total) return false; i++; row = Map.of("name", "item"+i, "value", i); return true; }
    @Override public Object getFieldValue(JRField f) { return row.getOrDefault(f.getName(), null); }
  }

  public static void main(String[] args) throws Exception {
    JasperReport rpt = JasperCompileManager.compileReport("path/to/template.jrxml");
    Map<String,Object> params = new HashMap<>();
    params.put(JRParameter.IS_IGNORE_PAGINATION, Boolean.FALSE); // 连续表改为 TRUE
    JRSwapFile swap = new JRSwapFile("/tmp/jasper", 4096, 1000);
    JRSwapFileVirtualizer virt = new JRSwapFileVirtualizer(1000, swap, true);
    params.put(JRParameter.REPORT_VIRTUALIZER, virt);

    int threads = 20, rows = 100_000;
    ExecutorService pool = Executors.newFixedThreadPool(threads);
    List<Future<Long>> times = new ArrayList<>();
    for (int t=0; t<threads; t++) {
      times.add(pool.submit(() -> {
        long s=System.nanoTime();
        JasperPrint jp = JasperFillManager.fillReport(rpt, params, new JRBeanCollectionDataSource(Collections.nCopies(rows, Map.of("name","x","value",1))));
        // PDF 导出示例
        JRPdfExporter exp = new JRPdfExporter();
        exp.setExporterInput(new SimpleExporterInput(jp));
        exp.setExporterOutput(new SimpleOutputStreamExporterOutput("/tmp/out-"+UUID.randomUUID()+".pdf"));
        exp.exportReport();
        return (System.nanoTime()-s)/1_000_000; // ms
      }));
    }
    for (Future<Long> f : times) System.out.println("elapsed(ms)="+f.get());
    pool.shutdown(); virt.cleanup();
  }
}
```

> 备注：生产环境建议分离 Fill 与 Export 进程，导出器分别配置资源配额；上述示例仅演示端到端测量。

## 监控与采集
- GC 日志：`-Xlog:gc*:file=/tmp/gc.log:time,uptime,level,tags`（JDK 17）。
- JFR：`-XX:StartFlightRecording=filename=/tmp/jfr.jfr,settings=profile`。
- 指标：Fill/Export 耗时、Heap 峰值、GC 暂停、虚拟化写入量、失败率、文件大小。

## 常见瓶颈与对策
- 分页与组控制：大量 `keepTogether`、防孤立页脚会导致回退与重排 → 仅在必要处启用；对长明细尽量使用连续表。
- 子报表层级过深：优先 `Table` 组件替代嵌套子报表；合并表达式计算到数据层。
- 资源热度：热点报表结果/图片/图表资源缓存；模板 `.jasper` 预编译与 LRU 缓存。
- 导出器内存：XLSX 流式/`Fastexcel`；PDF 压缩与字体子集；HTML 资源缓存。
- 数据侧：流式游标与 `fetchSize`；索引、聚合/物化视图，降低引擎计算压力。

## 验收门槛（建议）
- 单节点并发 20：S2 组报表 M 级数据，总耗时 P95 ≤ 3s，失败率 ≤ 0.1%。
- Excel 连续表：M 级数据并发 20，TPS ≥ 9；内存峰值 ≤ 1GB。
- PDF 复杂版式：M 级数据并发 10，P95 ≤ 5s；文件大小可控（压缩与字体子集启用）。

## 风险与注意
- 虚拟化清理：完成后务必 `cleanup()`；监控磁盘空间与写入量。
- OOM/GC 震荡：限制并发、分离队列（轻/重报表）、调整 `-Xmx` 与 GC 设置。
- 资源隔离：容器配额与线程池上限；避免重报表阻塞轻任务。

## 结论
- JasperReport 在合理设计与配置下可支持高并发与大数据量报表。整体系于：忽略分页（提升吞吐）、虚拟化（稳内存）、模板预编译与缓存、数据层前移、导出器流式化、并发隔离与监控告警。

---
附：如果需要，我可以基于你当前的模板和数据源，生成针对性压测配置文件与脚本（JMeter/Gatling 或 Java Harness），并把结果图（延迟分布、吞吐对并发）加入本报告。