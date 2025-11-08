/*
 * JasperReports - Crosstab date helpers used in expressions.
 * This class is intentionally in the default package to match
 * the expressions used in ShipmentsReport.jrxml (CrosstabApp.*).
 */
import java.util.Calendar;
import java.util.Date;

public class CrosstabApp {

    /** Truncate date to the first day of the year. */
    public static Date truncateToYear(Date d) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(d);
        cal.set(Calendar.MONTH, Calendar.JANUARY);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    /** Truncate date to the first day of the quarter. */
    public static Date truncateToQuarter(Date d) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(d);
        int month = cal.get(Calendar.MONTH); // 0..11
        int qStart = month / 3 * 3; // 0,3,6,9
        cal.set(Calendar.MONTH, qStart);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    /** Truncate date to the first day of the month. */
    public static Date truncateToMonth(Date d) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(d);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    /** Quarter index: 1..4 for the given date. */
    public static int quarterIndex(Date d) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(d);
        int month = cal.get(Calendar.MONTH); // 0..11
        return (month / 3) + 1; // 1..4
    }
}