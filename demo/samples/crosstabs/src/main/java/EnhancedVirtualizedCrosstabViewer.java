import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.swing.JRViewer;
import net.sf.jasperreports.engine.fill.JRSwapFileVirtualizer;
import net.sf.jasperreports.engine.JRVirtualizer;
import net.sf.jasperreports.engine.util.JRSwapFile;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Collections;
import java.util.concurrent.*;
import java.sql.Timestamp;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import java.util.Collection;
import java.util.Date;
import java.util.Calendar;

/**
 * Enhanced Virtualized Crosstab Viewer - with Reload Button and Accurate Page Count
 */
public class EnhancedVirtualizedCrosstabViewer {

    private static final int INITIAL_COUNTRY_COUNT = 10; // Increased for initial display
    private static int TOTAL_COUNTRY_COUNT = 100; // Target 5000 countries
    private static int BATCH_SIZE = 20; // Increased for efficiency

    public static void main(String[] args) throws Exception {
        if (args.length > 0) {
            try {
                TOTAL_COUNTRY_COUNT = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid TOTAL_COUNTRY_COUNT argument, using default: " + TOTAL_COUNTRY_COUNT);
            }
        }
        if (args.length > 1) {
            try {
                BATCH_SIZE = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid BATCH_SIZE argument, using default: " + BATCH_SIZE);
            }
        }

        File jrxml = new File("reports/ShipmentsReport.jrxml");
        if (!jrxml.exists()) {
            System.err.println("JRXML not found: " + jrxml.getAbsolutePath());
            return;
        }

        JasperDesign design = JRXmlLoader.load(jrxml);
        JasperReport report = JasperCompileManager.compileReport(design);

        EnhancedVirtualizedViewerFrame viewer = new EnhancedVirtualizedViewerFrame(report, TOTAL_COUNTRY_COUNT, BATCH_SIZE);
        viewer.setVisible(true);

        System.out.println("=== Enhanced Virtualized Report Viewer Started ===");
        System.out.println("Features: Fast initial display + background batch loading + reload button");
        System.out.println("Initial display: " + INITIAL_COUNTRY_COUNT + " countries");
        System.out.println("Target data: " + TOTAL_COUNTRY_COUNT + " countries");
    }

    /**
     * Enhanced virtualized viewer frame
     */
    static class EnhancedVirtualizedViewerFrame extends JFrame {
        private final JasperReport report;
        private final int totalCountryCount;
        private final int batchSize;
        private JRViewer viewer;
        private JasperPrint currentPrint;
        private final Map<String, JRMapCollectionDataSource> subDataSources = Collections.synchronizedMap(new HashMap<>());
        private final List<Map<String,?>> countries = Collections.synchronizedList(new ArrayList<>());
        // Data snapshot to avoid concurrent access issues
        private volatile Collection<Map<String,?>> dataSnapshot = new ArrayList<>();
        private int totalRecords = 0;
        private JLabel statusLabel;
        private JLabel pageInfoLabel;
        private JLabel performanceLabel;
        private JButton reloadButton;
        private JButton virtualReloadButton; // New virtualized reload button
        private JButton clearVirtualizationButton; // New clear virtualization disk space button

        // Data generation progress UI components
        private JLabel dataGenerationStatusLabel;
        private JLabel recordsGeneratedLabel;
        private JButton stopGenerationButton;
        private JProgressBar dataGenerationProgressBar;
        private volatile boolean isGeneratingData = false;
        private volatile boolean shouldStopGeneration = false;
        private int totalRecordsGenerated = 0;
        private int targetRecordsCount;

        private ExecutorService loadingExecutor;
        private volatile boolean isLoading = false;

        // Virtualization related
        private JRVirtualizer virtualizer;
        private boolean isVirtualizationMode = false; // Enable virtualization on demand
        private Path virtualizationTempDir;

        // Performance monitoring variables
        private long generationStartTime;
        private long firstScreenTime;
        private long completeLoadTime;
        private long startMemoryUsed;
        private final Runtime runtime = Runtime.getRuntime();

        // Fixed first screen performance record (remains unchanged after reload)
        private long fixedFirstScreenTime = 0;
        private long fixedFirstScreenMemory = 0;
        private boolean hasFixedFirstScreen = false;

        public EnhancedVirtualizedViewerFrame(JasperReport report, int totalCountryCount, int batchSize) {
            super("Enhanced Virtualized Crosstab Viewer");
            this.report = report;
            this.totalCountryCount = totalCountryCount;
            this.batchSize = batchSize;
            initUI();
            startInitialLoading();
        }

