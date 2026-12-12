package lk.ijse.disanayaka_store.controller;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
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
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import lk.ijse.disanayaka_store.db.DBConnection;
import lk.ijse.disanayaka_store.model.Product;
import lk.ijse.disanayaka_store.model.tables.SaleCartTbl;
import java.util.HashMap;
import lk.ijse.disanayaka_store.util.ReportUtil;

public class SalesController implements Initializable {

    @FXML private Label lblSaleId;
    @FXML private Label lblDate;
    @FXML private TextField txtBarcode;
    @FXML private ComboBox<String> cmbProduct;
    @FXML private TextField txtUnitPrice;
    @FXML private TextField txtAvailableQty;
    @FXML private TextField txtQty;

    @FXML private TableView<SaleCartTbl> tblCart;
    @FXML private TableColumn<SaleCartTbl, Integer> colProductId;
    @FXML private TableColumn<SaleCartTbl, String> colProductName;
    @FXML private TableColumn<SaleCartTbl, Double> colUnitPrice;
    @FXML private TableColumn<SaleCartTbl, Integer> colQty;
    @FXML private TableColumn<SaleCartTbl, Double> colTotal;

    @FXML private ComboBox<String> cmbCustomer;
    @FXML private ComboBox<String> cmbPaymentMethod;
    @FXML private Label lblSubTotal;
    @FXML private TextField txtDiscount;
    @FXML private Label lblNetTotal;
    @FXML private TextField txtPaidAmount;
    @FXML private Label lblBalance;

    private final Map<String, Product> productLabelMap = new LinkedHashMap<>();
    private final Map<String, Product> barcodeMap = new LinkedHashMap<>();
    private final Map<String, Integer> customerMap = new LinkedHashMap<>();

