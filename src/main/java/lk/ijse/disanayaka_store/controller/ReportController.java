package lk.ijse.disanayaka_store.controller;

import java.io.File;
import java.net.URL;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import lk.ijse.disanayaka_store.db.DBConnection;
import lk.ijse.disanayaka_store.model.tables.ReportTbl;
import lk.ijse.disanayaka_store.util.ReportUtil;

public class ReportController implements Initializable {
    @FXML 
    private Button btnClear;
    
    @FXML 
    private Button btnExport;
    
    @FXML 
    private Button btnGenerate;
    
    @FXML 
    private Button btnPrint;
    
    @FXML 
    private ComboBox<String> cmbReportType;
    
    @FXML 
    private TableColumn<ReportTbl, Double> colAmount;
    
    @FXML 
    private TableColumn<ReportTbl, String> colDate;
    
    @FXML 
    private TableColumn<ReportTbl, String> colDescription;
    
    @FXML 
    private TableColumn<ReportTbl, Integer> colQty;
    
    @FXML 
    private TableColumn<ReportTbl, String> colRefNo;
    
    @FXML 
    private DatePicker dpFrom;
    
    @FXML 
    private DatePicker dpTo;
    
    @FXML
    private Label lblDate;
    
    @FXML
    private Label lblNetProfit;
    
    @FXML 
    private Label lblTotalPurchases;
    
    @FXML 
    private Label lblTotalSales;
    
    @FXML 
    private TableView<ReportTbl> tblReport;
    

    private static final String REPORT_SALES = "Sales Report";
    private static final String REPORT_PURCHASES = "Purchase Report";
    private static final String REPORT_STOCK = "Stock / Inventory Report";
    private static final String REPORT_CUSTOMERS = "Customer Credit Report";
    private static final String REPORT_ADJUSTMENTS = "Stock Adjustments Report";

    private static final Map<String, String> TEMPLATE_MAP = new LinkedHashMap<>();

