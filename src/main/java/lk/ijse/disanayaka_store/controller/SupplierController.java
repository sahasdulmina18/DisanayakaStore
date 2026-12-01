package lk.ijse.disanayaka_store.controller;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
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
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import lk.ijse.disanayaka_store.db.DBConnection;
import lk.ijse.disanayaka_store.model.Supplier;
import lk.ijse.disanayaka_store.model.tables.SupplierTbl;

public class SupplierController implements Initializable {

    @FXML private Label lblTotalSuppliers;
    @FXML private Label lblDate;
    @FXML private ComboBox<String> cmbSearchType;
    @FXML private TextField txtSearch;

    @FXML private TextField txtSupplierId;
    @FXML private TextField txtSupplierName;
    @FXML private TextField txtCompany;
    @FXML private TextField txtContact;
    @FXML private TextField txtEmail;
    @FXML private TextField txtAddress;
    @FXML private ComboBox<String> cmbCategory;

    @FXML private TableView<SupplierTbl> tblSuppliers;
    @FXML private TableColumn<SupplierTbl, Integer> colId;
    @FXML private TableColumn<SupplierTbl, String> colName;
    @FXML private TableColumn<SupplierTbl, String> colCompany;
    @FXML private TableColumn<SupplierTbl, String> colContact;
    @FXML private TableColumn<SupplierTbl, String> colEmail;
    @FXML private TableColumn<SupplierTbl, String> colCategory;

    private final String NAME_REGEX = "^[A-Za-z][A-Za-z .'-]{1,99}$";
    private final String COMPANY_REGEX = "^[A-Za-z0-9][A-Za-z0-9 .&'()-]{1,119}$";
    private final String CONTACT_REGEX = "^0[0-9]{9}$";
    private final String EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private final String NUMBER_REGEX = "^\\d{1,9}$";

    private static final String SEARCH_BY_NAME = "By Supplier Name";
    private static final String SEARCH_BY_COMPANY = "By Company";
    private static final String SEARCH_BY_ID = "By Supplier ID";

    private final Map<String, Integer> categoryMap = new LinkedHashMap<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCompany.setCellValueFactory(new PropertyValueFactory<>("company"));
        colContact.setCellValueFactory(new PropertyValueFactory<>("contact"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));

        cmbSearchType.setItems(FXCollections.observableArrayList(
                SEARCH_BY_NAME, SEARCH_BY_COMPANY, SEARCH_BY_ID
        ));
        cmbSearchType.getSelectionModel().selectFirst();

