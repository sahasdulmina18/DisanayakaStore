package lk.ijse.disanayaka_store.controller;

import java.net.URL;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import lk.ijse.disanayaka_store.db.DBConnection;
import lk.ijse.disanayaka_store.model.tables.PurchaseCartTbl;

public class PurchaseController implements Initializable {

    @FXML private Label lblPurchaseId;
    @FXML private Label lblDate;
    @FXML private ComboBox<String> cmbSupplier;
    @FXML private TextField txtSupplierName;
    @FXML private TextField txtInvoiceNo;
    @FXML private DatePicker dpPurchaseDate;

    @FXML private ComboBox<String> cmbProduct;
    @FXML private TextField txtUnitCost;
    @FXML private TextField txtQuantity;

    @FXML private TableView<PurchaseCartTbl> tblPurchase;
    @FXML private TableColumn<PurchaseCartTbl, Integer> colProductId;
    @FXML private TableColumn<PurchaseCartTbl, String> colProductName;
    @FXML private TableColumn<PurchaseCartTbl, Double> colUnitCost;
    @FXML private TableColumn<PurchaseCartTbl, Integer> colQty;
    @FXML private TableColumn<PurchaseCartTbl, Double> colTotal;

    @FXML private Label lblGrandTotal;

    private final Map<String, Integer> supplierIdMap = new LinkedHashMap<>();
    private final Map<String, String> supplierContactNameMap = new LinkedHashMap<>();
    private final Map<String, Integer> productIdMap = new LinkedHashMap<>();
    private final Map<Integer, String> productNameMap = new LinkedHashMap<>();
    private final Map<Integer, Double> productBuyPriceMap = new LinkedHashMap<>();

    private final ObservableList<PurchaseCartTbl> cartList = FXCollections.observableArrayList();

    private final String PRICE_REGEX = "^\\d{1,8}(\\.\\d{1,2})?$";
    private final String NUMBER_REGEX = "^\\d{1,6}$";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
        dpPurchaseDate.setValue(LocalDate.now());

        colProductId.setCellValueFactory(new PropertyValueFactory<>("productId"));
        colProductName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colUnitCost.setCellValueFactory(new PropertyValueFactory<>("unitCost"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("qty"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));

        tblPurchase.setItems(cartList);

        cmbSupplier.setOnAction(e -> {
            String selected = cmbSupplier.getValue();
            if (selected != null) {
                txtSupplierName.setText(supplierContactNameMap.get(selected));
            } else {
                txtSupplierName.clear();
            }
        });

        cmbProduct.setOnAction(e -> {
            String selected = cmbProduct.getValue();
            if (selected != null) {
                int pid = productIdMap.get(selected);
                txtUnitCost.setText(String.format("%.2f", productBuyPriceMap.get(pid)));
            } else {
                txtUnitCost.clear();
            }
        });

        generateNextPurchaseId();
        loadSuppliers();
        loadProducts();
    }

    private void generateNextPurchaseId() {
        String query = "SELECT purchase_id FROM purchases ORDER BY purchase_id DESC LIMIT 1";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                if (rs.next()) {
                    String lastId = rs.getString("purchase_id");
                    int num = Integer.parseInt(lastId.replaceAll("\\D+", "")) + 1;
                    lblPurchaseId.setText(String.format("PU%03d", num));
                } else {
                    lblPurchaseId.setText("PU001");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            lblPurchaseId.setText("PU001");
        }
    }

