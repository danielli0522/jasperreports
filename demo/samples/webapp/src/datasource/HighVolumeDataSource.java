/*
 * JasperReports - Free Java Reporting Library.
 * Copyright (C) 2001 - 2025 Cloud Software Group, Inc. All rights reserved.
 * http://www.jaspersoft.com
 */
package datasource;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 高性能大数据源，专门用于处理10万+明细记录
 * 特点：
 * 1. 内存高效 - 不在内存中保存所有记录
 * 2. 流式处理 - 按需生成每条记录
 * 3. 性能监控 - 内置性能统计
 * 4. 数据逼真 - 生成真实的业务数据
 */
public class HighVolumeDataSource implements JRDataSource {

    private final int totalRecords;
    private int currentRecord = -1;
    private long startTime;

    // 性能统计
    private long lastReportTime;
    private int recordsSinceLastReport;

    // 业务数据字典
    private static final String[] PRODUCT_NAMES = {
        "MacBook Pro 14寸", "iPhone 15 Pro", "iPad Air", "AirPods Pro",
        "Apple Watch Series 9", "iMac 24寸", "Mac mini", "Mac Studio",
        "ThinkPad X1 Carbon", "Dell XPS 13", "Surface Pro 9", "HP EliteBook",
        "Samsung Galaxy S24", "Google Pixel 8", "OnePlus 12", "Xiaomi 14"
    };

    private static final String[] CATEGORIES = {
        "笔记本电脑", "智能手机", "平板电脑", "耳机音响",
        "智能手表", "台式机", "迷你电脑", "工作站",
        "显示器", "键盘鼠标", "网络设备", "存储设备"
    };

    private static final String[] CUSTOMERS = {
        "阿里巴巴集团", "腾讯控股", "百度公司", "字节跳动", "美团",
        "华为技术", "小米集团", "京东集团", "网易公司", "拼多多",
        "工商银行", "建设银行", "中国平安", "招商银行", "中国移动",
        "中国联通", "中国电信", "上汽集团", "比亚迪", "宁德时代"
    };

    private static final String[] REGIONS = {
        "华东地区", "华北地区", "华南地区", "华中地区",
        "西南地区", "西北地区", "东北地区", "港澳台地区"
    };

    private static final String[] SALES_REPS = {
        "张经理", "李总监", "王主管", "赵专员", "钱代表",
        "孙经理", "周总监", "吴主管", "郑专员", "冯代表"
    };

    public HighVolumeDataSource(int totalRecords) {
        this.totalRecords = Math.max(0, totalRecords);
        this.startTime = System.currentTimeMillis();
        this.lastReportTime = startTime;
        System.out.println("HighVolumeDataSource: 初始化完成，准备生成 " + totalRecords + " 条记录");
    }

    @Override
    public boolean next() throws JRException {
        currentRecord++;

        // 每处理10000条记录输出一次进度
        if (currentRecord > 0 && currentRecord % 10000 == 0) {
            long currentTime = System.currentTimeMillis();
            long elapsed = currentTime - lastReportTime;
            long totalElapsed = currentTime - startTime;
            double recordsPerSecond = 10000.0 / (elapsed / 1000.0);
            double overallSpeed = currentRecord / (totalElapsed / 1000.0);

            System.out.println(String.format(
                "进度: %d/%d (%.1f%%) - 当前速度: %.0f 记录/秒, 平均速度: %.0f 记录/秒",
                currentRecord, totalRecords, (currentRecord * 100.0 / totalRecords),
                recordsPerSecond, overallSpeed
            ));

            lastReportTime = currentTime;
            recordsSinceLastReport = 0;
        }

        return currentRecord < totalRecords;
    }

