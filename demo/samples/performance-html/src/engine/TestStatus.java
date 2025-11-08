package engine;

/**
 * 测试状态枚举
 */
public enum TestStatus {
    PREPARING("准备中"),
    CREATING_DATASOURCE("创建数据源"),
    LOADING_TEMPLATE("加载模板"),
    FILLING("填充报表"),
    EXPORTING_FIRST_PAGE("导出首页"),
    EXPORTING_FULL("导出完整报表"),
    COMPLETED("完成"),
    FAILED("失败");

    private final String description;

    TestStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return name() + " (" + description + ")";
    }
}