    static {
        TEMPLATE_MAP.put(REPORT_SALES, "sales_report");
        TEMPLATE_MAP.put(REPORT_PURCHASES, "purchase_report");
        TEMPLATE_MAP.put(REPORT_STOCK, "stock_report");
        TEMPLATE_MAP.put(REPORT_CUSTOMERS, "customer_credit_report");
        TEMPLATE_MAP.put(REPORT_ADJUSTMENTS, "stock_adjustment_report");
    }

    

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));

        colRefNo.setCellValueFactory(new PropertyValueFactory<>("refNo"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("qty"));
        colAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));

        cmbReportType.setItems(FXCollections.observableArrayList(TEMPLATE_MAP.keySet()));
        cmbReportType.getSelectionModel().selectFirst();

        dpFrom.setValue(LocalDate.now().withDayOfMonth(1));
        dpTo.setValue(LocalDate.now());

        cmbReportType.setOnAction(e -> {
            boolean needsDates = requiresDateRange(cmbReportType.getValue());
            dpFrom.setDisable(!needsDates);
            dpTo.setDisable(!needsDates);
        });

        loadReportPreview();
    }

    @FXML
    void clickGenerateReport(ActionEvent event) {
        loadReportPreview();
    }

    @FXML
    void clickPrintReport(ActionEvent event) {
        String reportType = cmbReportType.getValue();
        if (!validateSelection(reportType)) {
            return;
        }
        String template = TEMPLATE_MAP.get(reportType);
        Map<String, Object> params = buildReportParams(reportType);
        ReportUtil.viewReportAsync(template, params, "Disanayaka Stores - " + reportType);
    }

    @FXML
    void clickExportReport(ActionEvent event) {
        String reportType = cmbReportType.getValue();
        if (!validateSelection(reportType)) {
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export " + reportType + " as PDF");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF Files", "*.pdf"));
        String safeName = reportType.replaceAll("[^A-Za-z0-9]+", "_");
        chooser.setInitialFileName(safeName + "_" + LocalDate.now() + ".pdf");

        File file = chooser.showSaveDialog(btnExport.getScene().getWindow());
        if (file == null) {
            return;
        }

        String template = TEMPLATE_MAP.get(reportType);
        Map<String, Object> params = buildReportParams(reportType);
        btnExport.setDisable(true);
        ReportUtil.exportPdfAsync(
                template,
                params,
                file,
                () -> {
                    btnExport.setDisable(false);
                    showAlert(Alert.AlertType.INFORMATION, "Exported", "PDF saved to:\n" + file.getAbsolutePath());
                },
                errMsg -> {
                    btnExport.setDisable(false);
                    showAlert(Alert.AlertType.WARNING, "Export Notice", errMsg);
                }
        );
    }

    @FXML
    void clickClearBtn(ActionEvent event) {
        cmbReportType.getSelectionModel().selectFirst();
        dpFrom.setDisable(false);
        dpTo.setDisable(false);
        dpFrom.setValue(LocalDate.now().withDayOfMonth(1));
        dpTo.setValue(LocalDate.now());
        tblReport.getItems().clear();
        lblTotalSales.setText("Rs. 0.00");
        lblTotalPurchases.setText("Rs. 0.00");
        lblNetProfit.setText("Rs. 0.00");
    }

    private boolean requiresDateRange(String reportType) {
        return REPORT_SALES.equals(reportType)
                || REPORT_PURCHASES.equals(reportType)
                || REPORT_ADJUSTMENTS.equals(reportType);
    }

    private boolean validateSelection(String reportType) {
        if (reportType == null || !TEMPLATE_MAP.containsKey(reportType)) {
            showAlert(Alert.AlertType.WARNING, "Warning", "Please select a Report Type.");
            return false;
        }
        if (requiresDateRange(reportType)) {
            LocalDate from = dpFrom.getValue();
            LocalDate to = dpTo.getValue();
            if (from == null || to == null) {
                showAlert(Alert.AlertType.WARNING, "Warning", "Please select both From and To dates.");
                return false;
            }
            if (from.isAfter(to)) {
                showAlert(Alert.AlertType.WARNING, "Warning", "'From' date cannot be after 'To' date.");
                return false;
            }
        }
        return true;
    }

    private Map<String, Object> buildReportParams(String reportType) {
        Map<String, Object> params = new HashMap<>();
        if (requiresDateRange(reportType)) {
            LocalDate from = dpFrom.getValue();
            LocalDate to = dpTo.getValue();
            params.put("FROM_DATE", Date.valueOf(from));
            params.put("TO_DATE", Date.valueOf(to));
            params.put("DATE_RANGE", from + " to " + to);
        }
        return params;
    }

    private void loadReportPreview() {
        String reportType = cmbReportType.getValue();
        if (!validateSelection(reportType)) {
            return;
        }

        LocalDate from = dpFrom.getValue() != null ? dpFrom.getValue() : LocalDate.now().withDayOfMonth(1);
        LocalDate to = dpTo.getValue() != null ? dpTo.getValue() : LocalDate.now();

        loadSummaryCards(from, to);

        List<ReportTbl> rows = new ArrayList<>();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            switch (reportType) {
                case REPORT_SALES -> loadSalesRows(conn, from, to, rows);
                case REPORT_PURCHASES -> loadPurchaseRows(conn, from, to, rows);
                case REPORT_STOCK -> loadStockRows(conn, rows);
                case REPORT_CUSTOMERS -> loadCustomerRows(conn, rows);
                case REPORT_ADJUSTMENTS -> loadAdjustmentRows(conn, from, to, rows);
                default -> {
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", "Unable to load report data: " + e.getMessage());
        }
        tblReport.setItems(FXCollections.observableArrayList(rows));
    }

    private void loadSummaryCards(LocalDate from, LocalDate to) {
        double totalSales = 0.0;
        double totalPurchases = 0.0;

        String salesSql = "SELECT COALESCE(SUM(net_amount), 0) AS total FROM sales WHERE DATE(sale_date) BETWEEN ? AND ?";
        String purchaseSql = "SELECT COALESCE(SUM(total_amount), 0) AS total FROM purchases WHERE purchase_date BETWEEN ? AND ?";

        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement ps = conn.prepareStatement(salesSql)) {
                ps.setDate(1, Date.valueOf(from));
                ps.setDate(2, Date.valueOf(to));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalSales = rs.getDouble("total");
                    }
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(purchaseSql)) {
                ps.setDate(1, Date.valueOf(from));
                ps.setDate(2, Date.valueOf(to));
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        totalPurchases = rs.getDouble("total");
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        double net = totalSales - totalPurchases;
        lblTotalSales.setText(String.format("Rs. %,.2f", totalSales));
        lblTotalPurchases.setText(String.format("Rs. %,.2f", totalPurchases));
        lblNetProfit.setText(String.format("Rs. %,.2f", net));
    }

    private void loadSalesRows(Connection conn, LocalDate from, LocalDate to, List<ReportTbl> rows) throws SQLException {
        String sql = "SELECT s.sale_id, DATE_FORMAT(s.sale_date, '%Y-%m-%d') AS dt, "
                + "CONCAT(COALESCE(c.name, 'Walk-in Customer'), ' (', s.payment_method, ')') AS descr, "
                + "COALESCE((SELECT SUM(sd.quantity) FROM sale_details sd WHERE sd.sale_id = s.sale_id), 0) AS qty, "
                + "s.net_amount "
                + "FROM sales s LEFT JOIN customers c ON s.customer_id = c.customer_id "
                + "WHERE DATE(s.sale_date) BETWEEN ? AND ? ORDER BY s.sale_date DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new ReportTbl(
                            rs.getString("sale_id"),
                            rs.getString("dt"),
                            rs.getString("descr"),
                            rs.getInt("qty"),
                            rs.getDouble("net_amount")
                    ));
                }
            }
        }
    }

    private void loadPurchaseRows(Connection conn, LocalDate from, LocalDate to, List<ReportTbl> rows) throws SQLException {
        String sql = "SELECT p.purchase_id, DATE_FORMAT(p.purchase_date, '%Y-%m-%d') AS dt, "
                + "CONCAT(s.company, ' - Inv: ', p.invoice_no) AS descr, "
                + "COALESCE(SUM(pd.quantity), 0) AS qty, p.total_amount "
                + "FROM purchases p "
                + "JOIN suppliers s ON p.supplier_id = s.supplier_id "
                + "LEFT JOIN purchase_details pd ON p.purchase_id = pd.purchase_id "
                + "WHERE p.purchase_date BETWEEN ? AND ? "
                + "GROUP BY p.purchase_id, p.purchase_date, s.company, p.invoice_no, p.total_amount "
                + "ORDER BY p.purchase_date DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new ReportTbl(
                            rs.getString("purchase_id"),
                            rs.getString("dt"),
                            rs.getString("descr"),
                            rs.getInt("qty"),
                            rs.getDouble("total_amount")
                    ));
                }
            }
        }
    }

    private void loadStockRows(Connection conn, List<ReportTbl> rows) throws SQLException {
        String sql = "SELECT COALESCE(NULLIF(p.barcode, ''), CONCAT('PRD-', LPAD(p.product_id, 3, '0'))) AS sku, "
                + "COALESCE(DATE_FORMAT(p.last_restocked, '%Y-%m-%d'), '-') AS dt, "
                + "CONCAT(p.product_name, ' [', c.category_name, ']') AS descr, "
                + "p.quantity, (p.buying_price * p.quantity) AS stock_val "
                + "FROM products p JOIN categories c ON p.category_id = c.category_id "
                + "ORDER BY p.quantity ASC, p.product_name ASC";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                rows.add(new ReportTbl(
                        rs.getString("sku"),
                        rs.getString("dt"),
                        rs.getString("descr"),
                        rs.getInt("quantity"),
                        rs.getDouble("stock_val")
                ));
            }
        }
    }

    private void loadCustomerRows(Connection conn, List<ReportTbl> rows) throws SQLException {
        String sql = "SELECT CONCAT('C', LPAD(customer_id, 3, '0')) AS ref_no, "
                + "contact AS dt, "
                + "CONCAT(name, COALESCE(CONCAT(' (', nic, ')'), '')) AS descr, "
                + "credit_balance "
                + "FROM customers ORDER BY credit_balance DESC, name ASC";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                rows.add(new ReportTbl(
                        rs.getString("ref_no"),
                        rs.getString("dt"),
                        rs.getString("descr"),
                        1,
                        rs.getDouble("credit_balance")
                ));
            }
        }
    }

    private void loadAdjustmentRows(Connection conn, LocalDate from, LocalDate to, List<ReportTbl> rows) throws SQLException {
        String sql = "SELECT CONCAT('ADJ-', sa.adjustment_id) AS ref_no, "
                + "DATE_FORMAT(sa.adjustment_date, '%Y-%m-%d') AS dt, "
                + "CONCAT(p.product_name, ' - ', sa.reason) AS descr, "
                + "sa.qty_change, (ABS(sa.qty_change) * sa.unit_cost) AS impact "
                + "FROM stock_adjustments sa JOIN products p ON sa.product_id = p.product_id "
                + "WHERE sa.adjustment_date BETWEEN ? AND ? "
                + "ORDER BY sa.adjustment_date DESC, sa.adjustment_id DESC";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new ReportTbl(
                            rs.getString("ref_no"),
                            rs.getString("dt"),
                            rs.getString("descr"),
                            rs.getInt("qty_change"),
                            rs.getDouble("impact")
                    ));
                }
            }
        }
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.show();
    }
}