/**
 * 树状报表数据模型类
 * 用于表示层次结构的数据节点
 */
public class TreeReportData {

    private Integer level;          // 层次级别 (1, 2, 3, 4)
    private String nodeName;        // 节点名称
    private String nodeType;        // 节点类型 (区域/城市/门店/销售员)
    private Double salesAmount;     // 销售额
    private Integer orderCount;     // 订单数量
    private String manager;         // 负责人

    public TreeReportData() {
    }

    public TreeReportData(Integer level, String nodeName, String nodeType,
                         Double salesAmount, Integer orderCount, String manager) {
        this.level = level;
        this.nodeName = nodeName;
        this.nodeType = nodeType;
        this.salesAmount = salesAmount;
        this.orderCount = orderCount;
        this.manager = manager;
    }

    // Getters and Setters
    public Integer getLevel() {
        return level;
    }

    public void setLevel(Integer level) {
        this.level = level;
    }

    public String getNodeName() {
        return nodeName;
    }

    public void setNodeName(String nodeName) {
        this.nodeName = nodeName;
    }

    public String getNodeType() {
        return nodeType;
    }

    public void setNodeType(String nodeType) {
        this.nodeType = nodeType;
    }

    public Double getSalesAmount() {
        return salesAmount;
    }

    public void setSalesAmount(Double salesAmount) {
        this.salesAmount = salesAmount;
    }

    public Integer getOrderCount() {
        return orderCount;
    }

    public void setOrderCount(Integer orderCount) {
        this.orderCount = orderCount;
    }

    public String getManager() {
        return manager;
    }

    public void setManager(String manager) {
        this.manager = manager;
    }

    @Override
    public String toString() {
        return "TreeReportData{" +
                "level=" + level +
                ", nodeName='" + nodeName + '\'' +
                ", nodeType='" + nodeType + '\'' +
                ", salesAmount=" + salesAmount +
                ", orderCount=" + orderCount +
                ", manager='" + manager + '\'' +
                '}';
    }
}
