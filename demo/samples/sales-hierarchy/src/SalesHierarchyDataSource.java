package net.sf.jasperreports.samples.saleshierarchy;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;

import java.util.ArrayList;
import java.util.List;

/**
 * 销售区域层次数据源
 *
 * @author JasperReports Examples
 */
public class SalesHierarchyDataSource implements JRDataSource {

    private List<SalesRegionData> data;
    private int currentIndex = -1;

    public SalesHierarchyDataSource() {
        this.data = createSampleData();
    }

    public SalesHierarchyDataSource(List<SalesRegionData> data) {
        this.data = data;
    }

    @Override
    public boolean next() throws JRException {
        return ++currentIndex < data.size();
    }

    @Override
    public Object getFieldValue(JRField field) throws JRException {
        SalesRegionData region = data.get(currentIndex);
        switch (field.getName()) {
            case "level":
                return region.getLevel();
            case "regionCode":
                return region.getRegionCode();
            case "regionName":
                return region.getRegionName();
            case "regionType":
                return region.getRegionType();
            case "parentRegionCode":
                return region.getParentRegionCode();
            case "salesAmount":
                return region.getSalesAmount();
            case "storeCount":
                return region.getStoreCount();
            case "employeeCount":
                return region.getEmployeeCount();
            case "targetAmount":
                return region.getTargetAmount();
            case "achievementRate":
                return region.getAchievementRate();
            case "managerName":
                return region.getManagerName();
            case "description":
                return region.getDescription();
            default:
                return null;
        }
    }

