package lk.ijse.disanayaka_store.util;

import java.io.File;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javax.swing.SwingUtilities;
import lk.ijse.disanayaka_store.Disanayaka_store;
import lk.ijse.disanayaka_store.db.DBConnection;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.view.JasperViewer;

public final class ReportUtil {

    private static final Map<String, JasperReport> COMPILED_CACHE = new ConcurrentHashMap<>();

    private ReportUtil() {
    }

    public static Map<String, Object> buildStoreParams(Connection conn) {
        Map<String, Object> params = new HashMap<>();
        params.put("STORE_NAME", "Disanayaka Stores");
        params.put("STORE_ADDRESS", "Disanayaka Stores");
        params.put("STORE_CONTACT", "-");
        params.put("RECEIPT_FOOTER", "Thank you for shopping with us!");
        params.put("CURRENCY", "Rs.");

        String sql = "SELECT store_name, address, contact, receipt_footer, currency FROM store_settings WHERE setting_id = 1";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                putIfNotBlank(params, "STORE_NAME", rs.getString("store_name"));
                putIfNotBlank(params, "STORE_ADDRESS", rs.getString("address"));
                putIfNotBlank(params, "STORE_CONTACT", rs.getString("contact"));
                putIfNotBlank(params, "RECEIPT_FOOTER", rs.getString("receipt_footer"));
                putIfNotBlank(params, "CURRENCY", rs.getString("currency"));
            }
        } catch (SQLException ignored) {
        }
        return params;
    }

    private static void putIfNotBlank(Map<String, Object> params, String key, String value) {
        if (value != null && !value.trim().isEmpty()) {
            params.put(key, value.trim());
        }
    }

    public static JasperReport getCompiledReport(String templateName) throws JRException {
        JasperReport cached = COMPILED_CACHE.get(templateName);
        if (cached != null) {
            return cached;
        }
        String resourcePath = "/reports/" + templateName + ".jrxml";
        try (InputStream in = Disanayaka_store.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new JRException("Report template not found: " + resourcePath);
            }
            JasperReport compiled = JasperCompileManager.compileReport(in);
            COMPILED_CACHE.put(templateName, compiled);
            return compiled;
        } catch (JRException e) {
            throw e;
        } catch (Exception e) {
            throw new JRException("Failed to load report template: " + resourcePath, e);
        }
    }

    public static JasperPrint fillReport(String templateName, Map<String, Object> extraParams)
            throws SQLException, JRException {
        Connection conn = DBConnection.getInstance().getConnection();
        Map<String, Object> params = buildStoreParams(conn);
        if (extraParams != null) {
            params.putAll(extraParams);
        }
        JasperReport report = getCompiledReport(templateName);
        return JasperFillManager.fillReport(report, params, conn);
    }

    public static void viewReportAsync(String templateName, Map<String, Object> extraParams, String windowTitle) {
        Thread t = new Thread(() -> {
            try {
                JasperPrint jasperPrint = fillReport(templateName, extraParams);
                if (jasperPrint.getPages().isEmpty()) {
                    Platform.runLater(() -> showAlert(Alert.AlertType.INFORMATION,
                            "No Data", "No records matched the selected report criteria."));
                    return;
                }
                SwingUtilities.invokeLater(() -> {
                    JasperViewer viewer = new JasperViewer(jasperPrint, false);
                    viewer.setTitle(windowTitle);
                    viewer.setVisible(true);
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> showAlert(Alert.AlertType.ERROR,
                        "Report Error", "Could not generate report: " + e.getMessage()));
            }
        }, "jasper-viewer-thread");
        t.setDaemon(true);
        t.start();
    }

    public static void exportPdfAsync(
            String templateName,
            Map<String, Object> extraParams,
            File destFile,
            Runnable onSuccess,
            Consumer<String> onError) {
        Thread t = new Thread(() -> {
            try {
                JasperPrint jasperPrint = fillReport(templateName, extraParams);
                if (jasperPrint.getPages().isEmpty()) {
                    Platform.runLater(() -> onError.accept("No records matched the selected report criteria."));
                    return;
                }
                JasperExportManager.exportReportToPdfFile(jasperPrint, destFile.getAbsolutePath());
                Platform.runLater(onSuccess);
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> onError.accept("Failed to export PDF: " + e.getMessage()));
            }
        }, "jasper-export-thread");
        t.setDaemon(true);
        t.start();
    }

    private static void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.show();
    }
}