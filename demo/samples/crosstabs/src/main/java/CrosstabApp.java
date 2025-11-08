/**
 * CrosstabApp代理类 - 为EnhancedVirtualizedCrosstabViewer提供JRXML兼容性
 * 这个类提供JRXML模板中引用的静态方法
 */
import java.util.Date;
import java.util.Calendar;

public class CrosstabApp {

    // 代理到EnhancedVirtualizedCrosstabViewer的静态方法
    public static final Date truncateToMonth(Date date) {
        return EnhancedVirtualizedCrosstabViewer.truncateToMonth(date);
    }

    public static final Date truncateToYear(Date date) {
        return EnhancedVirtualizedCrosstabViewer.truncateToYear(date);
    }

    public static final Date truncateToQuarter(Date date) {
        return EnhancedVirtualizedCrosstabViewer.truncateToQuarter(date);
    }

    public static final int quarterIndex(Date date) {
        return EnhancedVirtualizedCrosstabViewer.quarterIndex(date);
    }
}