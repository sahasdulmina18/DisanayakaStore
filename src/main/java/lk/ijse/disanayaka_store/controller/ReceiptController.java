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
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import lk.ijse.disanayaka_store.db.DBConnection;
import lk.ijse.disanayaka_store.model.tables.ReceiptTbl;
import java.util.HashMap;
import lk.ijse.disanayaka_store.util.ReportUtil;

public class ReceiptController implements Initializable {

    @FXML private Label lblReceiptId;
    @FXML private Label lblDate;
    @FXML private ComboBox<String> cmbSearchType;
    @FXML private TextField txtSearch;

    @FXML private ComboBox<String> cmbCustomer;
    @FXML private TextField txtCustomerName;
    @FXML private TextField txtOutstanding;
    @FXML private ComboBox<String> cmbPaymentMethod;
    @FXML private TextField txtAmount;
    @FXML private TextField txtBalanceAfter;
    @FXML private TextField txtNotes;

    @FXML private TableView<ReceiptTbl> tblReceipts;
    @FXML private TableColumn<ReceiptTbl, String> colReceiptId;
    @FXML private TableColumn<ReceiptTbl, String> colCustomer;
    @FXML private TableColumn<ReceiptTbl, String> colDate;
    @FXML private TableColumn<ReceiptTbl, String> colMethod;
    @FXML private TableColumn<ReceiptTbl, Double> colAmount;

    private final Map<String, Integer> customerIdMap = new LinkedHashMap<>();
    private final Map<String, String> customerNameMap = new LinkedHashMap<>();
    private final Map<String, Double> customerCreditMap = new LinkedHashMap<>();

