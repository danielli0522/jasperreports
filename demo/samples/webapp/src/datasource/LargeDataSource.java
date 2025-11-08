/*
 * JasperReports - Free Java Reporting Library.
 * Copyright (C) 2001 - 2025 Cloud Software Group, Inc. All rights reserved.
 * http://www.jaspersoft.com
 */
package datasource;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;

/**
 * A simple synthetic data source that generates a configurable number of
 * detail rows without holding them all in memory.
 */
public class LargeDataSource implements JRDataSource {

    private final int size;
    private int index = -1;

    private static final String[] CITIES = new String[]{
        "Berne", "Boston", "Chicago", "Dallas", "Lyon",
        "New York", "Oslo", "Paris", "San Francisco", "Tokyo",
        "Beijing", "Shanghai", "Shenzhen", "Guangzhou", "Nanjing"
    };

    public LargeDataSource(int size) {
        this.size = Math.max(0, size);
    }

    @Override
    public boolean next() throws JRException {
        index++;
        return index < size;
    }

    @Override
    public Object getFieldValue(JRField field) throws JRException {
        String name = field.getName();
        int id = index + 1;

        switch (name) {
            case "Id":
                return Integer.valueOf(id);
            case "Name":
                return "Name " + id;
            case "Street":
                return (id % 2 == 0 ? "Avenue " : "Street ") + id;
            case "City":
                return CITIES[id % CITIES.length];
            default:
                return null;
        }
    }
}