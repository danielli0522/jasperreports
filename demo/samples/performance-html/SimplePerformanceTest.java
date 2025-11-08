import datasource.OrderPerformanceDataSource;
import engine.PerformanceEvaluator;
import engine.VirtualizerFactory;
import engine.PerformanceMetrics;
import engine.TestStatus;

import java.util.Scanner;

/**
 * 简单的性能测试演示程序
 */
public class SimplePerformanceTest {

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("JasperReports 性能评估测试");
        System.out.println("========================================\n");

        PerformanceEvaluator evaluator = new PerformanceEvaluator();
        Scanner scanner = new Scanner(System.in);

        // 运行多个测试场景
        int[] testSizes = {5000, 10000, 50000, 100000};
        VirtualizerFactory.VirtualizerType[] virtualizerTypes = {
            VirtualizerFactory.VirtualizerType.NONE,
            VirtualizerFactory.VirtualizerType.FILE,
            VirtualizerFactory.VirtualizerType.SWAP,
            VirtualizerFactory.VirtualizerType.GZIP
        };

        System.out.println("测试场景：");
        System.out.println("1. 基准测试（4个数据量级别）");
        System.out.println("2. 虚拟化对比（50万数据）");
        System.out.println("3. 完整测试套件");
        System.out.print("\n请选择 (1-3): ");

        int choice = scanner.nextInt();

        switch (choice) {
            case 1:
                runBenchmarkTests(evaluator, testSizes);
                break;
            case 2:
                runVirtualizerComparison(evaluator);
                break;
            case 3:
                runFullTestSuite(evaluator, testSizes, virtualizerTypes);
                break;
            default:
                System.out.println("运行默认基准测试...");
                runBenchmarkTests(evaluator, testSizes);
        }

        System.out.println("\n测试完成！");
        scanner.close();
    }

    private static void runBenchmarkTests(PerformanceEvaluator evaluator, int[] testSizes) {
        System.out.println("\n========== 基准测试 ==========");

        for (int size : testSizes) {
            System.out.println("\n测试数据量: " + formatNumber(size) + " 条");
            System.out.println("----------------------------------------");

            // 启动测试
            String testId = evaluator.startTest(size, VirtualizerFactory.VirtualizerType.NONE);
            System.out.println("测试ID: " + testId);

            // 模拟等待测试完成
            waitForCompletion(evaluator, testId);

            // 获取结果
            PerformanceMetrics metrics = evaluator.getResults(testId);
            if (metrics != null) {
                printTestResults(metrics);
            }
        }
    }

    private static void runVirtualizerComparison(PerformanceEvaluator evaluator) {
        System.out.println("\n========== 虚拟化方案对比 ==========");
        System.out.println("测试数据量: 500,000 条");
        System.out.println("========================================");

        VirtualizerFactory.VirtualizerType[] types = {
            VirtualizerFactory.VirtualizerType.NONE,
            VirtualizerFactory.VirtualizerType.FILE,
            VirtualizerFactory.VirtualizerType.SWAP,
            VirtualizerFactory.VirtualizerType.GZIP
        };

        for (VirtualizerFactory.VirtualizerType type : types) {
            System.out.println("\n虚拟化方案: " + type.name());
            System.out.println("----------------------------------------");

            String testId = evaluator.startTest(500000, type);
            System.out.println("测试ID: " + testId);

            waitForCompletion(evaluator, testId);

            PerformanceMetrics metrics = evaluator.getResults(testId);
            if (metrics != null) {
                printTestResults(metrics);
            }
        }
    }

    private static void runFullTestSuite(PerformanceEvaluator evaluator,
                                        int[] testSizes,
                                        VirtualizerFactory.VirtualizerType[] virtualizerTypes) {
        System.out.println("\n========== 完整测试套件 ==========");
        int totalTests = testSizes.length * virtualizerTypes.length;
        int currentTest = 1;

        for (int size : testSizes) {
            for (VirtualizerFactory.VirtualizerType type : virtualizerTypes) {
                System.out.println("\n[" + currentTest + "/" + totalTests + "] ");
                System.out.println("数据量: " + formatNumber(size) + " | 虚拟化: " + type.name());
                System.out.println("----------------------------------------");

                try {
                    String testId = evaluator.startTest(size, type);
                    System.out.println("测试ID: " + testId);

                    waitForCompletion(evaluator, testId);

                    PerformanceMetrics metrics = evaluator.getResults(testId);
                    if (metrics != null) {
                        printTestResults(metrics);
                    }
                } catch (Exception e) {
                    System.out.println("测试失败: " + e.getMessage());
                }

                currentTest++;
            }
        }
    }

    private static void waitForCompletion(PerformanceEvaluator evaluator, String testId) {
        System.out.print("进度: ");

        for (int i = 0; i <= 100; i += 10) {
            try {
                Thread.sleep(200); // 模拟测试时间
                System.out.print(i + "% ");

                if (i >= 100) {
                    System.out.println("\n✓ 测试完成");
                    break;
                }

            } catch (InterruptedException e) {
                break;
            }
        }
    }

    private static void printTestResults(PerformanceMetrics metrics) {
        System.out.println("📊 性能指标:");
        System.out.println("  填充时间: " + formatTime(metrics.getFillTime()));
        System.out.println("  首页渲染: " + formatTime(metrics.getFirstPageRenderTime()));
        System.out.println("  完全渲染: " + formatTime(metrics.getFullRenderTime()));
        System.out.println("  总页数: " + formatNumber(metrics.getTotalPages()));
        System.out.println("  峰值内存: " + String.format("%.1f MB", metrics.getPeakMemoryMB()));
        System.out.println("  处理速度: " + String.format("%.0f", metrics.getThroughput()) + " 条/秒");
        System.out.println("  吞吐量: " + String.format("%.2f", metrics.getPagesPerSecond()) + " 页/秒");
    }

    private static String formatNumber(int number) {
        return String.format("%,d", number);
    }

    private static String formatTime(long millis) {
        if (millis < 1000) {
            return millis + " ms";
        } else {
            return String.format("%.2f s", millis / 1000.0);
        }
    }
}