    private final ObservableList<SaleCartTbl> cartList = FXCollections.observableArrayList();
    private final String PRICE_REGEX = "^\\d{1,8}(\\.\\d{1,2})?$";
    private final String NUMBER_REGEX = "^\\d{1,6}$";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));

        colProductId.setCellValueFactory(new PropertyValueFactory<>("productId"));
        colProductName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colUnitPrice.setCellValueFactory(new PropertyValueFactory<>("unitPrice"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("qty"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));

        tblCart.setItems(cartList);

        cmbPaymentMethod.setItems(FXCollections.observableArrayList("CASH", "CARD", "CREDIT"));
        cmbPaymentMethod.getSelectionModel().selectFirst();

        cmbProduct.setOnAction(e -> {
            String selected = cmbProduct.getValue();
            if (selected != null && productLabelMap.containsKey(selected)) {
                Product p = productLabelMap.get(selected);
                txtUnitPrice.setText(String.format("%.2f", p.getSellingPrice()));
                txtAvailableQty.setText(String.valueOf(p.getQuantity()));
                if (txtQty.getText().trim().isEmpty()) {
                    txtQty.setText("1");
                }
            } else {
                txtUnitPrice.clear();
                txtAvailableQty.clear();
            }
        });

        txtDiscount.textProperty().addListener((obs, oldV, newV) -> recalculateTotals());
        txtPaidAmount.textProperty().addListener((obs, oldV, newV) -> recalculateTotals());

        generateNextSaleId();
        loadProducts();
        loadCustomers();
    }

    private void generateNextSaleId() {
        String query = "SELECT sale_id FROM sales ORDER BY sale_id DESC LIMIT 1";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                if (rs.next()) {
                    String lastId = rs.getString("sale_id");
                    int num = Integer.parseInt(lastId.replaceAll("\\D+", "")) + 1;
                    lblSaleId.setText(String.format("S%03d", num));
                } else {
                    lblSaleId.setText("S001");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            lblSaleId.setText("S001");
        }
    }

    private void loadProducts() {
        productLabelMap.clear();
        barcodeMap.clear();
        String query = "SELECT * FROM products ORDER BY product_name";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                while (rs.next()) {
                    Product p = new Product(
                            rs.getInt("product_id"),
                            rs.getString("product_name"),
                            rs.getInt("category_id"),
                            rs.getString("barcode"),
                            rs.getDouble("buying_price"),
                            rs.getDouble("selling_price"),
                            rs.getInt("quantity"),
                            rs.getInt("reorder_level")
                    );
                    String label = p.getProductId() + " - " + p.getName();
                    productLabelMap.put(label, p);
                    if (p.getBarcode() != null && !p.getBarcode().isEmpty()) {
                        barcodeMap.put(p.getBarcode(), p);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        cmbProduct.setItems(FXCollections.observableArrayList(productLabelMap.keySet()));
    }

    private void loadCustomers() {
        customerMap.clear();
        customerMap.put("0 - Walk-in Customer", 0);
        String query = "SELECT customer_id, name FROM customers ORDER BY name";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                while (rs.next()) {
                    int id = rs.getInt("customer_id");
                    customerMap.put(id + " - " + rs.getString("name"), id);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        cmbCustomer.setItems(FXCollections.observableArrayList(customerMap.keySet()));
        cmbCustomer.getSelectionModel().selectFirst();
    }

    @FXML
    void onBarcodeEnter(ActionEvent event) {
        String code = txtBarcode.getText().trim();
        if (code.isEmpty()) return;

        Product p = barcodeMap.get(code);
        if (p == null) {
            new Alert(Alert.AlertType.WARNING, "Product not found for barcode: " + code).show();
            txtBarcode.selectAll();
            return;
        }
        cmbProduct.setValue(p.getProductId() + " - " + p.getName());
        txtQty.setText("1");
        clickAddToCart(null);
        txtBarcode.clear();
        txtBarcode.requestFocus();
    }

    @FXML
    void clickAddToCart(ActionEvent event) {
        String selected = cmbProduct.getValue();
        String qtyStr = txtQty.getText().trim();

        if (selected == null || !productLabelMap.containsKey(selected)) {
            new Alert(Alert.AlertType.WARNING, "Please select a Product").show();
            return;
        }
        if (!qtyStr.matches(NUMBER_REGEX) || Integer.parseInt(qtyStr) <= 0) {
            new Alert(Alert.AlertType.WARNING, "Enter a valid Quantity").show();
            return;
        }

        Product p = productLabelMap.get(selected);
        int reqQty = Integer.parseInt(qtyStr);

        int alreadyInCart = 0;
        SaleCartTbl existingItem = null;
        for (SaleCartTbl item : cartList) {
            if (item.getProductId() == p.getProductId()) {
                alreadyInCart = item.getQty();
                existingItem = item;
                break;
            }
        }

        if (alreadyInCart + reqQty > p.getQuantity()) {
            new Alert(Alert.AlertType.WARNING,
                    "Insufficient stock! Available: " + p.getQuantity()).show();
            return;
        }

        if (existingItem != null) {
            int newQty = alreadyInCart + reqQty;
            existingItem.setQty(newQty);
            existingItem.setTotal(p.getSellingPrice() * newQty);
            tblCart.refresh();
        } else {
            cartList.add(new SaleCartTbl(
                    p.getProductId(), p.getName(), p.getBuyingPrice(),
                    p.getSellingPrice(), reqQty, p.getSellingPrice() * reqQty
            ));
        }

        cmbProduct.setValue(null);
        txtUnitPrice.clear();
        txtAvailableQty.clear();
        txtQty.clear();
        recalculateTotals();
    }

    @FXML
    void clickRemoveItem(ActionEvent event) {
        SaleCartTbl selected = tblCart.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Select an item to remove").show();
            return;
        }
        cartList.remove(selected);
        recalculateTotals();
    }

    @FXML
    void clickClearCart(ActionEvent event) {
        cartList.clear();
        cmbCustomer.getSelectionModel().selectFirst();
        cmbPaymentMethod.getSelectionModel().selectFirst();
        txtDiscount.clear();
        txtPaidAmount.clear();
        recalculateTotals();
    }

    private double getSubTotal() {
        double sum = 0;
        for (SaleCartTbl item : cartList) {
            sum += item.getTotal();
        }
        return sum;
    }

    private void recalculateTotals() {
        double subTotal = getSubTotal();
        lblSubTotal.setText(String.format("Rs. %.2f", subTotal));

        String discStr = txtDiscount.getText().trim();
        double discount = discStr.matches(PRICE_REGEX) ? Double.parseDouble(discStr) : 0.0;
        if (discount > subTotal) discount = subTotal;

        double netTotal = subTotal - discount;
        lblNetTotal.setText(String.format("Rs. %.2f", netTotal));

        String paidStr = txtPaidAmount.getText().trim();
        double paid = paidStr.matches(PRICE_REGEX) ? Double.parseDouble(paidStr) : 0.0;
        double balance = paid - netTotal;
        lblBalance.setText(String.format("Rs. %.2f", balance));
    }

    @FXML
    void clickCompleteSale(ActionEvent event) {
        if (cartList.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Cart is empty! Add items first.").show();
            return;
        }

        String customerLabel = cmbCustomer.getValue();
        int customerId = (customerLabel != null && customerMap.containsKey(customerLabel))
                ? customerMap.get(customerLabel) : 0;
        String payMethod = cmbPaymentMethod.getValue();

        double subTotal = getSubTotal();
        String discStr = txtDiscount.getText().trim().isEmpty() ? "0.00" : txtDiscount.getText().trim();
        if (!discStr.matches(PRICE_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Discount amount").show();
            return;
        }
        double discount = Double.parseDouble(discStr);
        if (discount > subTotal) {
            new Alert(Alert.AlertType.WARNING, "Discount cannot exceed Sub Total").show();
            return;
        }
        double netTotal = subTotal - discount;

        String paidStr = txtPaidAmount.getText().trim().isEmpty() ? "0.00" : txtPaidAmount.getText().trim();
        if (!paidStr.matches(PRICE_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Paid Amount").show();
            return;
        }
        double paidAmount = Double.parseDouble(paidStr);

        if ("CREDIT".equals(payMethod) && customerId == 0) {
            new Alert(Alert.AlertType.WARNING, "Please select a registered Customer for Credit sales!").show();
            return;
        }
        if (!"CREDIT".equals(payMethod) && paidAmount < netTotal) {
            new Alert(Alert.AlertType.WARNING, "Paid amount is less than Net Total!").show();
            return;
        }
        if ("CREDIT".equals(payMethod) && paidAmount > netTotal) {
            new Alert(Alert.AlertType.WARNING, "Paid amount cannot exceed Net Total on Credit sale!").show();
            return;
        }

        double balanceAmount = "CREDIT".equals(payMethod)
                ? (netTotal - paidAmount)
                : (paidAmount - netTotal);

        String saleId = lblSaleId.getText();
        Connection conn = null;

        try {
            conn = DBConnection.getInstance().getConnection();
            conn.setAutoCommit(false);

            String insertSale = "INSERT INTO sales "
                    + "(sale_id, customer_id, user_id, sale_date, total_amount, discount, net_amount, paid_amount, balance_amount, payment_method) "
                    + "VALUES (?, ?, ?, NOW(), ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(insertSale)) {
                pstmt.setString(1, saleId);
                if (customerId == 0) pstmt.setNull(2, Types.INTEGER);
                else pstmt.setInt(2, customerId);
                pstmt.setInt(3, LogingController.loggedUserId);
                pstmt.setDouble(4, subTotal);
                pstmt.setDouble(5, discount);
                pstmt.setDouble(6, netTotal);
                pstmt.setDouble(7, paidAmount);
                pstmt.setDouble(8, balanceAmount);
                pstmt.setString(9, payMethod);
                pstmt.executeUpdate();
            }

            String insertDetail = "INSERT INTO sale_details (sale_id, product_id, buying_price, unit_price, quantity, total) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
            String updateStock = "UPDATE products SET quantity = quantity - ? WHERE product_id = ?";

            try (PreparedStatement detailStmt = conn.prepareStatement(insertDetail);
                 PreparedStatement stockStmt = conn.prepareStatement(updateStock)) {
                for (SaleCartTbl item : cartList) {
                    detailStmt.setString(1, saleId);
                    detailStmt.setInt(2, item.getProductId());
                    detailStmt.setDouble(3, item.getBuyingPrice());
                    detailStmt.setDouble(4, item.getUnitPrice());
                    detailStmt.setInt(5, item.getQty());
                    detailStmt.setDouble(6, item.getTotal());
                    detailStmt.addBatch();

                    stockStmt.setInt(1, item.getQty());
                    stockStmt.setInt(2, item.getProductId());
                    stockStmt.addBatch();
                }
                detailStmt.executeBatch();
                stockStmt.executeBatch();
            }

            if ("CREDIT".equals(payMethod) && balanceAmount > 0) {
                try (PreparedStatement creditStmt = conn.prepareStatement(
                        "UPDATE customers SET credit_balance = credit_balance + ? WHERE customer_id = ?")) {
                    creditStmt.setDouble(1, balanceAmount);
                    creditStmt.setInt(2, customerId);
                    creditStmt.executeUpdate();
                }
            }

            conn.commit();

            showReceiptPopup(saleId, customerLabel, payMethod, subTotal, discount, netTotal, paidAmount, balanceAmount);

            clickClearCart(null);
            generateNextSaleId();
            loadProducts();

        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to complete sale!").show();
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ex) { ex.printStackTrace(); }
            }
        }
    }

        private void showReceiptPopup(String saleId, String customerLabel, String payMethod,
                                  double subTotal, double discount, double netTotal,
                                  double paidAmount, double balanceAmount) {
        new Alert(Alert.AlertType.INFORMATION,
                String.format("Sale %s completed! Net Total: Rs. %,.2f", saleId, netTotal)).show();

        Map<String, Object> params = new HashMap<>();
        params.put("SALE_ID", saleId);
        ReportUtil.viewReportAsync("sales_receipt", params, "Invoice - " + saleId);
    }

    
}