    @Override
    public Object getFieldValue(JRField field) throws JRException {
        String fieldName = field.getName();
        int recordId = currentRecord + 1;

        // 使用固定的种子确保数据可重现
        ThreadLocalRandom random = ThreadLocalRandom.current();
        long seed = recordId * 31L;
        random.setSeed(seed);

        switch (fieldName) {
            case "Id":
                return recordId;

            case "Name":
                return "Name " + recordId;

            case "Street":
                return (recordId % 2 == 0 ? "Avenue " : "Street ") + recordId;

            case "City":
                String[] cities = {"Berne","Boston","Chicago","Dallas","Lyon",
                    "New York","Oslo","Paris","San Francisco","Tokyo",
                    "Beijing","Shanghai","Shenzhen","Guangzhou","Nanjing"};
                return cities[recordId % cities.length];

            case "OrderId":
                return "ORD" + String.format("%08d", recordId);

            case "OrderDate":
                LocalDate baseDate = LocalDate.of(2024, 1, 1);
                LocalDate orderDate = baseDate.plusDays(random.nextInt(365));
                return orderDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

            case "ProductName":
                return PRODUCT_NAMES[random.nextInt(PRODUCT_NAMES.length)];

            case "Category":
                return CATEGORIES[random.nextInt(CATEGORIES.length)];

            case "CustomerName":
                return CUSTOMERS[random.nextInt(CUSTOMERS.length)];

            case "Region":
                return REGIONS[random.nextInt(REGIONS.length)];

            case "SalesRep":
                return SALES_REPS[random.nextInt(SALES_REPS.length)];

            case "Quantity":
                return random.nextInt(1, 101); // 1-100件

            case "UnitPrice":
                // 生成100-10000之间的单价
                return new BigDecimal(random.nextDouble(100.0, 10000.0))
                    .setScale(2, BigDecimal.ROUND_HALF_UP);

            case "TotalAmount":
                int quantity = random.nextInt(1, 101);
                BigDecimal unitPrice = new BigDecimal(random.nextDouble(100.0, 10000.0))
                    .setScale(2, BigDecimal.ROUND_HALF_UP);
                return unitPrice.multiply(new BigDecimal(quantity))
                    .setScale(2, BigDecimal.ROUND_HALF_UP);

            case "Discount":
                return new BigDecimal(random.nextDouble(0.0, 0.3)) // 0-30%折扣
                    .setScale(3, BigDecimal.ROUND_HALF_UP);

            case "NetAmount":
                int qty = random.nextInt(1, 101);
                BigDecimal price = new BigDecimal(random.nextDouble(100.0, 10000.0))
                    .setScale(2, BigDecimal.ROUND_HALF_UP);
                BigDecimal discountRate = new BigDecimal(random.nextDouble(0.0, 0.3))
                    .setScale(3, BigDecimal.ROUND_HALF_UP);
                BigDecimal netAmount = price.multiply(new BigDecimal(qty))
                    .multiply(BigDecimal.ONE.subtract(discountRate));
                return netAmount.setScale(2, BigDecimal.ROUND_HALF_UP);

            case "Priority":
                String[] priorities = {"低", "中", "高", "紧急"};
                return priorities[random.nextInt(priorities.length)];

            case "Status":
                String[] statuses = {"已完成", "处理中", "待审核", "已发货"};
                return statuses[random.nextInt(statuses.length)];

            case "ShippingMethod":
                String[] methods = {"顺丰快递", "中通快递", "圆通快递", "韵达快递", "EMS"};
                return methods[random.nextInt(methods.length)];

            case "DeliveryDate":
                LocalDate baseDate2 = LocalDate.of(2024, 1, 1).plusDays(random.nextInt(365));
                int deliveryDays = random.nextInt(1, 15); // 1-14天送达
                LocalDate deliveryDate = baseDate2.plusDays(deliveryDays);
                return deliveryDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

            case "CustomerCode":
                return "CUST" + String.format("%06d", recordId % 100000);

            case "ProductCode":
                return "PRD" + String.format("%04d", random.nextInt(10000));

            case "Warehouse":
                String[] warehouses = {"华东仓", "华北仓", "华南仓", "西南仓", "西北仓"};
                return warehouses[random.nextInt(warehouses.length)];

            case "Weight":
                return new BigDecimal(random.nextDouble(0.5, 50.0))
                    .setScale(2, BigDecimal.ROUND_HALF_UP) + " kg";

            case "TrackingNumber":
                return generateTrackingNumber(recordId);

            default:
                return null;
        }
    }

    /**
     * 生成物流追踪号
     */
    private String generateTrackingNumber(int recordId) {
        String[] prefixes = {"SF", "ZT", "YT", "YD", "EMS"};
        String prefix = prefixes[recordId % prefixes.length];
        int middle = 100000000 + (recordId * 37) % 900000000;
        int checksum = recordId % 10;
        return prefix + String.format("%09d", middle) + checksum;
    }

    /**
     * 获取性能统计信息
     */
    public PerformanceStats getPerformanceStats() {
        long currentTime = System.currentTimeMillis();
        long totalElapsed = currentTime - startTime;
        double avgSpeed = currentRecord / (totalElapsed / 1000.0);

        return new PerformanceStats(
            currentRecord, totalRecords, totalElapsed, avgSpeed
        );
    }

    /**
     * 性能统计数据类
     */
    public static class PerformanceStats {
        public final int processedRecords;
        public final int totalRecords;
        public final long elapsedMillis;
        public final double avgRecordsPerSecond;
        public final double completionPercentage;

        public PerformanceStats(int processed, int total, long elapsed, double speed) {
            this.processedRecords = processed;
            this.totalRecords = total;
            this.elapsedMillis = elapsed;
            this.avgRecordsPerSecond = speed;
            this.completionPercentage = total > 0 ? (processed * 100.0 / total) : 0.0;
        }

        @Override
        public String toString() {
            return String.format(
                "PerformanceStats{processed=%d/%d (%.1f%%), time=%dms, speed=%.0f records/sec}",
                processedRecords, totalRecords, completionPercentage, elapsedMillis, avgRecordsPerSecond
            );
        }
    }
}