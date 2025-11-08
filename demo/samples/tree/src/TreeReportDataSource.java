import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;
import net.sf.jasperreports.engine.JRRewindableDataSource;

import java.util.ArrayList;
import java.util.List;

/**
 * 树状报表数据源生成器
 * 生成层次结构的示例数据
 */
public class TreeReportDataSource implements JRRewindableDataSource {

    private List<TreeReportData> dataList;
    private int index = -1;

    public TreeReportDataSource() {
        this.dataList = createSampleData();
    }

    /**
     * 创建示例层次数据
     * 层次结构:
     * 中国区 (Level 1)
     *   ├─ 华东区 (Level 2)
     *   │   ├─ 上海 (Level 3)
     *   │   │   ├─ 浦东店 (Level 4)
     *   │   │   └─ 徐汇店 (Level 4)
     *   │   └─ 杭州 (Level 3)
     *   │       └─ 西湖店 (Level 4)
     *   └─ 华北区 (Level 2)
     *       └─ 北京 (Level 3)
     *           ├─ 朝阳店 (Level 4)
     *           └─ 海淀店 (Level 4)
     */
    private List<TreeReportData> createSampleData() {
        List<TreeReportData> data = new ArrayList<>();

        // Level 1: 中国区
        data.add(new TreeReportData(1, "中国区", "大区", 5280000.0, 2100, "王总"));

        // Level 2: 华东区
        data.add(new TreeReportData(2, "华东区", "地区", 3180000.0, 1260, "李经理"));

        // Level 3: 上海
        data.add(new TreeReportData(3, "上海", "城市", 2100000.0, 840, "张主管"));

        // Level 4: 上海门店
        data.add(new TreeReportData(4, "浦东店", "门店", 1200000.0, 480, "陈店长"));
        data.add(new TreeReportData(4, "徐汇店", "门店", 900000.0, 360, "刘店长"));

        // Level 3: 杭州
        data.add(new TreeReportData(3, "杭州", "城市", 1080000.0, 420, "赵主管"));

        // Level 4: 杭州门店
        data.add(new TreeReportData(4, "西湖店", "门店", 1080000.0, 420, "孙店长"));

        // Level 2: 华北区
        data.add(new TreeReportData(2, "华北区", "地区", 2100000.0, 840, "钱经理"));

        // Level 3: 北京
        data.add(new TreeReportData(3, "北京", "城市", 2100000.0, 840, "周主管"));

        // Level 4: 北京门店
        data.add(new TreeReportData(4, "朝阳店", "门店", 1320000.0, 528, "吴店长"));
        data.add(new TreeReportData(4, "海淀店", "门店", 780000.0, 312, "郑店长"));

        return data;
    }

    @Override
    public boolean next() throws JRException {
        index++;
        return (index < dataList.size());
    }

    @Override
    public Object getFieldValue(JRField jrField) throws JRException {
        Object value = null;
        String fieldName = jrField.getName();

        if (index >= 0 && index < dataList.size()) {
            TreeReportData data = dataList.get(index);

            switch (fieldName) {
                case "level":
                    value = data.getLevel();
                    break;
                case "nodeName":
                    value = data.getNodeName();
                    break;
                case "nodeType":
                    value = data.getNodeType();
                    break;
                case "salesAmount":
                    value = data.getSalesAmount();
                    break;
                case "orderCount":
                    value = data.getOrderCount();
                    break;
                case "manager":
                    value = data.getManager();
                    break;
            }
        }

        return value;
    }

    @Override
    public void moveFirst() throws JRException {
        this.index = -1;
    }

    /**
     * 获取数据列表（用于其他用途）
     */
    public List<TreeReportData> getDataList() {
        return dataList;
    }
}
