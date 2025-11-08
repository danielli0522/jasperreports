package datasource;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Random;
import java.util.function.Consumer;

/**
 * 订单性能测试数据源
 *
 * 特点：
 * 1. 流式生成数据，不占用内存
 * 2. 支持20个订单字段
 * 3. 内置性能监控和进度报告
 * 4. 使用固定种子确保数据可重现
 */
public class OrderPerformanceDataSource implements JRDataSource {

    private int currentRecord = -1;
    private final int totalRecords;
    private long startTime;
    private long lastReportTime;
    private int recordsSinceLastReport = 0;

    // 性能监控回调
    private Consumer<ProgressInfo> progressCallback;

    // 进度报告间隔（每N条记录报告一次）
    private static final int REPORT_INTERVAL = 10000;

    // 预定义数据池
    private static final String[] CUSTOMER_NAMES = {
        "ABC Corporation", "XYZ Industries", "Global Tech Solutions",
        "Prime Systems", "Elite Enterprises", "Mega Corp",
        "Tech Innovators", "Smart Solutions", "Future Systems",
        "Advanced Technology", "Digital Dynamics", "Enterprise Solutions"
    };

    private static final String[] PRODUCT_NAMES = {
        "Laptop Pro 15", "Desktop Workstation", "Tablet Air 10",
        "Smartphone X", "Monitor 27\"", "Keyboard Mechanical",
        "Mouse Wireless", "Headset Premium", "Webcam HD",
        "Printer Laser", "Scanner Document", "Router Gigabit"
    };

    private static final String[] CATEGORIES = {
        "Electronics", "Computers", "Peripherals", "Networking",
        "Office Equipment", "Accessories", "Mobile Devices"
    };

    private static final String[] REGIONS = {
        "North America", "Europe", "Asia Pacific", "Latin America",
        "Middle East", "Africa"
    };

    private static final String[] SALES_REPS = {
        "John Smith", "Mary Johnson", "David Brown", "Susan Davis",
        "Michael Wilson", "Jennifer Taylor", "Robert Anderson", "Lisa Thomas"
    };

    private static final String[] STATUSES = {
        "Pending", "Processing", "Shipped", "Delivered", "Cancelled"
    };

    private static final String[] PRIORITIES = {
        "Low", "Medium", "High", "Urgent"
    };

    private static final String[] SHIPPING_METHODS = {
        "Standard", "Express", "Next Day", "International"
    };

    private static final String[] WAREHOUSES = {
        "Warehouse-A", "Warehouse-B", "Warehouse-C",
        "Warehouse-D", "Distribution-Center-1"
    };

    /**
     * 构造函数
     *
     * @param totalRecords 总记录数
     */
    public OrderPerformanceDataSource(int totalRecords) {
        this.totalRecords = totalRecords;
        this.startTime = System.currentTimeMillis();
        this.lastReportTime = startTime;
    }

    /**
     * 设置进度回调
     */
    public void setProgressCallback(Consumer<ProgressInfo> callback) {
        this.progressCallback = callback;
    }

    @Override
    public boolean next() throws JRException {
        currentRecord++;

        // 每N条记录报告一次进度
        recordsSinceLastReport++;
        if (recordsSinceLastReport >= REPORT_INTERVAL) {
            reportProgress();
            recordsSinceLastReport = 0;
        }

        return currentRecord < totalRecords;
    }