    /**
     * 创建示例销售区域层次数据
     */
    private List<SalesRegionData> createSampleData() {
        List<SalesRegionData> data = new ArrayList<>();

        // Level 1: 大区
        data.add(new SalesRegionData(
            1, "CN-01", "华东大区", "大区", null,
            856000000.0, 245, 1250, 800000000.0, "张建国", "华东区域总负责人"
        ));
        data.add(new SalesRegionData(
            1, "CN-02", "华北大区", "大区", null,
            642000000.0, 189, 980, 650000000.0, "李明华", "华北区域总负责人"
        ));
        data.add(new SalesRegionData(
            1, "CN-03", "华南大区", "大区", null,
            528000000.0, 156, 820, 550000000.0, "王志强", "华南区域总负责人"
        ));
        data.add(new SalesRegionData(
            1, "CN-04", "西南大区", "大区", null,
            315000000.0, 98, 520, 300000000.0, "陈晓红", "西南区域总负责人"
        ));

        // Level 2: 省份 - 华东大区下属
        data.add(new SalesRegionData(
            2, "CN-01-01", "江苏省", "省份", "CN-01",
            320000000.0, 85, 450, 300000000.0, "刘伟", "江苏省区域经理"
        ));
        data.add(new SalesRegionData(
            2, "CN-01-02", "浙江省", "省份", "CN-01",
            285000000.0, 78, 380, 280000000.0, "赵敏", "浙江省区域经理"
        ));
        data.add(new SalesRegionData(
            2, "CN-01-03", "上海市", "直辖市", "CN-01",
            251000000.0, 82, 420, 220000000.0, "孙杨", "上海市区域经理"
        ));

        // Level 2: 省份 - 华北大区下属
        data.add(new SalesRegionData(
            2, "CN-02-01", "北京市", "直辖市", "CN-02",
            325000000.0, 92, 480, 310000000.0, "周涛", "北京市区域经理"
        ));
        data.add(new SalesRegionData(
            2, "CN-02-02", "河北省", "省份", "CN-02",
            178000000.0, 52, 280, 180000000.0, "吴婷", "河北省区域经理"
        ));
        data.add(new SalesRegionData(
            2, "CN-02-03", "天津市", "直辖市", "CN-02",
            139000000.0, 45, 220, 160000000.0, "徐峰", "天津市区域经理"
        ));

        // Level 2: 省份 - 华南大区下属
        data.add(new SalesRegionData(
            2, "CN-03-01", "广东省", "省份", "CN-03",
            268000000.0, 72, 360, 250000000.0, "黄丽", "广东省区域经理"
        ));
        data.add(new SalesRegionData(
            2, "CN-03-02", "福建省", "省份", "CN-03",
            142000000.0, 48, 240, 150000000.0, "林强", "福建省区域经理"
        ));
        data.add(new SalesRegionData(
            2, "CN-03-03", "海南省", "省份", "CN-03",
            118000000.0, 36, 220, 150000000.0, "郑美", "海南省区域经理"
        ));

        // Level 2: 省份 - 西南大区下属
        data.add(new SalesRegionData(
            2, "CN-04-01", "四川省", "省份", "CN-04",
            135000000.0, 42, 210, 130000000.0, "马超", "四川省区域经理"
        ));
        data.add(new SalesRegionData(
            2, "CN-04-02", "云南省", "省份", "CN-04",
            95000000.0, 28, 150, 90000000.0, "杨雪", "云南省区域经理"
        ));
        data.add(new SalesRegionData(
            2, "CN-04-03", "重庆市", "直辖市", "CN-04",
            85000000.0, 28, 160, 80000000.0, "罗杰", "重庆市区域经理"
        ));

        // Level 3: 城市 - 江苏省下属
        data.add(new SalesRegionData(
            3, "CN-01-01-01", "南京市", "城市", "CN-01-01",
            125000000.0, 32, 180, 120000000.0, "王涛", "南京市城市经理"
        ));
        data.add(new SalesRegionData(
            3, "CN-01-01-02", "苏州市", "城市", "CN-01-01",
            98000000.0, 25, 140, 90000000.0, "李娜", "苏州市城市经理"
        ));
        data.add(new SalesRegionData(
            3, "CN-01-01-03", "无锡市", "城市", "CN-01-01",
            67000000.0, 18, 90, 70000000.0, "张伟", "无锡市城市经理"
        ));
        data.add(new SalesRegionData(
            3, "CN-01-01-04", "常州市", "城市", "CN-01-01",
            30000000.0, 10, 40, 20000000.0, "刘洋", "常州市城市经理"
        ));

        // Level 3: 城市 - 浙江省下属
        data.add(new SalesRegionData(
            3, "CN-01-02-01", "杭州市", "城市", "CN-01-02",
            132000000.0, 35, 160, 130000000.0, "陈静", "杭州市城市经理"
        ));
        data.add(new SalesRegionData(
            3, "CN-01-02-02", "宁波市", "城市", "CN-01-02",
            85000000.0, 22, 110, 90000000.0, "赵磊", "宁波市城市经理"
        ));
        data.add(new SalesRegionData(
            3, "CN-01-02-03", "温州市", "城市", "CN-01-02",
            68000000.0, 21, 110, 60000000.0, "孙丽", "温州市城市经理"
        ));

        // Level 3: 城市 - 北京市下属
        data.add(new SalesRegionData(
            3, "CN-02-01-01", "朝阳区", "区", "CN-02-01",
            85000000.0, 25, 130, 80000000.0, "周强", "朝阳区区域经理"
        ));
        data.add(new SalesRegionData(
            3, "CN-02-01-02", "海淀区", "区", "CN-02-01",
            92000000.0, 28, 140, 90000000.0, "吴敏", "海淀区区域经理"
        ));
        data.add(new SalesRegionData(
            3, "CN-02-01-03", "东城区", "区", "CN-02-01",
            48000000.0, 15, 75, 50000000.0, "徐涛", "东城区区域经理"
        ));
        data.add(new SalesRegionData(
            3, "CN-02-01-04", "西城区", "区", "CN-02-01",
            51000000.0, 16, 85, 50000000.0, "林芳", "西城区区域经理"
        ));
        data.add(new SalesRegionData(
            3, "CN-02-01-05", "丰台区", "区", "CN-02-01",
            49000000.0, 8, 50, 40000000.0, "黄华", "丰台区区域经理"
        ));

        // Level 4: 门店 - 朝阳区下属
        data.add(new SalesRegionData(
            4, "CN-02-01-01-01", "朝阳大悦城店", "门店", "CN-02-01-01",
            25000000.0, 1, 25, 22000000.0, "马丽", "店长"
        ));
        data.add(new SalesRegionData(
            4, "CN-02-01-01-02", "朝阳SKP店", "门店", "CN-02-01-01",
            32000000.0, 1, 35, 30000000.0, "杨军", "店长"
        ));
        data.add(new SalesRegionData(
            4, "CN-02-01-01-03", "朝阳三里屯店", "门店", "CN-02-01-01",
            28000000.0, 1, 30, 28000000.0, "罗婷", "店长"
        ));

        // Level 4: 门店 - 海淀区下属
        data.add(new SalesRegionData(
            4, "CN-02-01-02-01", "海淀中关村店", "门店", "CN-02-01-02",
            31000000.0, 1, 32, 30000000.0, "黄强", "店长"
        ));
        data.add(new SalesRegionData(
            4, "CN-02-01-02-02", "海淀五道口店", "门店", "CN-02-01-02",
            28000000.0, 1, 28, 30000000.0, "郑丽", "店长"
        ));
        data.add(new SalesRegionData(
            4, "CN-02-01-02-03", "海淀西单店", "门店", "CN-02-01-02",
            33000000.0, 1, 38, 30000000.0, "王芳", "店长"
        ));

        // Level 4: 门店 - 杭州市下属
        data.add(new SalesRegionData(
            4, "CN-01-02-01-01", "杭州西湖店", "门店", "CN-01-02-01",
            38000000.0, 1, 40, 35000000.0, "张敏", "店长"
        ));
        data.add(new SalesRegionData(
            4, "CN-01-02-01-02", "杭州滨江店", "门店", "CN-01-02-01",
            35000000.0, 1, 36, 35000000.0, "李华", "店长"
        ));
        data.add(new SalesRegionData(
            4, "CN-01-02-01-03", "杭州萧山店", "门店", "CN-01-02-01",
            29000000.0, 1, 32, 30000000.0, "王强", "店长"
        ));
        data.add(new SalesRegionData(
            4, "CN-01-02-01-04", "杭州余杭店", "门店", "CN-01-02-01",
            30000000.0, 1, 32, 30000000.0, "刘丽", "店长"
        ));

        return data;
    }

    /**
     * 获取数据统计信息
     */
    public String getStatistics() {
        int totalRegions = data.size();
        double totalSales = data.stream().mapToDouble(SalesRegionData::getSalesAmount).sum();
        int totalStores = data.stream().mapToInt(SalesRegionData::getStoreCount).sum();
        int totalEmployees = data.stream().mapToInt(SalesRegionData::getEmployeeCount).sum();

        return String.format(
            "总区域数: %d, 总销售额: ¥%,.2f, 总门店数: %d, 总员工数: %d",
            totalRegions, totalSales, totalStores, totalEmployees
        );
    }
}