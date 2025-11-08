package engine;

/**
 * 性能指标类
 *
 * 记录所有性能相关的指标数据
 */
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

    public PerformanceMetrics() {
        this.timestamp = System.currentTimeMillis();
    }

    // Getters and Setters

    public String getTestId() {
        return testId;
    }

    public void setTestId(String testId) {
        this.testId = testId;
    }

    public int getRecordCount() {
        return recordCount;
    }

    public void setRecordCount(int recordCount) {
        this.recordCount = recordCount;
    }

    public String getVirtualizerType() {
        return virtualizerType;
    }

    public void setVirtualizerType(String virtualizerType) {
        this.virtualizerType = virtualizerType;
    }

    public long getFillTime() {
        return fillTime;
    }

    public void setFillTime(long fillTime) {
        this.fillTime = fillTime;
    }

    public long getFirstPageRenderTime() {
        return firstPageRenderTime;
    }

    public void setFirstPageRenderTime(long firstPageRenderTime) {
        this.firstPageRenderTime = firstPageRenderTime;
    }

    public long getFullRenderTime() {
        return fullRenderTime;
    }

    public void setFullRenderTime(long fullRenderTime) {
        this.fullRenderTime = fullRenderTime;
    }

    public long getTotalTime() {
        return totalTime;
    }

    public void setTotalTime(long totalTime) {
        this.totalTime = totalTime;
    }

    public long getInitialMemory() {
        return initialMemory;
    }

    public void setInitialMemory(long initialMemory) {
        this.initialMemory = initialMemory;
    }

    public long getPeakMemory() {
        return peakMemory;
    }

    public void setPeakMemory(long peakMemory) {
        this.peakMemory = peakMemory;
    }

    public double getPeakMemoryMB() {
        return peakMemory / (1024.0 * 1024.0);
    }

    public double getThroughput() {
        return recordsPerSecond;
    }

    public long getFinalMemory() {
        return finalMemory;
    }

    public void setFinalMemory(long finalMemory) {
        this.finalMemory = finalMemory;
    }

    public double getRecordsPerSecond() {
        return recordsPerSecond;
    }

    public void setRecordsPerSecond(double recordsPerSecond) {
        this.recordsPerSecond = recordsPerSecond;
    }

    public double getPagesPerSecond() {
        return pagesPerSecond;
    }

    public void setPagesPerSecond(double pagesPerSecond) {
        this.pagesPerSecond = pagesPerSecond;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public long getOutputFileSize() {
        return outputFileSize;
    }

    public void setOutputFileSize(long outputFileSize) {
        this.outputFileSize = outputFileSize;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * 转换为简单字符串格式
     */
    public String toSimpleString() {
        return "testId=" + testId +
               "&recordCount=" + recordCount +
               "&virtualizerType=" + virtualizerType +
               "&fillTime=" + fillTime +
               "&firstPageRenderTime=" + firstPageRenderTime +
               "&fullRenderTime=" + fullRenderTime +
               "&totalPages=" + totalPages +
               "&peakMemoryMB=" + getPeakMemoryMB() +
               "&throughput=" + getThroughput();
    }

    /**
     * 打印性能摘要
     */
    public void printSummary() {
        System.out.println("\n========== 性能测试结果 ==========");
        System.out.println("测试ID: " + testId);
        System.out.println("数据量: " + formatNumber(recordCount) + " 条");
        System.out.println("虚拟化: " + virtualizerType);
        System.out.println("--------------------------------");
        System.out.println("填充时间: " + formatTime(fillTime));
        System.out.println("首页渲染: " + formatTime(firstPageRenderTime));
        System.out.println("完全渲染: " + formatTime(fullRenderTime));
        System.out.println("总耗时: " + formatTime(totalTime));
        System.out.println("--------------------------------");
        System.out.println("峰值内存: " + formatMemory(peakMemory));
        System.out.println("总页数: " + formatNumber(totalPages));
        System.out.println("处理速度: " + formatNumber((int) recordsPerSecond) + " 条/秒");
        System.out.println("=================================\n");
    }

    private String formatNumber(int number) {
        return String.format("%,d", number);
    }

    private String formatTime(long millis) {
        if (millis < 1000) {
            return millis + " ms";
        } else {
            return String.format("%.2f s", millis / 1000.0);
        }
    }

    private String formatMemory(long bytes) {
        double mb = bytes / (1024.0 * 1024.0);
        if (mb < 1024) {
            return String.format("%.1f MB", mb);
        } else {
            return String.format("%.2f GB", mb / 1024.0);
        }
    }
}
