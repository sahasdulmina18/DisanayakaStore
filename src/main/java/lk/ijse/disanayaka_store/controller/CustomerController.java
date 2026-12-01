package lk.ijse.disanayaka_store.controller;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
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
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import lk.ijse.disanayaka_store.db.DBConnection;
import lk.ijse.disanayaka_store.model.Customer;
import lk.ijse.disanayaka_store.model.tables.CustomerTbl;

public class CustomerController implements Initializable {

    @FXML 
    private Label lblTotalCustomers;
    
    @FXML 
    private Label lblDate;
    
    @FXML 
    private ComboBox<String> cmbSearchType;
    
    @FXML 
    private TextField txtSearch;
    

    @FXML 
    private TextField txtCustomerId;
    
    @FXML 
    private TextField txtCustomerName;
    
    @FXML 
    private TextField txtNic;
    
    @FXML 
    private TextField txtContact;
    
    @FXML 
    private TextField txtEmail;
    
    @FXML 
    private TextField txtAddress;
    
    @FXML 
    private TextField txtCreditBalance;
    

    @FXML 
    private TableView<CustomerTbl> tblCustomers;
    
    @FXML 
    private TableColumn<CustomerTbl, Integer> colId;
    
    @FXML 
    private TableColumn<CustomerTbl, String> colName;
    
    @FXML 
    private TableColumn<CustomerTbl, String> colNic;
    
    @FXML 
    private TableColumn<CustomerTbl, String> colContact;
    
    @FXML 
    private TableColumn<CustomerTbl, String> colAddress;
    
    @FXML 
    private TableColumn<CustomerTbl, Double> colCredit;
    

    private final String NAME_REGEX = "^[A-Za-z][A-Za-z .'-]{1,99}$";
    private final String NIC_REGEX = "^([0-9]{9}[vVxX]|[0-9]{12})$";
    private final String CONTACT_REGEX = "^0[0-9]{9}$";
    private final String EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private final String PRICE_REGEX = "^\\d{1,8}(\\.\\d{1,2})?$";
    private final String NUMBER_REGEX = "^\\d{1,9}$";

    private static final String SEARCH_BY_NAME = "By Customer Name";
    private static final String SEARCH_BY_NIC = "By NIC";
    private static final String SEARCH_BY_CONTACT = "By Contact";
    private static final String SEARCH_BY_ID = "By Customer ID";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colNic.setCellValueFactory(new PropertyValueFactory<>("nic"));
        colContact.setCellValueFactory(new PropertyValueFactory<>("contact"));
        colAddress.setCellValueFactory(new PropertyValueFactory<>("address"));
        colCredit.setCellValueFactory(new PropertyValueFactory<>("credit"));

        cmbSearchType.setItems(FXCollections.observableArrayList(
                SEARCH_BY_NAME, SEARCH_BY_NIC, SEARCH_BY_CONTACT, SEARCH_BY_ID
        ));
        cmbSearchType.getSelectionModel().selectFirst();