        tblSuppliers.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                Supplier s = searchSupplierById(newV.getId());
                if (s != null) {
                    fillForm(s);
                }
            }
        });

        loadCategories();
        loadSupplierTable();
    }

    private void loadCategories() {
        categoryMap.clear();
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            String query = "SELECT category_id, category_name FROM categories";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(query)) {
                while (rs.next()) {
                    categoryMap.put(rs.getString("category_name"), rs.getInt("category_id"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to load categories!").show();
        }
        cmbCategory.setItems(FXCollections.observableArrayList(categoryMap.keySet()));
    }

    private String getCategoryNameById(int categoryId) {
        for (Map.Entry<String, Integer> entry : categoryMap.entrySet()) {
            if (entry.getValue() == categoryId) {
                return entry.getKey();
            }
        }
        return null;
    }

    @FXML
    void clickAddSupplier(ActionEvent event) {
        Supplier s = readForm();
        if (s == null) return;

        String query = "INSERT INTO suppliers (name, company, contact, email, address, category_id) VALUES (?,?,?,?,?,?)";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, s.getName());
                pstmt.setString(2, s.getCompany());
                pstmt.setString(3, s.getContact());
                if (s.getEmail() == null) pstmt.setNull(4, Types.VARCHAR);
                else pstmt.setString(4, s.getEmail());
                if (s.getAddress() == null) pstmt.setNull(5, Types.VARCHAR);
                else pstmt.setString(5, s.getAddress());
                pstmt.setInt(6, s.getCategoryId());

                if (pstmt.executeUpdate() > 0) {
                    new Alert(Alert.AlertType.INFORMATION, "Supplier saved successfully!").show();
                    cleanFields();
                    loadSupplierTable();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to save supplier!").show();
        }
    }

    @FXML
    void clickUpdateSupplier(ActionEvent event) {
        if (txtSupplierId.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Select a supplier from the table first").show();
            return;
        }
        Supplier s = readForm();
        if (s == null) return;
        s.setSupplierId(Integer.parseInt(txtSupplierId.getText().trim()));

        String query = "UPDATE suppliers SET name=?, company=?, contact=?, email=?, address=?, category_id=? WHERE supplier_id=?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, s.getName());
                pstmt.setString(2, s.getCompany());
                pstmt.setString(3, s.getContact());
                if (s.getEmail() == null) pstmt.setNull(4, Types.VARCHAR);
                else pstmt.setString(4, s.getEmail());
                if (s.getAddress() == null) pstmt.setNull(5, Types.VARCHAR);
                else pstmt.setString(5, s.getAddress());
                pstmt.setInt(6, s.getCategoryId());
                pstmt.setInt(7, s.getSupplierId());

                if (pstmt.executeUpdate() > 0) {
                    new Alert(Alert.AlertType.INFORMATION, "Supplier updated successfully!").show();
                    cleanFields();
                    loadSupplierTable();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to update supplier!").show();
        }
    }

    @FXML
    void clickDeleteSupplier(ActionEvent event) {
        if (txtSupplierId.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Select a supplier from the table first").show();
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to delete this supplier?", ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> choice = confirm.showAndWait();

        if (choice.isPresent() && choice.get() == ButtonType.YES) {
            int id = Integer.parseInt(txtSupplierId.getText().trim());
            String query = "DELETE FROM suppliers WHERE supplier_id=?";
            try {
                Connection conn = DBConnection.getInstance().getConnection();
                try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                    pstmt.setInt(1, id);
                    if (pstmt.executeUpdate() > 0) {
                        new Alert(Alert.AlertType.INFORMATION, "Supplier deleted successfully!").show();
                        cleanFields();
                        loadSupplierTable();
                    }
                }
            } catch (SQLIntegrityConstraintViolationException e) {
                new Alert(Alert.AlertType.WARNING, "This supplier has purchase records and cannot be deleted!").show();
            } catch (SQLException e) {
                e.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Unable to delete supplier!").show();
            }
        }
    }

    @FXML
    void clickSearchSupplier(ActionEvent event) {
        String keyword = txtSearch.getText().trim();
        String type = cmbSearchType.getValue();

        if (keyword.isEmpty()) {
            loadSupplierTable();
            return;
        }

        if (SEARCH_BY_ID.equals(type)) {
            if (!keyword.matches(NUMBER_REGEX)) {
                new Alert(Alert.AlertType.WARNING, "Supplier ID must be a number").show();
                return;
            }
            fillTable("WHERE s.supplier_id = ?", keyword);
        } else if (SEARCH_BY_COMPANY.equals(type)) {
            fillTable("WHERE s.company LIKE ?", "%" + keyword + "%");
        } else {
            fillTable("WHERE s.name LIKE ?", "%" + keyword + "%");
        }
    }

    @FXML
    void clickClearBtn(ActionEvent event) {
        cleanFields();
        tblSuppliers.getSelectionModel().clearSelection();
    }

    private Supplier searchSupplierById(int id) {
        String query = "SELECT * FROM suppliers WHERE supplier_id=?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, id);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        return new Supplier(
                                rs.getInt("supplier_id"),
                                rs.getString("name"),
                                rs.getString("company"),
                                rs.getString("contact"),
                                rs.getString("email"),
                                rs.getString("address"),
                                rs.getInt("category_id")
                        );
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    private void loadSupplierTable() {
        fillTable("", null);
    }

    private void fillTable(String whereClause, String param) {
        List<SupplierTbl> list = new ArrayList<>();
        String query = "SELECT s.supplier_id, s.name, s.company, s.contact, s.email, c.category_name "
                + "FROM suppliers s JOIN categories c ON s.category_id = c.category_id "
                + whereClause + " ORDER BY s.supplier_id";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                if (param != null) {
                    pstmt.setString(1, param);
                }
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        list.add(new SupplierTbl(
                                rs.getInt("supplier_id"),
                                rs.getString("name"),
                                rs.getString("company"),
                                rs.getString("contact"),
                                rs.getString("email") == null ? "-" : rs.getString("email"),
                                rs.getString("category_name")
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to load suppliers!").show();
        }
        tblSuppliers.setItems(FXCollections.observableArrayList(list));
        lblTotalSuppliers.setText(String.valueOf(list.size()));
    }

    private Supplier readForm() {
        String name = txtSupplierName.getText().trim();
        String company = txtCompany.getText().trim();
        String contact = txtContact.getText().trim();
        String email = txtEmail.getText().trim();
        String address = txtAddress.getText().trim();
        String category = cmbCategory.getValue();

        if (!name.matches(NAME_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Supplier Name").show();
        } else if (!company.matches(COMPANY_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Company Name").show();
        } else if (!contact.matches(CONTACT_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Contact Number (e.g. 0771234567)").show();
        } else if (!email.isEmpty() && !email.matches(EMAIL_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Email Address").show();
        } else if (category == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a Supply Category").show();
        } else {
            Supplier s = new Supplier();
            s.setName(name);
            s.setCompany(company);
            s.setContact(contact);
            s.setEmail(email.isEmpty() ? null : email);
            s.setAddress(address.isEmpty() ? null : address);
            s.setCategoryId(categoryMap.get(category));
            return s;
        }
        return null;
    }

    private void fillForm(Supplier s) {
        txtSupplierId.setText(String.valueOf(s.getSupplierId()));
        txtSupplierName.setText(s.getName());
        txtCompany.setText(s.getCompany());
        txtContact.setText(s.getContact());
        txtEmail.setText(s.getEmail() == null ? "" : s.getEmail());
        txtAddress.setText(s.getAddress() == null ? "" : s.getAddress());
        cmbCategory.setValue(getCategoryNameById(s.getCategoryId()));
    }

    private void cleanFields() {
        txtSupplierId.clear();
        txtSupplierName.clear();
        txtCompany.clear();
        txtContact.clear();
        txtEmail.clear();
        txtAddress.clear();
        cmbCategory.setValue(null);
    }
}