        private void initUI() {
            setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            setLayout(new BorderLayout());
            setSize(1400, 900);
            setLocationRelativeTo(null);

            // Top control panel
            JPanel controlPanel = new JPanel(new FlowLayout());

            reloadButton = new JButton("🔄 Reload Report (Non-virtualized)");
            reloadButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 13));
            reloadButton.setBackground(new Color(52, 152, 219));
            reloadButton.setForeground(Color.BLACK);
            reloadButton.setFocusPainted(false);
            reloadButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(41, 121, 183), 1),
                BorderFactory.createEmptyBorder(8, 15, 8, 15)
            ));
            reloadButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
            reloadButton.addActionListener(new ReloadListener());
            controlPanel.add(reloadButton);

            // Virtualized reload button
            virtualReloadButton = new JButton("🚀 Reload Report (Virtualized)");
            virtualReloadButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 13));
            virtualReloadButton.setBackground(new Color(46, 204, 113));
            virtualReloadButton.setForeground(Color.BLACK);
            virtualReloadButton.setFocusPainted(false);
            virtualReloadButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(39, 174, 96), 1),
                BorderFactory.createEmptyBorder(8, 15, 8, 15)
            ));
            virtualReloadButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
            virtualReloadButton.addActionListener(e -> performVirtualizedReload());
            controlPanel.add(virtualReloadButton);

            // Clear virtualization disk space button
            clearVirtualizationButton = new JButton("🗑️ Clear Virtualization Disk");
            clearVirtualizationButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 13));
            clearVirtualizationButton.setBackground(new Color(231, 76, 60));
            clearVirtualizationButton.setForeground(Color.WHITE);
            clearVirtualizationButton.setFocusPainted(false);
            clearVirtualizationButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(192, 57, 43), 1),
                BorderFactory.createEmptyBorder(8, 15, 8, 15)
            ));
            clearVirtualizationButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
            clearVirtualizationButton.addActionListener(e -> {
                cleanupVirtualization();
                JOptionPane.showMessageDialog(this,
                    "Virtualization disk space has been cleared!",
                    "Operation Complete",
                    JOptionPane.INFORMATION_MESSAGE);
            });
            controlPanel.add(clearVirtualizationButton);

            pageInfoLabel = new JLabel("Page Stats: Calculating...");
            pageInfoLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            controlPanel.add(pageInfoLabel);

            // Performance monitoring label
            performanceLabel = new JLabel("Performance: Initializing...");
            performanceLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
            performanceLabel.setForeground(new Color(0, 100, 200));
            controlPanel.add(performanceLabel);

            add(controlPanel, BorderLayout.NORTH);

            // Data generation progress panel (added like in the screenshot)
            JPanel dataGenerationPanel = new JPanel(new BorderLayout());
            dataGenerationPanel.setBorder(BorderFactory.createTitledBorder("数据生成进度"));
            dataGenerationPanel.setPreferredSize(new Dimension(400, 120));

            // Data generation status label
            dataGenerationStatusLabel = new JLabel("正在生成报表数据...", JLabel.LEFT);
            dataGenerationStatusLabel.setFont(new Font("Microsoft YaHei", Font.BOLD, 14));
            dataGenerationPanel.add(dataGenerationStatusLabel, BorderLayout.NORTH);

            // Records generated label
            recordsGeneratedLabel = new JLabel("已生成记录数: 0", JLabel.LEFT);
            recordsGeneratedLabel.setFont(new Font("Microsoft YaHei", Font.PLAIN, 12));
            dataGenerationPanel.add(recordsGeneratedLabel, BorderLayout.CENTER);

            // Progress panel with progress bar and stop button
            JPanel progressControlPanel = new JPanel(new BorderLayout());

            // Data generation progress bar
            dataGenerationProgressBar = new JProgressBar(0, 100);
            dataGenerationProgressBar.setStringPainted(true);
            dataGenerationProgressBar.setString("0%");
            dataGenerationProgressBar.setPreferredSize(new Dimension(300, 20));
            progressControlPanel.add(dataGenerationProgressBar, BorderLayout.CENTER);

            // Stop generation button
            stopGenerationButton = new JButton("停止生成");
            stopGenerationButton.setFont(new Font("Microsoft YaHei", Font.BOLD, 12));
            stopGenerationButton.setBackground(new Color(255, 87, 51));
            stopGenerationButton.setForeground(Color.WHITE);
            stopGenerationButton.setFocusPainted(false);
            stopGenerationButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
            stopGenerationButton.setEnabled(false); // Initially disabled
            stopGenerationButton.addActionListener(e -> stopDataGeneration());
            progressControlPanel.add(stopGenerationButton, BorderLayout.EAST);

            dataGenerationPanel.add(progressControlPanel, BorderLayout.SOUTH);

            // Add data generation panel to the west side
            add(dataGenerationPanel, BorderLayout.WEST);

            // Status bar
            JPanel statusPanel = new JPanel(new BorderLayout());
            statusLabel = new JLabel("Initializing...", JLabel.CENTER);
            statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            statusPanel.add(statusLabel, BorderLayout.CENTER);
            add(statusPanel, BorderLayout.SOUTH);

            // Loading indicator
            JProgressBar progressBar = new JProgressBar(0, totalCountryCount);
            progressBar.setStringPainted(true);
            statusPanel.add(progressBar, BorderLayout.NORTH);

            loadingExecutor = Executors.newSingleThreadExecutor();
        }

        private void startInitialLoading() {
            // Start performance monitoring
            generationStartTime = System.currentTimeMillis();
            startMemoryUsed = runtime.totalMemory() - runtime.freeMemory();

            loadingExecutor.submit(() -> {
                try {
                    // Enable data generation progress tracking for initial load
                    isGeneratingData = true;

                    // Load initial data first
                    List<Map<String,Object>> initialCountries = generateCountryBatch(1, INITIAL_COUNTRY_COUNT);
                    countries.addAll(initialCountries);

                    Map<String, JRMapCollectionDataSource> initialSubDataSources =
                        buildSubDataSourcesForCountries(initialCountries);
                    subDataSources.putAll(initialSubDataSources);

                    // Disable data generation progress for first screen
                    isGeneratingData = false;

                    // Display initial report - ensure UI update is complete before recording time
                    SwingUtilities.invokeLater(() -> {
                        refreshReport();

                        // Accurately record first screen display time - after the report is fully rendered
                        firstScreenTime = System.currentTimeMillis();
                        long firstScreenMemoryUsed = runtime.totalMemory() - runtime.freeMemory();
                        long firstScreenMemoryIncrease = firstScreenMemoryUsed - startMemoryUsed;

                        // First screen performance record - re-record each time
                        fixedFirstScreenTime = firstScreenTime;
                        fixedFirstScreenMemory = firstScreenMemoryIncrease;
                        hasFixedFirstScreen = true;

                        EnhancedVirtualizedViewerFrame.this.updatePerformanceInfo("First Screen");

                        // Output first screen details
                        System.out.println("*** First Screen Display Complete ***");
                        System.out.println("First screen display time: " + String.format("%.2f seconds", (firstScreenTime - generationStartTime) / 1000.0));
                        System.out.println("First screen memory usage: " + (firstScreenMemoryIncrease / 1024 / 1024) + " MB");
                        System.out.println("First screen data volume: " + getTotalRecords() + " records");

                        if (hasFixedFirstScreen && firstScreenTime == fixedFirstScreenTime) {
                            System.out.println("*** First screen performance has been fixed record ***");
                        }
                    });

                    // Then continue loading remaining data
                    continueBatchLoading();

                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("Initialization error: " + e.getMessage());
                        isGeneratingData = false;
                        e.printStackTrace();
                    });
                }
            });
        }

        private void continueBatchLoading() {
            isLoading = true;
            loadingExecutor.submit(() -> {
                try {
                    // Enable data generation progress tracking for batch loading
                    isGeneratingData = true;
                    shouldStopGeneration = false;

                    for (int i = INITIAL_COUNTRY_COUNT; i < this.totalCountryCount; i += this.batchSize) {
                        if (Thread.currentThread().isInterrupted() || shouldStopGeneration) {
                            System.out.println("批量加载被中断");
                            break;
                        }
                        int end = Math.min(i + this.batchSize, this.totalCountryCount);
                        List<Map<String,Object>> newCountries = generateCountryBatch(i, end - i);
                        addCountriesBatch(newCountries);
                        SwingUtilities.invokeLater(this::updateStatusDisplay);
                    }

                    // Complete batch loading
                    isGeneratingData = false;

                } catch (Exception e) {
                    SwingUtilities.invokeLater(() -> {
                        statusLabel.setText("Loading error: " + e.getMessage());
                        reloadButton.setEnabled(true);
                        reloadButton.setText("Reload Report (Non-virtualized)");
                        isLoading = false;
                        isGeneratingData = false;
                    });
                }
            });
        }

        private void addCountriesBatch(List<Map<String,Object>> newCountries) {
            try {
                Map<String, JRMapCollectionDataSource> newSubDataSources =
                    buildSubDataSourcesForCountries(newCountries);

                synchronized(this) {
                    subDataSources.putAll(newSubDataSources);
                    countries.addAll(newCountries);
                }

                refreshReport();

            } catch (Exception e) {
                System.err.println("Error adding data batch: " + e.getMessage());
                e.printStackTrace();
            }
        }

        private void refreshReport() {
            try {
                // Create data snapshot to avoid concurrent access
                List<Map<String, ?>> countriesSnapshot;
                Map<String, JRMapCollectionDataSource> subDataSourcesSnapshot;

                synchronized(this) {
                    countriesSnapshot = new ArrayList<>(countries);
                    subDataSourcesSnapshot = new HashMap<>(subDataSources);
                }

                Map<String,Object> params = new HashMap<>();
                params.put("SubDataSources", subDataSourcesSnapshot);

                // Use data snapshot for report rendering
                JRMapCollectionDataSource mainDs = new JRMapCollectionDataSource(countriesSnapshot);

                // Set virtualizer parameter (if enabled)
                if (isVirtualizationMode && virtualizer != null) {
                    params.put(JRParameter.REPORT_VIRTUALIZER, virtualizer);
                }

                currentPrint = JasperFillManager.fillReport(report, params, mainDs);

                totalRecords = 0;
                for (JRMapCollectionDataSource ds : subDataSourcesSnapshot.values()) {
                    totalRecords += ds.getRecordCount();
                }

                SwingUtilities.invokeLater(() -> {
                    if (viewer != null) {
                        remove(viewer);
                    }

                    viewer = new JRViewer(currentPrint);
                    add(viewer, BorderLayout.CENTER);
                    revalidate();
                    repaint();

                    updateStatusDisplay();
                });

            } catch (Exception e) {
                System.err.println("Error refreshing report: " + e.getMessage());
                e.printStackTrace();
            }
        }

        private void updateStatusDisplay() {
            SwingUtilities.invokeLater(() -> {
                statusLabel.setText(String.format("Displayed: %d countries, %d records",
                    countries.size(), totalRecords));
            });
        }

        private void updatePageInfo() {
            if (currentPrint != null) {
                SwingUtilities.invokeLater(() -> {
                    try {
                        int pages = currentPrint.getPages().size();
                        pageInfoLabel.setText(String.format("Page Stats: %d pages | %d records | %.1f records/page",
                            pages, totalRecords, (double) totalRecords / pages));
                    } catch (Exception e) {
                        pageInfoLabel.setText("Page Stats: Error calculating");
                    }
                });
            }
        }

        private void printPageStatistics() {
            if (currentPrint != null) {
                try {
                    int pages = currentPrint.getPages().size();
                    System.out.println("=== Page Statistics ===");
                    System.out.println("Total pages: " + pages);
                    System.out.println("Total records: " + totalRecords);
                    System.out.println("Average records per page: " + (double) totalRecords / pages);

                    // Theoretical page count calculation
                    int expectedPages = (int) Math.ceil((double) totalRecords / 500); // Assuming 500 records per page
                    System.out.println("Theoretical pages (500 records/page): " + expectedPages);

                } catch (Exception e) {
                    System.err.println("Error getting page statistics: " + e.getMessage());
                }
            }
        }

        public synchronized int getTotalRecords() {
            return totalRecords;
        }

        private Map<String, JRMapCollectionDataSource> buildSubDataSourcesForCountries(
                List<Map<String,Object>> countryList) {

            Map<String, JRMapCollectionDataSource> map = new HashMap<>();

            // Crosstab data generation logic - dynamically configured by loading phase
            boolean isInitialLoad = (countries.size() <= INITIAL_COUNTRY_COUNT);

            int regions, citiesPerRegion, months, startYear, endYear;

            if (isInitialLoad) {
                // Initial loading phase (≤ 10 countries)
                regions = 5; // 5 regions
                citiesPerRegion = 10; // 10 cities per region
                months = 6; // 6 months
                startYear = 2018; // 2-year range
                endYear = 2019;
            } else {
                // Full loading phase (> 10 countries)
                regions = 20; // 20 regions
                citiesPerRegion = 100; // 100 cities per region
                months = 12; // 12 months
                startYear = 2018; // 7-year range
                endYear = 2024;
            }

            // Calculate total expected records for progress tracking
            int totalExpectedRecords = countryList.size() * (endYear - startYear + 1) * months * regions * citiesPerRegion;

            // Initialize data generation progress
            if (isGeneratingData) {
                initDataGenerationProgress(totalExpectedRecords);
                totalRecordsGenerated = 0;
            }

            for (Map<String,Object> c : countryList) {
                // Check if generation should be stopped
                if (shouldStopGeneration) {
                    System.out.println("数据生成被用户停止，跳过剩余的国家数据生成");
                    break;
                }

                String country = (String) c.get("ShipCountry");
                List<Map<String,Object>> rows = new ArrayList<>();

                for (int year = startYear; year <= endYear; year++) {
                    // Check for stop request at each level
                    if (shouldStopGeneration) break;

                    for (int m = 1; m <= months; m++) {
                        if (shouldStopGeneration) break;

                        for (int r = 1; r <= regions; r++) {
                            if (shouldStopGeneration) break;

                            for (int ci = 1; ci <= citiesPerRegion; ci++) {
                                // Check frequently for stop request during innermost loop
                                if (shouldStopGeneration) break;

                                Map<String,Object> row = new HashMap<>();
                                int day = 1 + ((year + m + r + ci) % 28);
                                Timestamp shipped = Timestamp.valueOf(
                                    String.format("%d-%02d-%02d 10:00:00", year, m, day));
                                row.put("ShippedDate", shipped);
                                row.put("ShipRegion", "Region " + r);

                                int areaIndex = ((r - 1) / Math.max(1, regions / 5)) + 1; // Dynamically calculate Area, ensure about 5 Areas
                                row.put("Area", "Area " + areaIndex);
                                row.put("ShipCity", String.format("City %d-%d", r, ci));

                                float freight = 40f + (year - startYear) * 10f + (r * 2.5f) +
                                              (ci * 4f) + (m * 1.5f);
                                row.put("Freight", freight);
                                rows.add(row);

                                // Update progress for data generation
                                if (isGeneratingData) {
                                    totalRecordsGenerated++;

                                    // Update progress every 1000 records to avoid overwhelming UI
                                    if (totalRecordsGenerated % 1000 == 0) {
                                        updateDataGenerationProgress(totalRecordsGenerated, totalExpectedRecords);

                                        // Small delay to allow UI updates
                                        try {
                                            Thread.sleep(1);
                                        } catch (InterruptedException e) {
                                            Thread.currentThread().interrupt();
                                            break;
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (!shouldStopGeneration) {
                    map.put(country, new JRMapCollectionDataSource((Collection) rows));
                }
            }

            // Complete data generation
            if (isGeneratingData) {
                updateDataGenerationProgress(totalRecordsGenerated, totalExpectedRecords);
                completeDataGeneration(shouldStopGeneration);
            }

            return map;
        }

        private List<Map<String,Object>> generateCountryBatch(int startCountry, int count) {
            List<Map<String,Object>> list = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                Map<String,Object> row = new HashMap<>();
                row.put("ShipCountry", "Country " + (startCountry + i));
                list.add(row);
            }
            return list;
        }

        /**
         * Stop data generation
         */
        private void stopDataGeneration() {
            shouldStopGeneration = true;
            SwingUtilities.invokeLater(() -> {
                stopGenerationButton.setEnabled(false);
                stopGenerationButton.setText("正在停止...");
                dataGenerationStatusLabel.setText("正在停止数据生成...");
            });
            System.out.println("用户请求停止数据生成...");
        }

        /**
         * Update data generation progress
         */
        private void updateDataGenerationProgress(int recordsGenerated, int totalRecords) {
            SwingUtilities.invokeLater(() -> {
                recordsGeneratedLabel.setText(String.format("已生成记录数: %,d", recordsGenerated));

                if (totalRecords > 0) {
                    int progress = (int) ((recordsGenerated * 100.0) / totalRecords);
                    dataGenerationProgressBar.setValue(progress);
                    dataGenerationProgressBar.setString(progress + "%");
                }
            });
        }

        /**
         * Initialize data generation progress
         */
        private void initDataGenerationProgress(int totalRecords) {
            this.targetRecordsCount = totalRecords;
            this.totalRecordsGenerated = 0;
            this.shouldStopGeneration = false;
            this.isGeneratingData = true;

            SwingUtilities.invokeLater(() -> {
                dataGenerationStatusLabel.setText("正在生成报表数据...");
                recordsGeneratedLabel.setText("已生成记录数: 0");
                dataGenerationProgressBar.setValue(0);
                dataGenerationProgressBar.setString("0%");
                stopGenerationButton.setEnabled(true);
                stopGenerationButton.setText("停止生成");
            });
        }

        /**
         * Complete data generation
         */
        private void completeDataGeneration(boolean wasStopped) {
            isGeneratingData = false;

            SwingUtilities.invokeLater(() -> {
                if (wasStopped) {
                    dataGenerationStatusLabel.setText("数据生成已停止");
                    stopGenerationButton.setText("已停止");
                } else {
                    dataGenerationStatusLabel.setText("数据生成完成");
                    stopGenerationButton.setText("完成");
                }
                stopGenerationButton.setEnabled(false);

                // Show final progress
                dataGenerationProgressBar.setValue(100);
                dataGenerationProgressBar.setString("100%");
            });

            System.out.println(String.format("数据生成%s - 共生成 %,d 条记录",
                wasStopped ? "已停止" : "完成", totalRecordsGenerated));
        }

        /**
         * Reload button listener
         */
        private class ReloadListener implements ActionListener {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (!isLoading) {
                    performReload();
                }
            }
        }

        /**
         * Execute reload
         */
        private void performReload() {
            System.out.println("=== Starting to reload report ===");

            // Keep fixed first screen performance record - do not reset!
            if (hasFixedFirstScreen) {
                System.out.println("Keeping fixed first screen record: " + (fixedFirstScreenMemory / 1024 / 1024) + "MB, " +
                    String.format("%.2f", (fixedFirstScreenTime - generationStartTime) / 1000.0) + " seconds");
            }

            // Clear existing data
            countries.clear();
            subDataSources.clear();
            totalRecords = 0;

            // Reset data generation state
            shouldStopGeneration = false;
            isGeneratingData = false;

            // Reset UI
            SwingUtilities.invokeLater(() -> {
                statusLabel.setText("Reloading...");
                pageInfoLabel.setText("Page Stats: Recalculating...");

                // Reset data generation UI
                dataGenerationStatusLabel.setText("准备生成数据...");
                recordsGeneratedLabel.setText("已生成记录数: 0");
                dataGenerationProgressBar.setValue(0);
                dataGenerationProgressBar.setString("0%");
                stopGenerationButton.setEnabled(false);
                stopGenerationButton.setText("停止生成");

                if (viewer != null) {
                    remove(viewer);
                    viewer = null;
                }
                revalidate();
                repaint();
            });

            // Restart loading process (keeping fixed values)
            startInitialLoading();
        }

        /**
         * Update performance information display
         */
        private void updatePerformanceInfo(String stage) {
            if (generationStartTime == 0) return;

            long currentTime = System.currentTimeMillis();
            long currentMemoryUsed = runtime.totalMemory() - runtime.freeMemory();
            long memoryUsed = currentMemoryUsed - startMemoryUsed;
            long diskUsage = getDiskUsage();

            String performanceText = "";

            if ("First Screen".equals(stage) && firstScreenTime > 0) {
                // If there is fixed first screen performance data, display it with priority
                if (hasFixedFirstScreen) {
                    long fixedFirstScreenDuration = fixedFirstScreenTime - generationStartTime;
                    if (isVirtualizationMode) {
                        performanceText = String.format("First Screen: %.1fs | Memory: %dMB | Disk: %dMB (Virtualized)(Fixed)",
                            fixedFirstScreenDuration / 1000.0, fixedFirstScreenMemory / 1024 / 1024, diskUsage / 1024 / 1024);
                    } else {
                        performanceText = String.format("First Screen: %.1fs | Memory: %dMB (Fixed)",
                            fixedFirstScreenDuration / 1000.0, fixedFirstScreenMemory / 1024 / 1024);
                    }
                } else {
                    long firstScreenDuration = firstScreenTime - generationStartTime;
                    if (isVirtualizationMode) {
                        performanceText = String.format("First Screen: %.1fs | Memory: %dMB | Disk: %dMB (Virtualized)",
                            firstScreenDuration / 1000.0, memoryUsed / 1024 / 1024, diskUsage / 1024 / 1024);
                    } else {
                        performanceText = String.format("First Screen: %.1fs | Memory: %dMB",
                            firstScreenDuration / 1000.0, memoryUsed / 1024 / 1024);
                    }
                }
            } else if ("Complete".equals(stage) && completeLoadTime > 0) {
                long totalDuration = completeLoadTime - generationStartTime;
                if (hasFixedFirstScreen) {
                    if (isVirtualizationMode) {
                        performanceText = String.format("Total Time: %.1fs | First Screen: %.1fs | Memory: %dMB | Disk: %dMB (Virtualized)",
                            totalDuration / 1000.0, (fixedFirstScreenTime - generationStartTime) / 1000.0, memoryUsed / 1024 / 1024, diskUsage / 1024 / 1024);
                    } else {
                        performanceText = String.format("Total Time: %.1fs | First Screen: %.1fs | Memory: %dMB",
                            totalDuration / 1000.0, (fixedFirstScreenTime - generationStartTime) / 1000.0, memoryUsed / 1024 / 1024);
                    }
                } else {
                    if (isVirtualizationMode) {
                        performanceText = String.format("Total Time: %.1fs | Memory: %dMB | Disk: %dMB (Virtualized)",
                            totalDuration / 1000.0, memoryUsed / 1024 / 1024, diskUsage / 1024 / 1024);
                    } else {
                        performanceText = String.format("Total Time: %.1fs | Memory: %dMB",
                            totalDuration / 1000.0, memoryUsed / 1024 / 1024);
                    }
                }
            } else {
                // Real-time update
                long currentDuration = currentTime - generationStartTime;
                if (hasFixedFirstScreen) {
                    if (isVirtualizationMode) {
                        performanceText = String.format("Loading: %.1fs | First Screen: %.1fs (Fixed) | Memory: %dMB | Disk: %dMB (Virtualized)",
                            currentDuration / 1000.0, (fixedFirstScreenTime - generationStartTime) / 1000.0, memoryUsed / 1024 / 1024, diskUsage / 1024 / 1024);
                    } else {
                        performanceText = String.format("Loading: %.1fs | First Screen: %.1fs (Fixed) | Memory: %dMB",
                            currentDuration / 1000.0, (fixedFirstScreenTime - generationStartTime) / 1000.0, memoryUsed / 1024 / 1024);
                    }
                } else {
                    if (isVirtualizationMode) {
                        performanceText = String.format("Loading: %.1fs | Memory: %dMB | Disk: %dMB (Virtualized)",
                            currentDuration / 1000.0, memoryUsed / 1024 / 1024, diskUsage / 1024 / 1024);
                    } else {
                        performanceText = String.format("Loading: %.1fs | Memory: %dMB",
                            currentDuration / 1000.0, memoryUsed / 1024 / 1024);
                    }
                }
            }

            performanceLabel.setText(performanceText);
        }

        /**
         * Print performance summary
         */
        private void printPerformanceSummary() {
            if (generationStartTime == 0) return;

            System.out.println("\n*** Detailed Performance Monitoring Report ***");
            System.out.println("[Time Statistics]");
            System.out.println("+---------------------------------------------+");

            if (hasFixedFirstScreen) {
                long firstScreenDuration = fixedFirstScreenTime - generationStartTime;
                System.out.println("| First screen display time: " + String.format("%8.2f seconds", firstScreenDuration / 1000.0) + " (Fixed) |");
            } else if (firstScreenTime > 0) {
                long firstScreenDuration = firstScreenTime - generationStartTime;
                System.out.println("| First screen display time: " + String.format("%8.2f seconds", firstScreenDuration / 1000.0) + " |");
            }

            if (completeLoadTime > 0) {
                long totalDuration = completeLoadTime - generationStartTime;
                System.out.println("| Full load time: " + String.format("%8.2f seconds", totalDuration / 1000.0) + " |");

                if (hasFixedFirstScreen) {
                    long backgroundTime = completeLoadTime - fixedFirstScreenTime;
                    System.out.println("| Background loading time: " + String.format("%8.2f seconds", backgroundTime / 1000.0) + " |");
                } else if (firstScreenTime > 0) {
                    long backgroundTime = completeLoadTime - firstScreenTime;
                    System.out.println("| Background loading time: " + String.format("%8.2f seconds", backgroundTime / 1000.0) + " |");
                }
            }

            System.out.println("+---------------------------------------------+");

            // Memory usage statistics
            long currentMemoryUsed = runtime.totalMemory() - runtime.freeMemory();
            long memoryUsed = currentMemoryUsed - startMemoryUsed;
            long maxMemory = runtime.maxMemory();

            System.out.println("[Memory Usage Statistics]");
            System.out.println("+---------------------------------------------+");
            System.out.println("| Current usage: " + String.format("%8d MB", currentMemoryUsed / 1024 / 1024) + "                     |");
            System.out.println("| Increased memory: " + String.format("%8d MB", memoryUsed / 1024 / 1024) + "                     |");
            System.out.println("| Max available: " + String.format("%8d MB", maxMemory / 1024 / 1024) + "                     |");
            System.out.println("| Usage rate: " + String.format("%8.1f%%", (double) currentMemoryUsed / maxMemory * 100) + "                      |");
            System.out.println("+---------------------------------------------+");

            // Disk space statistics
            if (isVirtualizationMode) {
                long diskUsage = getDiskUsage();
                System.out.println("[Disk Space Statistics]");
                System.out.println("+---------------------------------------------+");
                System.out.println("| Virtualization usage: " + String.format("%8d MB", diskUsage / 1024 / 1024) + "                    |");
                System.out.println("| Temp directory: " + (virtualizationTempDir != null ? virtualizationTempDir.toString() : "Not created") + " |");
                System.out.println("+---------------------------------------------+");
            }

            // Performance metrics
            System.out.println("[Performance Metrics]");
            System.out.println("+---------------------------------------------+");

            if (completeLoadTime > 0 && totalRecords > 0) {
                long totalDuration = completeLoadTime - generationStartTime;
                double recordsPerSecond = (double) totalRecords / (totalDuration / 1000.0);
                System.out.println("| Data processing speed: " + String.format("%8.0f records/sec", recordsPerSecond) + "                |");
            }

            System.out.println("| Total records: " + String.format("%8d records", totalRecords) + "                      |");

            try {
                if (currentPrint != null && currentPrint.getPages() != null) {
                    System.out.println("| Total pages: " + String.format("%8d pages", currentPrint.getPages().size()) + "                       |");
                }
            } catch (Exception e) {
                System.out.println("| Total pages: Unknown                        |");
            }

            System.out.println("+---------------------------------------------+");
            System.out.println("*** Performance Monitoring Report Complete ***\n");
        }

        /**
         * Get current memory usage (string format)
         */
        private String getMemoryInfo() {
            long currentMemoryUsed = runtime.totalMemory() - runtime.freeMemory();
            long maxMemory = runtime.maxMemory();
            long memoryUsed = currentMemoryUsed - startMemoryUsed;

            return String.format("Memory: %dMB (+%dMB) / %dMB",
                currentMemoryUsed / 1024 / 1024,
                memoryUsed / 1024 / 1024,
                maxMemory / 1024 / 1024);
        }

        /**
         * Initialize virtualization settings
         */
        private void initVirtualization() {
            try {
                // Create temp directory for virtualization
                virtualizationTempDir = Files.createTempDirectory("jasper-virtualization-");
                System.out.println("Virtualization temp directory: " + virtualizationTempDir);
            } catch (Exception e) {
                System.err.println("Failed to initialize virtualization: " + e.getMessage());
                virtualizationTempDir = null;
            }
        }

        /**
         * Execute virtualized reload
         */
        private void performVirtualizedReload() {
            System.out.println("=== Starting virtualized report reload ===");

            // Set virtualization mode
            isVirtualizationMode = true;

            // Create virtualizer
            try {
                if (virtualizationTempDir != null && Files.exists(virtualizationTempDir)) {
                    // Use JasperReports' disk virtualization technology
                    JRSwapFile swapFile = new JRSwapFile(
                        virtualizationTempDir.toString(),
                        1024 * 1024, // 1MB block size
                        1024        // Max 1024 blocks (1GB)
                    );
                    virtualizer = new JRSwapFileVirtualizer(100, swapFile); // Start virtualizing when memory usage exceeds 100 pages
                    System.out.println("JasperReports disk virtualization technology enabled");
                } else {
                    System.err.println("Virtualization temp directory not available, using memory mode");
                    virtualizer = null;
                }
            } catch (Exception e) {
                System.err.println("Failed to create virtualizer: " + e.getMessage());
                virtualizer = null;
            }

            // Restart loading process
            performReload();
        }

        /**
         * Get disk space usage
         */
        private long getDiskUsage() {
            if (virtualizationTempDir == null || !Files.exists(virtualizationTempDir)) {
                return 0;
            }

            try {
                return Files.walk(virtualizationTempDir)
                    .filter(Files::isRegularFile)
                    .mapToLong(path -> {
                        try {
                            return Files.size(path);
                        } catch (Exception e) {
                            return 0;
                        }
                    })
                    .sum();
            } catch (Exception e) {
                System.err.println("Error calculating disk usage: " + e.getMessage());
                return 0;
            }
        }

        /**
         * Get disk space info (string format)
         */
        private String getDiskInfo() {
            long diskUsage = getDiskUsage();
            return String.format("Disk: %dMB", diskUsage / 1024 / 1024);
        }

        /**
         * Clean up virtualization resources
         */
        private void cleanupVirtualization() {
            if (virtualizer != null) {
                try {
                    virtualizer.cleanup();
                    System.out.println("Cleaned up virtualizer resources");
                } catch (Exception e) {
                    System.err.println("Error cleaning up virtualizer: " + e.getMessage());
                }
                virtualizer = null;
            }

            if (virtualizationTempDir != null && Files.exists(virtualizationTempDir)) {
                try {
                    Files.walk(virtualizationTempDir)
                        .sorted((a, b) -> b.compareTo(a))
                        .forEach(path -> {
                            try {
                                Files.delete(path);
                            } catch (Exception e) {
                                System.err.println("Failed to delete temp file: " + path);
                            }
                        });
                    System.out.println("Cleaned up virtualization temp directory");
                } catch (Exception e) {
                    System.err.println("Error cleaning up virtualization temp directory: " + e.getMessage());
                }
            }
        }

        @Override
        public void dispose() {
            // Clean up virtualization resources
            cleanupVirtualization();

            // Shutdown thread pool
            if (loadingExecutor != null && !loadingExecutor.isShutdown()) {
                loadingExecutor.shutdown();
            }

            super.dispose();
        }
    }

    // Add helper methods from CrosstabApp to resolve JRXML compilation errors
    public static final Date truncateToMonth(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        calendar.clear();
        calendar.set(Calendar.YEAR, year);
        calendar.set(Calendar.MONTH, month);
        return calendar.getTime();
    }

    public static final Date truncateToYear(Date date) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        int year = calendar.get(Calendar.YEAR);
        calendar.clear();
        calendar.set(Calendar.YEAR, year);
        return calendar.getTime();
    }

    // New: Truncate to the first day of the quarter (month set to 0/3/6/9, time cleared)
    public static final Date truncateToQuarter(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        int month = cal.get(Calendar.MONTH);
        int qStartMonth = (month / 3) * 3;
        cal.set(Calendar.MONTH, qStartMonth);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    // New: Return quarter index (1..4)
    public static final int quarterIndex(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        return (cal.get(Calendar.MONTH) / 3) + 1;
    }
}