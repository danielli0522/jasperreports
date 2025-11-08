package com.example;

import net.sf.jasperreports.engine.JRDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRField;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class PagedDataSource implements JRDataSource {

    private final Function<Integer, List<?>> dataProvider;
    private final int pageSize;

    private int currentPage = 0;
    private List<?> currentPageData;
    private int currentIndexInPage = -1;

    public PagedDataSource(Function<Integer, List<?>> dataProvider, int pageSize) {
        this.dataProvider = dataProvider;
        this.pageSize = pageSize;
    }

    @Override
    public boolean next() throws JRException {
        if (currentPageData == null || currentIndexInPage >= currentPageData.size() - 1) {
            // Fetch the next page
            currentPage++;
            currentPageData = dataProvider.apply(currentPage);
            currentIndexInPage = -1;
        }

        if (currentPageData != null && !currentPageData.isEmpty()) {
            currentIndexInPage++;
            return true;
        }

        return false;
    }

    @Override
    public Object getFieldValue(JRField jrField) throws JRException {
        Object currentBean = currentPageData.get(currentIndexInPage);
        // This is a simplified example. A real implementation would use reflection
        // or a map to get the field value from the currentBean.
        // For this example, we'll assume the bean has a "getValue" method.
        try {
            return currentBean.getClass().getMethod("getValue").invoke(currentBean);
        } catch (Exception e) {
            throw new JRException(e);
        }
    }
}