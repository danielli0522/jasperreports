import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import net.sf.jasperreports.swing.JRViewer;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;

/**
 * Crosstab report viewer that tries JRViewerFX first and falls back to Swing JRViewer.
 */
public class CrosstabsViewerFX {

    public static void main(String[] args) throws Exception {
        // Locate the crosstab JRXML under the samples module
        File jrxml = new File("demo/samples/crosstabs/reports/ShippingFreightCrosstabReport.jrxml");
        if (!jrxml.exists()) {
            System.err.println("JRXML not found: " + jrxml.getAbsolutePath());
            return;
        }

        // Compile and fill the report using the embedded HSQLDB sample database
        JasperDesign design = JRXmlLoader.load(jrxml);
        JasperReport report = JasperCompileManager.compileReport(design);
        try (Connection conn = getFileDbConnection("demo/hsqldb/test")) {
            JasperPrint print = JasperFillManager.fillReport(report, null, conn);

            // Try JRViewerFX via reflection: JRViewerFX.preview(null, JasperPrint)
            try {
                Class<?> fxClazz = Class.forName("win.zqxu.jrviewer.JRViewerFX");
                Class<?> windowClazz = Class.forName("javafx.stage.Window");
                Class<?> jpClazz = Class.forName("net.sf.jasperreports.engine.JasperPrint");
                java.lang.reflect.Method preview = fxClazz.getMethod("preview", windowClazz, jpClazz);
                preview.invoke(null, null, print);
                System.out.println("Opened JRViewerFX preview (JavaFX).");
            } catch (Throwable fxError) {
                System.out.println("JRViewerFX not available or failed (" + fxError.getClass().getSimpleName() + "). Falling back to Swing JRViewer.");
                openSwingViewer(print);
            }
        }
    }

    private static Connection getFileDbConnection(String dbPath) throws Exception {
        // Note: relies on the sample HSQLDB files under demo/hsqldb/test
        Class.forName("org.hsqldb.jdbcDriver");
        String url = "jdbc:hsqldb:file:" + dbPath;
        return DriverManager.getConnection(url, "sa", "");
    }

    private static void openSwingViewer(final JasperPrint print) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Crosstab Report Viewer");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());
            frame.add(new JRViewer(print), BorderLayout.CENTER);
            frame.setSize(1000, 700);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}