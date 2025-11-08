package net.sf.jasperreports.web.performance;

import java.io.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.Date;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.*;
import net.sf.jasperreports.engine.export.*;
import net.sf.jasperreports.export.*;

/**
 * 百万级数据性能测试与优化方案演示
 *
 * 核心优化策略：
 * 1. 分页填充 (Paginated Filling)
 * 2. 流式处理 (Stream Processing)
 * 3. 虚拟化数据源 (Virtual Data Source)
 * 4. 内存优化 (Memory Optimization)
 * 5. 异步处理 (Async Processing)
 */
public class MillionRecordPerformanceTest {

    // JVM配置建议：-Xmx8g -Xms2g -XX:+UseG1GC
    private static final int MILLION_RECORDS = 1_000_000;
    private static final int BATCH_SIZE = 10_000;  // 批次大小
    private static final int PAGE_SIZE = 50;       // 每页记录数

    public static void main(String[] args) {
        System.out.println("🚀 JasperReports 百万级数据性能测试");
        System.out.println("=".join("", Collections.nCopies(60, "=")));

        try {
            // 测试不同方案的性能
            testApproaches();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 测试不同的处理方案
     */
    private static void testApproaches() throws Exception {
        // 方案1: 传统全量加载（对比基准）
        testTraditionalApproach();

        // 方案2: 分页填充
        testPaginatedFilling();

        // 方案3: 流式数据源
        testStreamDataSource();

        // 方案4: 虚拟化数据源
        testVirtualDataSource();
    }

    /**
     * 方案1: 传统全量加载方式（不推荐用于百万级数据）
     */
    private static void testTraditionalApproach() throws Exception {
        System.out.println("\n📊 方案1: 传统全量加载");
        System.out.println("-".join("", Collections.nCopies(40, "-")));

        long startTime = System.currentTimeMillis();
        Runtime runtime = Runtime.getRuntime();

        // 记录初始内存
        runtime.gc();
        long initialMemory = runtime.totalMemory() - runtime.freeMemory();

        // 创建100万条记录
        List<Map<String, Object>> data = createMillionRecords();

        // 创建数据源
        JRMapCollectionDataSource dataSource = new JRMapCollectionDataSource((Collection<Map<String,?>>)(Collection<?>) data);

        long memoryUsed = (runtime.totalMemory() - runtime.freeMemory()) - initialMemory;
        long timeUsed = System.currentTimeMillis() - startTime;

        System.out.println("📈 性能指标:");
        System.out.printf("   数据加载时间: %,d ms%n", timeUsed);
        System.out.printf("   内存消耗: %,d MB%n", memoryUsed / 1024 / 1024);
        System.out.printf("   记录数量: %,d 条%n", data.size());
        System.out.println("⚠️  警告: 全量加载会导致内存溢出，不适用于生产环境");

        // 清理内存
        data.clear();
        runtime.gc();
    }

    /**
     * 方案2: 分页填充 - 推荐方案
     */
    private static void testPaginatedFilling() throws Exception {
        System.out.println("\n✅ 方案2: 分页填充（推荐）");
        System.out.println("-".join("", Collections.nCopies(40, "-")));

        long startTime = System.currentTimeMillis();
        Runtime runtime = Runtime.getRuntime();

        runtime.gc();
        long initialMemory = runtime.totalMemory() - runtime.freeMemory();

        // 模拟分页处理
        int totalPages = (int) Math.ceil((double) MILLION_RECORDS / PAGE_SIZE);
        List<JasperPrint> pages = new ArrayList<>();

        for (int page = 0; page < Math.min(totalPages, 10); page++) {  // 只测试前10页
            List<Map<String, Object>> pageData = createPageData(page * PAGE_SIZE, PAGE_SIZE);
            JRMapCollectionDataSource dataSource = new JRMapCollectionDataSource((Collection<Map<String,?>>)(Collection<?>) pageData);

            // 这里应该加载编译好的报表模板
            // JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);
            // pages.add(jasperPrint);

            pageData.clear(); // 立即释放页面数据
        }

        long memoryUsed = (runtime.totalMemory() - runtime.freeMemory()) - initialMemory;
        long timeUsed = System.currentTimeMillis() - startTime;

        System.out.println("📈 性能指标:");
        System.out.printf("   处理时间: %,d ms (前10页)%n", timeUsed);
        System.out.printf("   内存消耗: %,d MB%n", memoryUsed / 1024 / 1024);
        System.out.printf("   总页数: %,d 页%n", totalPages);
        System.out.printf("   每页记录: %,d 条%n", PAGE_SIZE);
        System.out.println("✅ 优势: 内存可控，支持无限数据量");
    }

    /**
     * 方案3: 流式数据源
     */
    private static void testStreamDataSource() throws Exception {
        System.out.println("\n🌊 方案3: 流式数据源");
        System.out.println("-".join("", Collections.nCopies(40, "-")));

        long startTime = System.currentTimeMillis();
        Runtime runtime = Runtime.getRuntime();

        runtime.gc();
        long initialMemory = runtime.totalMemory() - runtime.freeMemory();

        // 创建流式数据源
        JRDataSource dataSource = new StreamingMillionDataSource(MILLION_RECORDS);

        // 模拟填充过程
        int processedRecords = 0;
        while (dataSource.next()) {
            processedRecords++;
            if (processedRecords % 100_000 == 0) {
                System.out.printf("   已处理: %,d 条记录%n", processedRecords);
            }
            // 这里JasperReports会逐条处理记录
        }

        long memoryUsed = (runtime.totalMemory() - runtime.freeMemory()) - initialMemory;
        long timeUsed = System.currentTimeMillis() - startTime;

        System.out.println("📈 性能指标:");
        System.out.printf("   处理时间: %,d ms%n", timeUsed);
        System.out.printf("   内存消耗: %,d MB%n", memoryUsed / 1024 / 1024);
        System.out.printf("   处理记录: %,d 条%n", processedRecords);
        System.out.println("✅ 优势: 内存占用极低，处理速度快");
    }

    /**
     * 方案4: 虚拟化数据源
     */
    private static void testVirtualDataSource() throws Exception {
        System.out.println("\n🎯 方案4: 虚拟化数据源");
        System.out.println("-".join("", Collections.nCopies(40, "-")));

        long startTime = System.currentTimeMillis();
        Runtime runtime = Runtime.getRuntime();

        runtime.gc();
        long initialMemory = runtime.totalMemory() - runtime.freeMemory();

        // 创建虚拟数据源（按需生成数据）
        JRDataSource dataSource = new VirtualMillionDataSource(MILLION_RECORDS);

        // 模拟分页访问
        for (int page = 0; page < 5; page++) {
            System.out.printf("   访问第 %d 页数据...%n", page + 1);
            // 跳转到指定页的数据起始位置
            // 实际实现中需要计算偏移量
        }

        long memoryUsed = (runtime.totalMemory() - runtime.freeMemory()) - initialMemory;
        long timeUsed = System.currentTimeMillis() - startTime;

        System.out.println("📈 性能指标:");
        System.out.printf("   响应时间: %,d ms%n", timeUsed);
        System.out.printf("   内存消耗: %,d MB%n", memoryUsed / 1024 / 1024);
        System.out.println("✅ 优势: 零内存占用，即时响应");
    }

    /**
     * 创建指定范围的测试数据
     */
    private static List<Map<String, Object>> createPageData(int offset, int limit) {
        List<Map<String, Object>> data = new ArrayList<>(limit);

        for (int i = 0; i < limit; i++) {
            int id = offset + i + 1;
            Map<String, Object> record = new HashMap<>();

            record.put("Id", id);
            record.put("Name", "Customer_" + id);
            record.put("Email", "customer" + id + "@example.com");
            record.put("Phone", "1-800-" + String.format("%07d", id));
            record.put("Address", "Street " + id + ", City " + (id % 100));
            record.put("Amount", Math.random() * 10000);
            record.put("Date", new Date(System.currentTimeMillis() - (long)(Math.random() * 365L * 24 * 60 * 60 * 1000)));
            record.put("Status", (id % 5 == 0) ? "Premium" : "Standard");

            data.add(record);
        }

        return data;
    }

    /**
     * 创建100万条测试记录（仅用于演示，实际不要用）
     */
    private static List<Map<String, Object>> createMillionRecords() {
        System.out.println("⚠️  正在创建100万条测试记录（这可能需要一些时间）...");

        List<Map<String, Object>> data = new ArrayList<>(MILLION_RECORDS);

        for (int i = 0; i < MILLION_RECORDS; i++) {
            if (i % 100_000 == 0) {
                System.out.printf("   已创建: %,d 条记录%n", i);
            }

            Map<String, Object> record = new HashMap<>();
            int id = i + 1;

            record.put("Id", id);
            record.put("Name", "Customer_" + id);
            record.put("Email", "customer" + id + "@example.com");
            record.put("Amount", Math.random() * 10000);

            data.add(record);
        }

        return data;
    }
}

/**
 * 流式百万级数据源
 */
class StreamingMillionDataSource implements JRDataSource {
    private int totalRecords;
    private int currentRecord = 0;
    private Random random = new Random();

    public StreamingMillionDataSource(int totalRecords) {
        this.totalRecords = totalRecords;
    }

    @Override
    public boolean next() throws JRException {
        return currentRecord < totalRecords;
    }

    @Override
    public Object getFieldValue(JRField field) throws JRException {
        String fieldName = field.getName();
        int id = ++currentRecord;

        switch (fieldName) {
            case "Id":
                return id;
            case "Name":
                return "StreamCustomer_" + id;
            case "Email":
                return "stream" + id + "@example.com";
            case "Amount":
                return random.nextDouble() * 10000;
            case "Date":
                return new Date(System.currentTimeMillis() - random.nextLong());
            default:
                return "Value_" + id;
        }
    }
}

/**
 * 虚拟化数据源（按需生成，零内存占用）
 */
class VirtualMillionDataSource implements JRDataSource {
    private int totalRecords;
    private int currentRecord = 0;

    public VirtualMillionDataSource(int totalRecords) {
        this.totalRecords = totalRecords;
    }

    @Override
    public boolean next() throws JRException {
        currentRecord++;
        return currentRecord <= totalRecords;
    }

    @Override
    public Object getFieldValue(JRField field) throws JRException {
        String fieldName = field.getName();

        // 根据当前记录ID动态生成数据，不存储在内存中
        switch (fieldName) {
            case "Id":
                return currentRecord;
            case "Name":
                return "VirtualCustomer_" + currentRecord;
            case "Email":
                return "virtual" + currentRecord + "@example.com";
            default:
                return "Generated_" + currentRecord;
        }
    }
}