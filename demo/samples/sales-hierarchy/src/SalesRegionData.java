package net.sf.jasperreports.samples.saleshierarchy;

import java.util.List;

/**
 * 销售区域层次数据模型
 *
 * @author JasperReports Examples
 */
public class SalesRegionData {

    private int level;
    private String regionCode;
    private String regionName;
    private String regionType;
    private String parentRegionCode;
    private double salesAmount;
    private int storeCount;
    private int employeeCount;
    private double targetAmount;
    private double achievementRate;
    private String managerName;
    private String description;

    public SalesRegionData(int level, String regionCode, String regionName, String regionType,
                          String parentRegionCode, double salesAmount, int storeCount,
                          int employeeCount, double targetAmount, String managerName, String description) {
        this.level = level;
        this.regionCode = regionCode;
        this.regionName = regionName;
        this.regionType = regionType;
        this.parentRegionCode = parentRegionCode;
        this.salesAmount = salesAmount;
        this.storeCount = storeCount;
        this.employeeCount = employeeCount;
        this.targetAmount = targetAmount;
        this.managerName = managerName;
        this.description = description;
        this.achievementRate = targetAmount > 0 ? (salesAmount / targetAmount) * 100 : 0;
    }

    // Getters
    public int getLevel() { return level; }
    public String getRegionCode() { return regionCode; }
    public String getRegionName() { return regionName; }
    public String getRegionType() { return regionType; }
    public String getParentRegionCode() { return parentRegionCode; }
    public double getSalesAmount() { return salesAmount; }
    public int getStoreCount() { return storeCount; }
    public int getEmployeeCount() { return employeeCount; }
    public double getTargetAmount() { return targetAmount; }
    public double getAchievementRate() { return achievementRate; }
    public String getManagerName() { return managerName; }
    public String getDescription() { return description; }

    @Override
    public String toString() {
        return String.format("Level %d: %s (%s) - ¥%,.2f", level, regionName, regionCode, salesAmount);
    }
}