import java.util.Date;
import java.util.Calendar;

/**
 * 年份-季度交叉报表数据模型
 * 支持年份作为主列，季度作为子列的两层表头结构
 */
public class YearQuarterData
{
	private String productCategory;
	private String productName;
	private Date orderDate;
	private Double salesAmount;
	private Integer quantity;

	public YearQuarterData(String productCategory, String productName, Date orderDate, Double salesAmount, Integer quantity)
	{
		this.productCategory = productCategory;
		this.productName = productName;
		this.orderDate = orderDate;
		this.salesAmount = salesAmount;
		this.quantity = quantity;
	}

	// Getters
	public String getProductCategory() { return productCategory; }
	public String getProductName() { return productName; }
	public Date getOrderDate() { return orderDate; }
	public Double getSalesAmount() { return salesAmount; }
	public Integer getQuantity() { return quantity; }

	// Setters
	public void setProductCategory(String productCategory) { this.productCategory = productCategory; }
	public void setProductName(String productName) { this.productName = productName; }
	public void setOrderDate(Date orderDate) { this.orderDate = orderDate; }
	public void setSalesAmount(Double salesAmount) { this.salesAmount = salesAmount; }
	public void setQuantity(Integer quantity) { this.quantity = quantity; }

	/**
	 * 获取年份（用于列分组）
	 */
	public int getYear()
	{
		if (orderDate == null) return 0;
		Calendar cal = Calendar.getInstance();
		cal.setTime(orderDate);
		return cal.get(Calendar.YEAR);
	}

	/**
	 * 获取季度（1-4，用于子列分组）
	 */
	public int getQuarter()
	{
		if (orderDate == null) return 0;
		Calendar cal = Calendar.getInstance();
		cal.setTime(orderDate);
		int month = cal.get(Calendar.MONTH);
		return (month / 3) + 1; // Calendar月份是0-11，所以需要+1
	}

	/**
	 * 获取季度名称（Q1-Q4）
	 */
	public String getQuarterName()
	{
		return "Q" + getQuarter();
	}

	/**
	 * 获取年份季度组合标识（用于调试）
	 */
	public String getYearQuarter()
	{
		return getYear() + "-" + getQuarterName();
	}

	@Override
	public String toString()
	{
		return String.format("YearQuarterData{category='%s', product='%s', date=%s, amount=%.2f, qty=%d, %s}",
			productCategory, productName, orderDate, salesAmount, quantity, getYearQuarter());
	}
}