    @Override
    public Object getFieldValue(JRField field) throws JRException {
        String fieldName = field.getName();

        // 使用记录ID作为随机种子，确保数据可重现
        Random rand = new Random((long) currentRecord * 31);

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

            case "CustomerCode":
                return String.format("CUST%04d", rand.nextInt(1000) + 1);

            case "ProductName":
                return PRODUCT_NAMES[rand.nextInt(PRODUCT_NAMES.length)];

            case "ProductCode":
                return String.format("PROD-%03d", rand.nextInt(500) + 1);

            case "Category":
                return CATEGORIES[rand.nextInt(CATEGORIES.length)];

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

            case "Discount":
                // 0%, 5%, 10%, 15%
                double[] discounts = {0.0, 0.05, 0.10, 0.15};
                return new BigDecimal(discounts[rand.nextInt(discounts.length)])
                    .setScale(2, RoundingMode.HALF_UP);

            case "NetAmount":
                int quantity = rand.nextInt(100) + 1;
                double uPrice = 100 + rand.nextDouble() * 9900;
                double[] discs = {0.0, 0.05, 0.10, 0.15};
                double discount = discs[rand.nextInt(discs.length)];
                double totalAmt = quantity * uPrice;
                double netAmt = totalAmt * (1 - discount);
                return new BigDecimal(netAmt).setScale(2, RoundingMode.HALF_UP);

            case "SalesRep":
                return SALES_REPS[rand.nextInt(SALES_REPS.length)];

            case "Region":
                return REGIONS[rand.nextInt(REGIONS.length)];

            case "Status":
                return STATUSES[rand.nextInt(STATUSES.length)];

            case "Priority":
                return PRIORITIES[rand.nextInt(PRIORITIES.length)];

            case "ShippingMethod":
                return SHIPPING_METHODS[rand.nextInt(SHIPPING_METHODS.length)];

            case "DeliveryDate":
                LocalDate orderDate = LocalDate.of(2024, 1, 1).plusDays(rand.nextInt(365));
                LocalDate deliveryDate = orderDate.plusDays(rand.nextInt(30) + 1);
                return Date.from(deliveryDate.atStartOfDay(ZoneId.systemDefault()).toInstant());

            case "Warehouse":
                return WAREHOUSES[rand.nextInt(WAREHOUSES.length)];

            case "TrackingNumber":
                return String.format("TRACK%012d", rand.nextInt(999999999));

            case "Weight":
                double weight = 0.5 + rand.nextDouble() * 49.5; // 0.5kg - 50kg
                return new BigDecimal(weight).setScale(2, RoundingMode.HALF_UP);

            default:
                return null;
        }
    }

    /**
     * 报告进度
     */
    private void reportProgress() {
        long now = System.currentTimeMillis();
        long elapsed = now - lastReportTime;
        long totalElapsed = now - startTime;

        // 计算速度（记录/秒）
        double speed = REPORT_INTERVAL / (elapsed / 1000.0);

        // 计算百分比
        double percentage = (currentRecord / (double) totalRecords) * 100;

        // 调用回调
        if (progressCallback != null) {
            ProgressInfo progress = new ProgressInfo(
                currentRecord,
                totalRecords,
                speed,
                totalElapsed,
                percentage
            );
            progressCallback.accept(progress);
        }

        // 控制台输出
        System.out.println(String.format(
            "[数据源] 进度: %,d/%,d (%.1f%%) - 速度: %.0f 条/秒 - 已耗时: %.1f秒",
            currentRecord, totalRecords, percentage, speed, totalElapsed / 1000.0
        ));

        lastReportTime = now;
    }

    /**
     * 获取当前记录数
     */
    public int getCurrentRecord() {
        return currentRecord;
    }

    /**
     * 获取总记录数
     */
    public int getTotalRecords() {
        return totalRecords;
    }

    /**
     * 进度信息类
     */
    public static class ProgressInfo {
        private final int currentRecords;
        private final int totalRecords;
        private final double recordsPerSecond;
        private final long elapsedTime;
        private final double percentage;

        public ProgressInfo(int currentRecords, int totalRecords,
                          double recordsPerSecond, long elapsedTime, double percentage) {
            this.currentRecords = currentRecords;
            this.totalRecords = totalRecords;
            this.recordsPerSecond = recordsPerSecond;
            this.elapsedTime = elapsedTime;
            this.percentage = percentage;
        }

        public int getCurrentRecords() {
            return currentRecords;
        }

        public int getTotalRecords() {
            return totalRecords;
        }

        public double getRecordsPerSecond() {
            return recordsPerSecond;
        }

        public long getElapsedTime() {
            return elapsedTime;
        }

        public double getPercentage() {
            return percentage;
        }
    }
}
