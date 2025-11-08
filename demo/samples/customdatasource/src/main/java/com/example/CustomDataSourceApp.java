package com.example;

import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CustomDataSourceApp {

    public static void main(String[] args) {
        try {
            // 1. Create a simple report template
            JasperDesign jasperDesign = JRXmlLoader.load("reports/CustomDataSourceReport.jrxml");
            JasperReport jasperReport = JasperCompileManager.compileReport(jasperDesign);

            // 2. Create a PagedDataSource instance
            PagedDataSource dataSource = new PagedDataSource(page -> {
                // In a real application, you would fetch data from a database or other source here.
                // For this example, we'll just generate some dummy data.
                List<MyBean> data = new ArrayList<>();
                if (page <= 5) { // Simulate 5 pages of data
                    for (int i = 0; i < 10; i++) {
                        data.add(new MyBean("Value " + ((page - 1) * 10 + i)));
                    }
                }
                return data;
            }, 10);

            // 3. Fill the report
            Map<String, Object> parameters = new HashMap<>();
            JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, parameters, dataSource);

            // 4. Export the report to a PDF file
            JasperExportManager.exportReportToPdfFile(jasperPrint, "CustomDataSourceReport.pdf");

            System.out.println("Report generated successfully!");

        } catch (JRException e) {
            e.printStackTrace();
        }
    }
}