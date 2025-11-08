package engine;

import datasource.OrderPerformanceDataSource;
import net.sf.jasperreports.engine.JasperPrint;

/**
 * 测试会话类
 *
 * 存储单个测试的所有状态信息
 */
public class TestSession {
    private String testId;
    private int recordCount;
    private VirtualizerFactory.VirtualizerType virtualizerType;
    private TestStatus status;
    private OrderPerformanceDataSource.ProgressInfo progress;
    private PerformanceMetrics metrics;
    private JasperPrint jasperPrint;
    private String error;

    public TestSession(String testId, int recordCount,
                      VirtualizerFactory.VirtualizerType virtualizerType) {
        this.testId = testId;
        this.recordCount = recordCount;
        this.virtualizerType = virtualizerType;
        this.status = TestStatus.PREPARING;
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

    public VirtualizerFactory.VirtualizerType getVirtualizerType() {
        return virtualizerType;
    }

    public void setVirtualizerType(VirtualizerFactory.VirtualizerType virtualizerType) {
        this.virtualizerType = virtualizerType;
    }

    public TestStatus getStatus() {
        return status;
    }

    public void setStatus(TestStatus status) {
        this.status = status;
        System.out.println("[测试状态] " + testId + " -> " + status);
    }

    public OrderPerformanceDataSource.ProgressInfo getProgress() {
        return progress;
    }

    public void setProgress(OrderPerformanceDataSource.ProgressInfo progress) {
        this.progress = progress;
    }

    public PerformanceMetrics getMetrics() {
        return metrics;
    }

    public void setMetrics(PerformanceMetrics metrics) {
        this.metrics = metrics;
    }

    public JasperPrint getJasperPrint() {
        return jasperPrint;
    }

    public void setJasperPrint(JasperPrint jasperPrint) {
        this.jasperPrint = jasperPrint;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    /**
     * 检查测试是否完成
     */
    public boolean isCompleted() {
        return status == TestStatus.COMPLETED;
    }

    /**
     * 检查测试是否失败
     */
    public boolean isFailed() {
        return status == TestStatus.FAILED;
    }

    /**
     * 检查测试是否正在运行
     */
    public boolean isRunning() {
        return status != TestStatus.COMPLETED && status != TestStatus.FAILED;
    }
}
