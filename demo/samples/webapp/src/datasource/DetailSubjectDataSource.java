package datasource;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;

import java.util.*;

/**
 * 明细科目名称报表的数据源
 * 模拟科目管理系统的数据
 */
public class DetailSubjectDataSource implements JRDataSource {

    private final List<Map<String, Object>> data;
    private int currentRecord = -1;

    public DetailSubjectDataSource() {
        this.data = createSampleData();
    }

    public DetailSubjectDataSource(int recordCount) {
        this.data = createSampleData(recordCount);
    }

    @Override
    public boolean next() throws JRException {
        currentRecord++;
        return currentRecord < data.size();
    }

    @Override
    public Object getFieldValue(JRField field) throws JRException {
        String fieldName = field.getName();
        Map<String, Object> currentData = data.get(currentRecord);
        return currentData.get(fieldName);
    }

    /**
     * 创建模拟的科目数据
     */
    private List<Map<String, Object>> createSampleData() {
        return createSampleData(50); // 默认创建50条记录
    }

    /**
     * 创建指定数量的模拟科目数据
     */
    private List<Map<String, Object>> createSampleData(int count) {
        List<Map<String, Object>> result = new ArrayList<>();

        String[] subjectNames = {
            "土地成本", "前期工程费", "建安工程费", "基础设施费", "配套设施费",
            "开发间接费", "营销费用", "管理费用", "财务费用", "税金",
            "其他费用", "不可预见费", "设计费", "监理费", "勘察费"
        };

        String[] categoryNames = {
            "成本类科目", "费用类科目", "资产类科目", "损益类科目"
        };

        String[] majorCategories = {
            "开发成本", "期间费用", "固定资产", "无形资产"
        };

        Random random = new Random();

        for (int i = 0; i < count; i++) {
            Map<String, Object> record = new HashMap<>();

            // 基础字段
            record.put("科目名称", subjectNames[i % subjectNames.length] + (i >= subjectNames.length ? "_" + (i / subjectNames.length + 1) : ""));
            record.put("科目类别名称", categoryNames[i % categoryNames.length]);
            record.put("科目说明", "科目编号" + String.format("%03d", i + 1) + "的详细说明");
            record.put("科目短编码", "SUB" + String.format("%03d", i + 1));
            record.put("科目编码", "SUBJECT." + String.format("%04d", i + 1001));

            // 层级信息
            record.put("层级编码", String.valueOf(i / 10 + 1) + "." + String.valueOf(i % 10 + 1));
            record.put("父级节点", i >= 10 ? "SUBJECT." + String.format("%04d", 1000 + i / 10) : null);
            record.put("科目级数", i >= 10 ? 2 : 1);
            record.put("是否为末级科目", i < 40 ? "是" : "否");

            // 管控分类
            record.put("集团管控科目", i < 20 ? "是" : "否");
            record.put("成本管控科目", i % 3 == 0 ? "是" : "否");
            record.put("按业态管理", i % 2 == 0 ? "是" : "否");
            record.put("是否启用", i < 45 ? "是" : "否");

            // 大类信息
            record.put("科目大类", majorCategories[i % majorCategories.length]);
            record.put("科目类别枚举", String.valueOf(i % 4 + 1));

            // 分摊模式
            record.put("分摊模式", i % 3 == 0 ? "按面积分摊" : i % 3 == 1 ? "按户数分摊" : "按价值分摊");
            record.put("分摊模式枚举", String.valueOf(i % 3 + 1));

            // 基础值
            record.put("测算基础值", Math.round(random.nextDouble() * 100000 * 100) / 100.0);
            record.put("测算基础", i % 2 == 0 ? "建筑面积" : "土地面积");
            record.put("测算单位", i % 2 == 0 ? "平方米" : "亩");

            // GUID字段 (模拟数据库中的实际ID)
            record.put("项目分期GUID", generateGUID(1, i + 1));
            record.put("所属标准科目GUID", generateGUID(2, i + 1));
            record.put("所属科目模板库GUID", generateGUID(3, i + 1));
            record.put("项目科目id", "PROJ_" + String.format("%06d", i + 1));
            record.put("主键", "PK_" + String.format("%08d", i + 1));

            // 时间戳
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, -random.nextInt(30));
            record.put("ETL更新时间", new java.sql.Timestamp(cal.getTimeInMillis()));
            cal.add(Calendar.HOUR, -random.nextInt(24));
            record.put("时间戳", new java.sql.Timestamp(cal.getTimeInMillis()));

            result.add(record);
        }

        return result;
    }

    /**
     * 生成模拟的GUID
     */
    private String generateGUID(int prefix, int suffix) {
        return String.format("3a1c1f89-84%02x-6d1b-b728-%08x", prefix, suffix * 10000000L + suffix);
    }

    /**
     * 获取数据源的另一种方式 - 静态方法
     */
    public static JRDataSource createDataSource() {
        return new DetailSubjectDataSource();
    }

    /**
     * 创建指定大小的数据源
     */
    public static JRDataSource createDataSource(int recordCount) {
        return new DetailSubjectDataSource(recordCount);
    }

    /**
     * 获取数据总量
     */
    public int getRecordCount() {
        return data.size();
    }

    /**
     * 重置到开始位置
     */
    public void reset() {
        currentRecord = -1;
    }
}