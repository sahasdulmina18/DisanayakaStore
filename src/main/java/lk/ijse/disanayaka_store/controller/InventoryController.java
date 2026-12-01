package lk.ijse.disanayaka_store.controller;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import lk.ijse.disanayaka_store.db.DBConnection;
import lk.ijse.disanayaka_store.model.tables.InventoryTbl;

public class InventoryController implements Initializable {

    @FXML private Button btnRecord;
    @FXML private ComboBox<String> cmbProduct;
    @FXML private ComboBox<String> cmbReason;
    @FXML private TableColumn<InventoryTbl, String> colDescription;
    @FXML private TableColumn<InventoryTbl, String> colHealth;
    @FXML private TableColumn<InventoryTbl, Integer> colReorder;
    @FXML private TableColumn<InventoryTbl, String> colRestocked;
    @FXML private TableColumn<InventoryTbl, String> colSku;
    @FXML private TableColumn<InventoryTbl, Integer> colStock;
    @FXML private Label lblDate;
    @FXML private Label lblLowStock;
    @FXML private Label lblSpoilage;
    @FXML private Label lblStockValue;
    @FXML private TableView<InventoryTbl> tblInventory;
    @FXML private TextField txtNotes;
    @FXML private TextField txtQuantity;

    private final Map<String, Integer> productMap = new LinkedHashMap<>();
    private final String QTY_REGEX = "^[+-]?\\d{1,6}$";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));

        colSku.setCellValueFactory(new PropertyValueFactory<>("sku"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("description"));
        colStock.setCellValueFactory(new PropertyValueFactory<>("stock"));
        colReorder.setCellValueFactory(new PropertyValueFactory<>("reorder"));
        colRestocked.setCellValueFactory(new PropertyValueFactory<>("restocked"));
        colHealth.setCellValueFactory(new PropertyValueFactory<>("health"));

        cmbReason.setItems(FXCollections.observableArrayList(
                "Spoilage / Wastage",
                "Damaged Stock",
                "Expired Items",
                "Stock Count Correction (+)",
                "Stock Count Correction (-)",
                "Returned to Supplier"
        ));

        loadProducts();
        loadSummaryCards();
        loadInventoryTable();
    }

    private void loadProducts() {
        productMap.clear();
        String query = "SELECT product_id, product_name FROM products ORDER BY product_name";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                while (rs.next()) {
                    int id = rs.getInt("product_id");
                    String label = id + " - " + rs.getString("product_name");
                    productMap.put(label, id);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to load products!").show();
        }
        cmbProduct.setItems(FXCollections.observableArrayList(productMap.keySet()));
    }

    private void loadSummaryCards() {
        try {
            Connection conn = DBConnection.getInstance().getConnection();

            String valQuery = "SELECT COALESCE(SUM(buying_price * quantity), 0) AS total_val, "
                    + "COALESCE(SUM(CASE WHEN quantity <= reorder_level THEN 1 ELSE 0 END), 0) AS low_count "
                    + "FROM products";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(valQuery)) {
                if (rs.next()) {
                    lblStockValue.setText(String.format("Rs. %,.2f", rs.getDouble("total_val")));
                    lblLowStock.setText(rs.getInt("low_count") + " Items");
                }
            }

            String spoilQuery = "SELECT COALESCE(SUM(ABS(qty_change) * unit_cost), 0) AS spoilage_val "
                    + "FROM stock_adjustments "
                    + "WHERE qty_change < 0 "
                    + "AND MONTH(adjustment_date) = MONTH(CURRENT_DATE) "
                    + "AND YEAR(adjustment_date) = YEAR(CURRENT_DATE)";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(spoilQuery)) {
                if (rs.next()) {
                    lblSpoilage.setText(String.format("Rs. %,.2f", rs.getDouble("spoilage_val")));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadInventoryTable() {
        List<InventoryTbl> list = new ArrayList<>();
        String query = "SELECT product_id, barcode, product_name, quantity, reorder_level, last_restocked "
                + "FROM products ORDER BY quantity ASC, product_id ASC";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                while (rs.next()) {
                    int id = rs.getInt("product_id");
                    String barcode = rs.getString("barcode");
                    String sku = (barcode != null && !barcode.isEmpty())
                            ? barcode
                            : String.format("PRD-%03d", id);

                    int qty = rs.getInt("quantity");
                    int reorder = rs.getInt("reorder_level");
                    String restocked = rs.getString("last_restocked") == null ? "-" : rs.getString("last_restocked");

                    String health;
                    if (qty == 0) {
                        health = "Out of Stock";
                    } else if (qty <= reorder) {
                        health = "Low Stock";
                    } else {
                        health = "Healthy";
                    }

                    list.add(new InventoryTbl(sku, rs.getString("product_name"), qty, reorder, restocked, health));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to load inventory data!").show();
        }
        tblInventory.setItems(FXCollections.observableArrayList(list));
    }

    @FXML
    void clickRecordAdjustment(ActionEvent event) {
        String selectedProduct = cmbProduct.getValue();
        String reason = cmbReason.getValue();
        String qtyText = txtQuantity.getText().trim();
        String notes = txtNotes.getText().trim();

        if (selectedProduct == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a Product").show();
            return;
        }
        if (reason == null) {
            new Alert(Alert.AlertType.WARNING, "Please select an Adjustment Reason").show();
            return;
        }
        if (!qtyText.matches(QTY_REGEX) || Integer.parseInt(qtyText) == 0) {
            new Alert(Alert.AlertType.WARNING, "Enter a valid non-zero quantity").show();
            return;
        }

        int productId = productMap.get(selectedProduct);
        int rawQty = Integer.parseInt(qtyText);

        int qtyChange;
        if (reason.equals("Stock Count Correction (+)")) {
            qtyChange = Math.abs(rawQty);
        } else {
            qtyChange = -Math.abs(rawQty);
        }

        Connection conn = null;
        try {
            conn = DBConnection.getInstance().getConnection();

            int currentQty = 0;
            double buyingPrice = 0.0;
            try (PreparedStatement checkStmt = conn.prepareStatement(
                    "SELECT quantity, buying_price FROM products WHERE product_id = ?")) {
                checkStmt.setInt(1, productId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next()) {
                        currentQty = rs.getInt("quantity");
                        buyingPrice = rs.getDouble("buying_price");
                    }
                }
            }

            if (currentQty + qtyChange < 0) {
                new Alert(Alert.AlertType.WARNING,
                        "Insufficient stock! Available quantity: " + currentQty).show();
                return;
            }

            conn.setAutoCommit(false);

            String insertAdj = "INSERT INTO stock_adjustments "
                    + "(product_id, reason, qty_change, unit_cost, notes, adjustment_date) "
                    + "VALUES (?, ?, ?, ?, ?, CURRENT_DATE)";
            try (PreparedStatement pstmt1 = conn.prepareStatement(insertAdj)) {
                pstmt1.setInt(1, productId);
                pstmt1.setString(2, reason);
                pstmt1.setInt(3, qtyChange);
                pstmt1.setDouble(4, buyingPrice);
                pstmt1.setString(5, notes.isEmpty() ? null : notes);
                pstmt1.executeUpdate();
            }

            String updateStock = "UPDATE products SET quantity = quantity + ? WHERE product_id = ?";
            try (PreparedStatement pstmt2 = conn.prepareStatement(updateStock)) {
                pstmt2.setInt(1, qtyChange);
                pstmt2.setInt(2, productId);
                pstmt2.executeUpdate();
            }

            conn.commit();

            new Alert(Alert.AlertType.INFORMATION, "Stock adjustment recorded successfully!").show();
            cmbProduct.setValue(null);
            cmbReason.setValue(null);
            txtQuantity.clear();
            txtNotes.clear();

            loadSummaryCards();
            loadInventoryTable();

        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to record adjustment!").show();
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ex) { ex.printStackTrace(); }
            }
        }
    }
}