    private void loadSuppliers() {
        supplierIdMap.clear();
        supplierContactNameMap.clear();
        String query = "SELECT supplier_id, name, company FROM suppliers ORDER BY company";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                while (rs.next()) {
                    int id = rs.getInt("supplier_id");
                    String label = id + " - " + rs.getString("company");
                    supplierIdMap.put(label, id);
                    supplierContactNameMap.put(label, rs.getString("name"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        cmbSupplier.setItems(FXCollections.observableArrayList(supplierIdMap.keySet()));
    }

    private void loadProducts() {
        productIdMap.clear();
        productNameMap.clear();
        productBuyPriceMap.clear();
        String query = "SELECT product_id, product_name, buying_price FROM products ORDER BY product_name";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                while (rs.next()) {
                    int id = rs.getInt("product_id");
                    String name = rs.getString("product_name");
                    String label = id + " - " + name;
                    productIdMap.put(label, id);
                    productNameMap.put(id, name);
                    productBuyPriceMap.put(id, rs.getDouble("buying_price"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        cmbProduct.setItems(FXCollections.observableArrayList(productIdMap.keySet()));
    }

    @FXML
    void clickAddToCart(ActionEvent event) {
        String selectedProduct = cmbProduct.getValue();
        String costStr = txtUnitCost.getText().trim();
        String qtyStr = txtQuantity.getText().trim();

        if (selectedProduct == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a Product").show();
            return;
        }
        if (!costStr.matches(PRICE_REGEX) || Double.parseDouble(costStr) <= 0) {
            new Alert(Alert.AlertType.WARNING, "Invalid Unit Cost").show();
            return;
        }
        if (!qtyStr.matches(NUMBER_REGEX) || Integer.parseInt(qtyStr) <= 0) {
            new Alert(Alert.AlertType.WARNING, "Invalid Quantity").show();
            return;
        }

        int productId = productIdMap.get(selectedProduct);
        String productName = productNameMap.get(productId);
        double unitCost = Double.parseDouble(costStr);
        int qty = Integer.parseInt(qtyStr);

        for (PurchaseCartTbl item : cartList) {
            if (item.getProductId() == productId) {
                int newQty = item.getQty() + qty;
                item.setUnitCost(unitCost);
                item.setQty(newQty);
                item.setTotal(unitCost * newQty);
                tblPurchase.refresh();
                updateGrandTotal();
                clearItemInputs();
                return;
            }
        }

        cartList.add(new PurchaseCartTbl(productId, productName, unitCost, qty, unitCost * qty));
        updateGrandTotal();
        clearItemInputs();
    }

    @FXML
    void clickRemoveItem(ActionEvent event) {
        PurchaseCartTbl selected = tblPurchase.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Select an item from the table to remove").show();
            return;
        }
        cartList.remove(selected);
        updateGrandTotal();
    }

    @FXML
    void clickClearBtn(ActionEvent event) {
        cartList.clear();
        cmbSupplier.setValue(null);
        txtSupplierName.clear();
        txtInvoiceNo.clear();
        dpPurchaseDate.setValue(LocalDate.now());
        clearItemInputs();
        updateGrandTotal();
    }

    @FXML
    void clickPlacePurchase(ActionEvent event) {
        String selectedSupplier = cmbSupplier.getValue();
        String invoiceNo = txtInvoiceNo.getText().trim();
        LocalDate purchaseDate = dpPurchaseDate.getValue();

        if (selectedSupplier == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a Supplier").show();
            return;
        }
        if (invoiceNo.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please enter Supplier Invoice No").show();
            return;
        }
        if (purchaseDate == null) {
            new Alert(Alert.AlertType.WARNING, "Please select Purchase Date").show();
            return;
        }
        if (cartList.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Add at least one item to the purchase list").show();
            return;
        }

        String purchaseId = lblPurchaseId.getText();
        int supplierId = supplierIdMap.get(selectedSupplier);
        double grandTotal = calculateGrandTotal();

        Connection conn = null;
        try {
            conn = DBConnection.getInstance().getConnection();
            conn.setAutoCommit(false);

            String insertPurchase = "INSERT INTO purchases (purchase_id, supplier_id, invoice_no, purchase_date, total_amount) "
                    + "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(insertPurchase)) {
                pstmt.setString(1, purchaseId);
                pstmt.setInt(2, supplierId);
                pstmt.setString(3, invoiceNo);
                pstmt.setDate(4, Date.valueOf(purchaseDate));
                pstmt.setDouble(5, grandTotal);
                pstmt.executeUpdate();
            }

            String insertDetail = "INSERT INTO purchase_details (purchase_id, product_id, unit_cost, quantity, total) "
                    + "VALUES (?, ?, ?, ?, ?)";
            String updateProduct = "UPDATE products SET quantity = quantity + ?, buying_price = ?, last_restocked = ? "
                    + "WHERE product_id = ?";

            try (PreparedStatement detailStmt = conn.prepareStatement(insertDetail);
                 PreparedStatement prodStmt = conn.prepareStatement(updateProduct)) {

                for (PurchaseCartTbl item : cartList) {
                    detailStmt.setString(1, purchaseId);
                    detailStmt.setInt(2, item.getProductId());
                    detailStmt.setDouble(3, item.getUnitCost());
                    detailStmt.setInt(4, item.getQty());
                    detailStmt.setDouble(5, item.getTotal());
                    detailStmt.addBatch();

                    prodStmt.setInt(1, item.getQty());
                    prodStmt.setDouble(2, item.getUnitCost());
                    prodStmt.setDate(3, Date.valueOf(purchaseDate));
                    prodStmt.setInt(4, item.getProductId());
                    prodStmt.addBatch();
                }
                detailStmt.executeBatch();
                prodStmt.executeBatch();
            }

            conn.commit();

            new Alert(Alert.AlertType.INFORMATION,
                    "Purchase " + purchaseId + " recorded and stock updated!").show();
            clickClearBtn(null);
            generateNextPurchaseId();
            loadProducts();

        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to save purchase!").show();
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ex) { ex.printStackTrace(); }
            }
        }
    }

    private void clearItemInputs() {
        cmbProduct.setValue(null);
        txtUnitCost.clear();
        txtQuantity.clear();
    }

    private double calculateGrandTotal() {
        double sum = 0;
        for (PurchaseCartTbl item : cartList) {
            sum += item.getTotal();
        }
        return sum;
    }

    private void updateGrandTotal() {
        lblGrandTotal.setText(String.format("Rs. %.2f", calculateGrandTotal()));
    }
}
