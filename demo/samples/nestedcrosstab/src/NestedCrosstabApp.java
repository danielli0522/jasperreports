/*
 * JasperReports - Free Java Reporting Library.
 * Copyright (C) 2001 - 2025 Cloud Software Group, Inc. All rights reserved.
 * http://www.jaspersoft.com
 *
 * Unless you have purchased a commercial license agreement from Jaspersoft,
 * the following license terms apply:
 *
 * This program is part of JasperReports.
 *
 * JasperReports is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * JasperReports is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with JasperReports. If not, see <http://www.gnu.org/licenses/>.
 */
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import net.sf.jasperreports.engine.data.JRCsvDataSource;
import net.sf.jasperreports.engine.util.AbstractSampleApp;

/**
 * 嵌套列头交叉报表示例应用
 * 演示如何创建具有两级列头的交叉报表：
 * - 一级列：年度（动态生成）
 * - 二级列：收入/支出（静态列）
 *
 * @author JasperReports Team
 */
public class NestedCrosstabApp extends AbstractSampleApp {

    /**
     * 财务数据 JavaBean
     */
    public static class FinancialData {
        private String category;
        private Integer year;
        private String metricType;
        private Double value;

        public FinancialData(String category, Integer year, String metricType, Double value) {
            this.category = category;
            this.year = year;
            this.metricType = metricType;
            this.value = value;
        }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public Integer getYear() { return year; }
        public void setYear(Integer year) { this.year = year; }
        public String getMetricType() { return metricType; }
        public void setMetricType(String metricType) { this.metricType = metricType; }
        public Double getValue() { return value; }
        public void setValue(Double value) { this.value = value; }
    }

    /**
     * 主程序入口
     */
    public static void main(String[] args) {
        main(new NestedCrosstabApp(), args);
    }

    @Override
    public void test() throws JRException {
        compile();
        fill();
        pdf();
        html();

        System.out.println("\n========================================");
        System.out.println("嵌套交叉报表示例运行成功！");
        System.out.println("========================================");
        System.out.println("生成的文件位置：");
        System.out.println("  - PDF:  build/reports/YearRevenueExpenseReport.pdf");
        System.out.println("  - HTML: build/reports/YearRevenueExpenseReport.html");
        System.out.println("========================================\n");
    }

    /**
     * 编译 JRXML 报表文件
     */
    public void compile() throws JRException {
        File reportsDir = new File("reports");
        File buildDir = new File("build/reports");

        if (!buildDir.exists()) {
            buildDir.mkdirs();
        }

        File jrxmlFile = new File(reportsDir, "YearRevenueExpenseReport.jrxml");
        File jasperFile = new File(buildDir, "YearRevenueExpenseReport.jasper");

        if (!jrxmlFile.exists()) {
            System.err.println("错误：找不到报表文件 " + jrxmlFile.getAbsolutePath());
            return;
        }

        System.out.println("正在编译报表: " + jrxmlFile.getName() + " ...");
        long start = System.currentTimeMillis();

        JasperCompileManager.compileReportToFile(
            jrxmlFile.getAbsolutePath(),
            jasperFile.getAbsolutePath()
        );

        System.out.println("编译完成！耗时: " + (System.currentTimeMillis() - start) + " ms");
    }

    /**
     * 填充报表数据
     */
    public void fill() throws JRException {
        System.out.println("\n正在填充报表数据...");
        long start = System.currentTimeMillis();

        try {
            // 创建 CSV 数据源
            File csvFile = new File("data/financial_data.csv");
            if (!csvFile.exists()) {
                System.err.println("错误：找不到数据文件 " + csvFile.getAbsolutePath());
                return;
            }

            // 从 CSV 读取数据到内存中
            List<FinancialData> dataList = new ArrayList<>();
            BufferedReader reader = new BufferedReader(new FileReader(csvFile));

            // 跳过表头行
            String headerLine = reader.readLine();

            // 逐行读取数据
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(",");
                if (fields.length >= 4) {
                    String category = fields[0];
                    Integer year = Integer.parseInt(fields[1]);
                    String metricType = fields[2];
                    Double value = Double.parseDouble(fields[3]);

                    dataList.add(new FinancialData(category, year, metricType, value));
                }
            }
            reader.close();

            System.out.println("已从CSV加载 " + dataList.size() + " 条数据记录");

            // 创建"大额收入（静态）"列 - 只显示收入大于100,000的数据
            List<FinancialData> largeRevenueData = new ArrayList<>();
            for (FinancialData data : dataList) {
                if ("收入".equals(data.getMetricType()) && data.getValue() > 100000) {
                    largeRevenueData.add(new FinancialData(
                        data.getCategory(),
                        data.getYear(),
                        "大额收入（静态）",  // 新的列名
                        data.getValue()  // 大额收入的值
                    ));
                }
            }
            dataList.addAll(largeRevenueData);

            System.out.println("已添加 " + largeRevenueData.size() + " 条大额收入数据（收入 > 100,000）");
            System.out.println("总计 " + dataList.size() + " 条数据记录");

            // 使用 Bean Collection 数据源
            JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(dataList);

            // 可选：设置报表参数
            Map<String, Object> parameters = new HashMap<>();
            parameters.put("ReportTitle", "年度收入支出交叉报表");

            // 填充报表
            JasperFillManager.fillReportToFile(
                "build/reports/YearRevenueExpenseReport.jasper",
                "build/reports/YearRevenueExpenseReport.jrprint",
                parameters,
                dataSource
            );

            System.out.println("数据填充完成！耗时: " + (System.currentTimeMillis() - start) + " ms");

        } catch (Exception e) {
            System.err.println("填充报表时发生错误：" + e.getMessage());
            e.printStackTrace();
            throw new JRException(e);
        }
    }

    /**
     * 导出为 PDF 格式
     */
    public void pdf() throws JRException {
        System.out.println("\n正在导出 PDF...");
        long start = System.currentTimeMillis();

        JasperExportManager.exportReportToPdfFile(
            "build/reports/YearRevenueExpenseReport.jrprint",
            "build/reports/YearRevenueExpenseReport.pdf"
        );

        System.out.println("PDF 导出完成！耗时: " + (System.currentTimeMillis() - start) + " ms");
    }

    /**
     * 导出为 HTML 格式
     */
    public void html() throws JRException {
        System.out.println("\n正在导出 HTML...");
        long start = System.currentTimeMillis();

        JasperExportManager.exportReportToHtmlFile(
            "build/reports/YearRevenueExpenseReport.jrprint"
        );

        System.out.println("HTML 导出完成！耗时: " + (System.currentTimeMillis() - start) + " ms");
    }
}