        tblCustomers.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                Customer c = searchCustomerById(newV.getId());
                if (c != null) {
                    fillForm(c);
                }
            }
        });

        loadCustomerTable();
    }

    @FXML
    void clickAddCustomer(ActionEvent event) {
        Customer c = readForm();
        if (c == null) return;

        String query = "INSERT INTO customers (name, nic, contact, email, address, credit_balance) VALUES (?,?,?,?,?,?)";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, c.getName());
                if (c.getNic() == null) pstmt.setNull(2, Types.VARCHAR);
                else pstmt.setString(2, c.getNic());
                pstmt.setString(3, c.getContact());
                if (c.getEmail() == null) pstmt.setNull(4, Types.VARCHAR);
                else pstmt.setString(4, c.getEmail());
                if (c.getAddress() == null) pstmt.setNull(5, Types.VARCHAR);
                else pstmt.setString(5, c.getAddress());
                pstmt.setDouble(6, c.getCreditBalance());

                if (pstmt.executeUpdate() > 0) {
                    new Alert(Alert.AlertType.INFORMATION, "Customer saved successfully!").show();
                    cleanFields();
                    loadCustomerTable();
                }
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            new Alert(Alert.AlertType.WARNING, "This NIC already exists!").show();
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to save customer!").show();
        }
    }

    @FXML
    void clickUpdateCustomer(ActionEvent event) {
        if (txtCustomerId.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Select a customer from the table first").show();
            return;
        }
        Customer c = readForm();
        if (c == null) return;
        c.setCustomerId(Integer.parseInt(txtCustomerId.getText().trim()));

        String query = "UPDATE customers SET name=?, nic=?, contact=?, email=?, address=?, credit_balance=? WHERE customer_id=?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, c.getName());
                if (c.getNic() == null) pstmt.setNull(2, Types.VARCHAR);
                else pstmt.setString(2, c.getNic());
                pstmt.setString(3, c.getContact());
                if (c.getEmail() == null) pstmt.setNull(4, Types.VARCHAR);
                else pstmt.setString(4, c.getEmail());
                if (c.getAddress() == null) pstmt.setNull(5, Types.VARCHAR);
                else pstmt.setString(5, c.getAddress());
                pstmt.setDouble(6, c.getCreditBalance());
                pstmt.setInt(7, c.getCustomerId());

                if (pstmt.executeUpdate() > 0) {
                    new Alert(Alert.AlertType.INFORMATION, "Customer updated successfully!").show();
                    cleanFields();
                    loadCustomerTable();
                }
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            new Alert(Alert.AlertType.WARNING, "This NIC already exists!").show();
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to update customer!").show();
        }
    }

    @FXML
    void clickDeleteCustomer(ActionEvent event) {
        if (txtCustomerId.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Select a customer from the table first").show();
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to delete this customer?", ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> choice = confirm.showAndWait();

        if (choice.isPresent() && choice.get() == ButtonType.YES) {
            int id = Integer.parseInt(txtCustomerId.getText().trim());
            String query = "DELETE FROM customers WHERE customer_id=?";
            try {
                Connection conn = DBConnection.getInstance().getConnection();
                try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                    pstmt.setInt(1, id);
                    if (pstmt.executeUpdate() > 0) {
                        new Alert(Alert.AlertType.INFORMATION, "Customer deleted successfully!").show();
                        cleanFields();
                        loadCustomerTable();
                    }
                }
            } catch (SQLIntegrityConstraintViolationException e) {
                new Alert(Alert.AlertType.WARNING, "This customer has receipts or transactions and cannot be deleted!").show();
            } catch (SQLException e) {
                e.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Unable to delete customer!").show();
            }
        }
    }

    @FXML
    void clickSearchCustomer(ActionEvent event) {
        String keyword = txtSearch.getText().trim();
        String type = cmbSearchType.getValue();

        if (keyword.isEmpty()) {
            loadCustomerTable();
            return;
        }

        if (SEARCH_BY_ID.equals(type)) {
            if (!keyword.matches(NUMBER_REGEX)) {
                new Alert(Alert.AlertType.WARNING, "Customer ID must be a number").show();
                return;
            }
            fillTable("WHERE customer_id = ?", keyword);
        } else if (SEARCH_BY_NIC.equals(type)) {
            fillTable("WHERE nic LIKE ?", "%" + keyword + "%");
        } else if (SEARCH_BY_CONTACT.equals(type)) {
            fillTable("WHERE contact LIKE ?", "%" + keyword + "%");
        } else {
            fillTable("WHERE name LIKE ?", "%" + keyword + "%");
        }
    }

    @FXML
    void clickClearBtn(ActionEvent event) {
        cleanFields();
        tblCustomers.getSelectionModel().clearSelection();
    }

    private Customer searchCustomerById(int id) {
        String query = "SELECT * FROM customers WHERE customer_id=?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, id);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return new Customer(
                                rs.getInt("customer_id"),
                                rs.getString("name"),
                                rs.getString("nic"),
                                rs.getString("contact"),
                                rs.getString("email"),
                                rs.getString("address"),
                                rs.getDouble("credit_balance")
                        );
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private void loadCustomerTable() {
        fillTable("", null);
    }

    private void fillTable(String whereClause, String param) {
        List<CustomerTbl> list = new ArrayList<>();
        String query = "SELECT customer_id, name, nic, contact, address, credit_balance FROM customers "
                + whereClause + " ORDER BY customer_id";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                if (param != null) {
                    pstmt.setString(1, param);
                }
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        list.add(new CustomerTbl(
                                rs.getInt("customer_id"),
                                rs.getString("name"),
                                rs.getString("nic") == null ? "-" : rs.getString("nic"),
                                rs.getString("contact"),
                                rs.getString("address") == null ? "-" : rs.getString("address"),
                                rs.getDouble("credit_balance")
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to load customers!").show();
        }
        tblCustomers.setItems(FXCollections.observableArrayList(list));
        lblTotalCustomers.setText(String.valueOf(list.size()));
    }

    private Customer readForm() {
        String name = txtCustomerName.getText().trim();
        String nic = txtNic.getText().trim();
        String contact = txtContact.getText().trim();
        String email = txtEmail.getText().trim();
        String address = txtAddress.getText().trim();
        String creditStr = txtCreditBalance.getText().trim().isEmpty() ? "0.00" : txtCreditBalance.getText().trim();

        if (!name.matches(NAME_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Customer Name").show();
        } else if (!nic.isEmpty() && !nic.matches(NIC_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid NIC Number").show();
        } else if (!contact.matches(CONTACT_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Contact Number (e.g. 0771234567)").show();
        } else if (!email.isEmpty() && !email.matches(EMAIL_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Email Address").show();
        } else if (!creditStr.matches(PRICE_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Credit Balance").show();
        } else {
            Customer c = new Customer();
            c.setName(name);
            c.setNic(nic.isEmpty() ? null : nic.toUpperCase());
            c.setContact(contact);
            c.setEmail(email.isEmpty() ? null : email);
            c.setAddress(address.isEmpty() ? null : address);
            c.setCreditBalance(Double.parseDouble(creditStr));
            return c;
        }
        return null;
    }

    private void fillForm(Customer c) {
        txtCustomerId.setText(String.valueOf(c.getCustomerId()));
        txtCustomerName.setText(c.getName());
        txtNic.setText(c.getNic() == null ? "" : c.getNic());
        txtContact.setText(c.getContact());
        txtEmail.setText(c.getEmail() == null ? "" : c.getEmail());
        txtAddress.setText(c.getAddress() == null ? "" : c.getAddress());
        txtCreditBalance.setText(String.format("%.2f", c.getCreditBalance()));
    }

    private void cleanFields() {
        txtCustomerId.clear();
        txtCustomerName.clear();
        txtNic.clear();
        txtContact.clear();
        txtEmail.clear();
        txtAddress.clear();
        txtCreditBalance.clear();
    }
}