    private static final String SEARCH_BY_ID = "By Receipt ID";
    private static final String SEARCH_BY_CUSTOMER = "By Customer Name";
    private final String PRICE_REGEX = "^\\d{1,8}(\\.\\d{1,2})?$";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));

        colReceiptId.setCellValueFactory(new PropertyValueFactory<>("receiptId"));
        colCustomer.setCellValueFactory(new PropertyValueFactory<>("customer"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colMethod.setCellValueFactory(new PropertyValueFactory<>("method"));
        colAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));

        cmbSearchType.setItems(FXCollections.observableArrayList(SEARCH_BY_ID, SEARCH_BY_CUSTOMER));
        cmbSearchType.getSelectionModel().selectFirst();

        cmbPaymentMethod.setItems(FXCollections.observableArrayList("CASH", "CARD", "BANK TRANSFER"));
        cmbPaymentMethod.getSelectionModel().selectFirst();

        cmbCustomer.setOnAction(e -> {
            String selected = cmbCustomer.getValue();
            if (selected != null) {
                txtCustomerName.setText(customerNameMap.get(selected));
                double credit = customerCreditMap.get(selected);
                txtOutstanding.setText(String.format("%.2f", credit));
                calculateBalanceAfter();
            } else {
                txtCustomerName.clear();
                txtOutstanding.clear();
                txtBalanceAfter.clear();
            }
        });

        txtAmount.textProperty().addListener((obs, oldV, newV) -> calculateBalanceAfter());

        generateNextReceiptId();
        loadCustomers();
        loadReceiptTable();
    }

    private void generateNextReceiptId() {
        String query = "SELECT receipt_id FROM receipts ORDER BY receipt_id DESC LIMIT 1";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                if (rs.next()) {
                    String lastId = rs.getString("receipt_id");
                    int num = Integer.parseInt(lastId.replaceAll("\\D+", "")) + 1;
                    lblReceiptId.setText(String.format("R%03d", num));
                } else {
                    lblReceiptId.setText("R001");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            lblReceiptId.setText("R001");
        }
    }

    private void loadCustomers() {
        customerIdMap.clear();
        customerNameMap.clear();
        customerCreditMap.clear();
        String query = "SELECT customer_id, name, credit_balance FROM customers ORDER BY name";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                while (rs.next()) {
                    int id = rs.getInt("customer_id");
                    String name = rs.getString("name");
                    String label = id + " - " + name;
                    customerIdMap.put(label, id);
                    customerNameMap.put(label, name);
                    customerCreditMap.put(label, rs.getDouble("credit_balance"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        cmbCustomer.setItems(FXCollections.observableArrayList(customerIdMap.keySet()));
    }

    private void calculateBalanceAfter() {
        String outStr = txtOutstanding.getText().trim();
        String amtStr = txtAmount.getText().trim();
        if (outStr.isEmpty() || !amtStr.matches(PRICE_REGEX)) {
            txtBalanceAfter.setText(outStr);
            return;
        }
        double outstanding = Double.parseDouble(outStr);
        double paid = Double.parseDouble(amtStr);
        double after = Math.max(0.0, outstanding - paid);
        txtBalanceAfter.setText(String.format("%.2f", after));
    }

    @FXML
    void clickSaveReceipt(ActionEvent event) {
        String selectedCustomer = cmbCustomer.getValue();
        String method = cmbPaymentMethod.getValue();
        String amtStr = txtAmount.getText().trim();
        String notes = txtNotes.getText().trim();

        if (selectedCustomer == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a Customer").show();
            return;
        }
        if (method == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a Payment Method").show();
            return;
        }
        if (!amtStr.matches(PRICE_REGEX) || Double.parseDouble(amtStr) <= 0) {
            new Alert(Alert.AlertType.WARNING, "Enter a valid Amount Paid").show();
            return;
        }

        double outstanding = Double.parseDouble(txtOutstanding.getText().trim());
        double amountPaid = Double.parseDouble(amtStr);

        if (amountPaid > outstanding) {
            new Alert(Alert.AlertType.WARNING, "Amount paid cannot exceed outstanding balance!").show();
            return;
        }

        double balanceAfter = outstanding - amountPaid;
        int customerId = customerIdMap.get(selectedCustomer);
        String receiptId = lblReceiptId.getText();

        Connection conn = null;
        try {
            conn = DBConnection.getInstance().getConnection();
            conn.setAutoCommit(false);

            String insertSql = "INSERT INTO receipts (receipt_id, customer_id, receipt_date, payment_method, amount_paid, balance_after, notes) "
                    + "VALUES (?, ?, CURRENT_DATE, ?, ?, ?, ?)";
            try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                pstmt.setString(1, receiptId);
                pstmt.setInt(2, customerId);
                pstmt.setString(3, method);
                pstmt.setDouble(4, amountPaid);
                pstmt.setDouble(5, balanceAfter);
                pstmt.setString(6, notes.isEmpty() ? null : notes);
                pstmt.executeUpdate();
            }

            String updateCustSql = "UPDATE customers SET credit_balance = ? WHERE customer_id = ?";
            try (PreparedStatement pstmt2 = conn.prepareStatement(updateCustSql)) {
                pstmt2.setDouble(1, balanceAfter);
                pstmt2.setInt(2, customerId);
                pstmt2.executeUpdate();
            }

            conn.commit();

            new Alert(Alert.AlertType.INFORMATION, "Receipt " + receiptId + " saved successfully!").show();
            cleanFields();
            generateNextReceiptId();
            loadCustomers();
            loadReceiptTable();

        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to save receipt!").show();
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ex) { ex.printStackTrace(); }
            }
        }
    }

    @FXML
    void clickDeleteReceipt(ActionEvent event) {
        ReceiptTbl selected = tblReceipts.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Select a receipt from the table first").show();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete receipt " + selected.getReceiptId() + "? This will restore the customer's credit balance.",
                ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> choice = confirm.showAndWait();

        if (choice.isPresent() && choice.get() == ButtonType.YES) {
            Connection conn = null;
            try {
                conn = DBConnection.getInstance().getConnection();
                conn.setAutoCommit(false);

                int customerId = -1;
                double amountPaid = 0;
                try (PreparedStatement findStmt = conn.prepareStatement(
                        "SELECT customer_id, amount_paid FROM receipts WHERE receipt_id = ?")) {
                    findStmt.setString(1, selected.getReceiptId());
                    try (ResultSet rs = findStmt.executeQuery()) {
                        if (rs.next()) {
                            customerId = rs.getInt("customer_id");
                            amountPaid = rs.getDouble("amount_paid");
                        }
                    }
                }

                try (PreparedStatement delStmt = conn.prepareStatement(
                        "DELETE FROM receipts WHERE receipt_id = ?")) {
                    delStmt.setString(1, selected.getReceiptId());
                    delStmt.executeUpdate();
                }

                if (customerId != -1) {
                    try (PreparedStatement restoreStmt = conn.prepareStatement(
                            "UPDATE customers SET credit_balance = credit_balance + ? WHERE customer_id = ?")) {
                        restoreStmt.setDouble(1, amountPaid);
                        restoreStmt.setInt(2, customerId);
                        restoreStmt.executeUpdate();
                    }
                }

                conn.commit();
                new Alert(Alert.AlertType.INFORMATION, "Receipt deleted successfully!").show();
                loadCustomers();
                loadReceiptTable();
                generateNextReceiptId();

            } catch (SQLException e) {
                if (conn != null) {
                    try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
                }
                e.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Unable to delete receipt!").show();
            } finally {
                if (conn != null) {
                    try { conn.setAutoCommit(true); } catch (SQLException ex) { ex.printStackTrace(); }
                }
            }
        }
    }

    @FXML
    void clickPrintReceipt(ActionEvent event) {
        ReceiptTbl selected = tblReceipts.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Select a receipt from the table to print").show();
            return;
        }
        Map<String, Object> params = new HashMap<>();
        params.put("RECEIPT_ID", selected.getReceiptId());
        ReportUtil.viewReportAsync("payment_receipt", params, "Payment Receipt - " + selected.getReceiptId());
    }

    @FXML
    void clickSearchReceipt(ActionEvent event) {
        String keyword = txtSearch.getText().trim();
        String type = cmbSearchType.getValue();

        if (keyword.isEmpty()) {
            loadReceiptTable();
            return;
        }

        if (SEARCH_BY_ID.equals(type)) {
            fillTable("WHERE r.receipt_id LIKE ?", "%" + keyword + "%");
        } else {
            fillTable("WHERE c.name LIKE ?", "%" + keyword + "%");
        }
    }

    @FXML
    void clickClearBtn(ActionEvent event) {
        cleanFields();
        tblReceipts.getSelectionModel().clearSelection();
    }

    private void loadReceiptTable() {
        fillTable("", null);
    }

    private void fillTable(String whereClause, String param) {
        List<ReceiptTbl> list = new ArrayList<>();
        String query = "SELECT r.receipt_id, c.name, r.receipt_date, r.payment_method, r.amount_paid "
                + "FROM receipts r JOIN customers c ON r.customer_id = c.customer_id "
                + whereClause + " ORDER BY r.receipt_id DESC";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                if (param != null) {
                    pstmt.setString(1, param);
                }
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        list.add(new ReceiptTbl(
                                rs.getString("receipt_id"),
                                rs.getString("name"),
                                rs.getString("receipt_date"),
                                rs.getString("payment_method"),
                                rs.getDouble("amount_paid")
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to load receipts!").show();
        }
        tblReceipts.setItems(FXCollections.observableArrayList(list));
    }

    private void cleanFields() {
        cmbCustomer.setValue(null);
        txtCustomerName.clear();
        txtOutstanding.clear();
        cmbPaymentMethod.getSelectionModel().selectFirst();
        txtAmount.clear();
        txtBalanceAfter.clear();
        txtNotes.clear();
    }
}