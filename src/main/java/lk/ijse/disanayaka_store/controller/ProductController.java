package lk.ijse.disanayaka_store.controller;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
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
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import lk.ijse.disanayaka_store.db.DBConnection;
import lk.ijse.disanayaka_store.model.Product;
import lk.ijse.disanayaka_store.model.tables.ProductTbl;

public class ProductController implements Initializable {

   
    
    @FXML
    private ComboBox<String> cmbSearchType;

    @FXML
    private TextField txtSearch;

    
    
    @FXML
    private TextField txtProductId;

    @FXML
    private TextField txtProductName;

    @FXML
    private ComboBox<String> cmbCategory;

    @FXML
    private TextField txtBarcode;

    @FXML
    private TextField txtBuyingPrice;

    @FXML
    private TextField txtSellingPrice;

    @FXML
    private TextField txtQuantity;

    @FXML
    private TextField txtReorderLevel;

    
    @FXML
    private TableView<ProductTbl> tblProducts;

    @FXML
    private TableColumn<ProductTbl, Integer> colId;

    @FXML
    private TableColumn<ProductTbl, String> colName;

    @FXML
    private TableColumn<ProductTbl, String> colCategory;

    @FXML
    private TableColumn<ProductTbl, Double> colBuyPrice;

    @FXML
    private TableColumn<ProductTbl, Double> colSellPrice;

    @FXML
    private TableColumn<ProductTbl, Integer> colQty;

    
    private final String PRODUCT_NAME_REGEX = "^[A-Za-z0-9][A-Za-z0-9 .&'()/-]*$";
    private final String BARCODE_REGEX = "^[A-Za-z0-9-]{0,50}$";
    private final String PRICE_REGEX = "^\\d{1,8}(\\.\\d{1,2})?$";
    private final String NUMBER_REGEX = "^\\d{1,9}$";

    private static final String SEARCH_BY_NAME = "By Product Name";
    private static final String SEARCH_BY_BARCODE = "By Barcode";
    private static final String SEARCH_BY_ID = "By Product ID";


    private final Map<String, Integer> categoryMap = new LinkedHashMap<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colBuyPrice.setCellValueFactory(new PropertyValueFactory<>("buyPrice"));
        colSellPrice.setCellValueFactory(new PropertyValueFactory<>("sellPrice"));
        colQty.setCellValueFactory(new PropertyValueFactory<>("qty"));

        cmbSearchType.setItems(FXCollections.observableArrayList(
                SEARCH_BY_NAME, SEARCH_BY_BARCODE, SEARCH_BY_ID
        ));
        cmbSearchType.getSelectionModel().selectFirst();


        tblProducts.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                Product p = searchProductById(newV.getId());
                if (p != null) {
                    fillForm(p);
                }
            }
        });

        loadCategories();
        loadProductTable();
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



    public boolean addProduct(Product p) {
        String query = "INSERT INTO products "
                + "(product_name, category_id, barcode, buying_price, selling_price, quantity, reorder_level) "
                + "VALUES (?,?,?,?,?,?,?)";
        try {
            Connection conn = DBConnection.getInstance().getConnection();

            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, p.getName());
                pstmt.setInt(2, p.getCategoryId());
                if (p.getBarcode() == null) {
                    pstmt.setNull(3, Types.VARCHAR);
                } else {
                    pstmt.setString(3, p.getBarcode());
                }
                pstmt.setDouble(4, p.getBuyingPrice());
                pstmt.setDouble(5, p.getSellingPrice());
                pstmt.setInt(6, p.getQuantity());
                pstmt.setInt(7, p.getReorderLevel());

                return pstmt.executeUpdate() > 0;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            new Alert(Alert.AlertType.WARNING, "This barcode already exists!").show();
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Something went wrong!").show();
        }
        return false;
    }

    @FXML
    void clickAddProduct(ActionEvent event) {
        Product p = readForm();
        if (p == null) {
            return;
        }

        if (addProduct(p)) {
            new Alert(Alert.AlertType.INFORMATION, "Product saved successfully!").show();
            cleanFields();
            loadProductTable();
        }
    }

    public Product searchProductById(int id) {
        Product p = null;
        String query = "SELECT * FROM products WHERE product_id=?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();

            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, id);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        p = new Product(
                                rs.getInt("product_id"),
                                rs.getString("product_name"),
                                rs.getInt("category_id"),
                                rs.getString("barcode"),
                                rs.getDouble("buying_price"),
                                rs.getDouble("selling_price"),
                                rs.getInt("quantity"),
                                rs.getInt("reorder_level")
                        );
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Something went wrong!").show();
        }
        return p;
    }

    @FXML
    void clickSearchProduct(ActionEvent event) {
        String keyword = txtSearch.getText().trim();
        String type = cmbSearchType.getValue();

        if (keyword.isEmpty()) {
            loadProductTable();
            return;
        }

        if (SEARCH_BY_ID.equals(type)) {
            if (!keyword.matches(NUMBER_REGEX)) {
                new Alert(Alert.AlertType.WARNING, "Product ID must be a number").show();
                return;
            }
            fillTable("WHERE p.product_id = ?", keyword);
        } else if (SEARCH_BY_BARCODE.equals(type)) {
            fillTable("WHERE p.barcode = ?", keyword);
        } else {
            fillTable("WHERE p.product_name LIKE ?", "%" + keyword + "%");
        }
    }

    public boolean updateProduct(Product p) {
        String query = "UPDATE products SET product_name=?, category_id=?, barcode=?, "
                + "buying_price=?, selling_price=?, quantity=?, reorder_level=? "
                + "WHERE product_id=?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();

            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setString(1, p.getName());
                pstmt.setInt(2, p.getCategoryId());
                if (p.getBarcode() == null) {
                    pstmt.setNull(3, Types.VARCHAR);
                } else {
                    pstmt.setString(3, p.getBarcode());
                }
                pstmt.setDouble(4, p.getBuyingPrice());
                pstmt.setDouble(5, p.getSellingPrice());
                pstmt.setInt(6, p.getQuantity());
                pstmt.setInt(7, p.getReorderLevel());
                pstmt.setInt(8, p.getProductId());

                return pstmt.executeUpdate() > 0;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            new Alert(Alert.AlertType.WARNING, "This barcode already exists!").show();
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Something went wrong!").show();
        }
        return false;
    }

    @FXML
    void clickUpdateProduct(ActionEvent event) {
        if (txtProductId.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Select a product from the table first").show();
            return;
        }

        Product p = readForm();
        if (p == null) {
            return;
        }
        p.setProductId(Integer.parseInt(txtProductId.getText().trim()));

        if (updateProduct(p)) {
            new Alert(Alert.AlertType.INFORMATION, "Product updated successfully!").show();
            cleanFields();
            loadProductTable();
        } else {
            new Alert(Alert.AlertType.ERROR, "Something went wrong!").show();
        }
    }



    public boolean deleteProduct(int id) {
        String query = "DELETE FROM products WHERE product_id=?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();

            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                pstmt.setInt(1, id);
                return pstmt.executeUpdate() > 0;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            new Alert(Alert.AlertType.WARNING,
                    "This product is used in sales or purchases, so it cannot be deleted!").show();
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Something went wrong!").show();
        }
        return false;
    }

    @FXML
    void clickDeleteProduct(ActionEvent event) {
        if (txtProductId.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Select a product from the table first").show();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to delete this product?",
                ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> choice = confirm.showAndWait();

        if (choice.isPresent() && choice.get() == ButtonType.YES) {
            int id = Integer.parseInt(txtProductId.getText().trim());
            if (deleteProduct(id)) {
                new Alert(Alert.AlertType.INFORMATION, "Product deleted successfully!").show();
                cleanFields();
                loadProductTable();
            }
        }
    }

    @FXML
    void clickClearBtn(ActionEvent event) {
        cleanFields();
        tblProducts.getSelectionModel().clearSelection();
    }


    private void loadProductTable() {
        fillTable("", null);
    }

    private void fillTable(String whereClause, String param) {
        List<ProductTbl> list = new ArrayList<>();

        String query = "SELECT p.product_id, p.product_name, c.category_name, "
                + "p.buying_price, p.selling_price, p.quantity "
                + "FROM products p JOIN categories c ON p.category_id = c.category_id "
                + whereClause + " ORDER BY p.product_id";
        try {
            Connection conn = DBConnection.getInstance().getConnection();

            try (PreparedStatement pstmt = conn.prepareStatement(query)) {
                if (param != null) {
                    pstmt.setString(1, param);
                }
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        list.add(new ProductTbl(
                                rs.getInt("product_id"),
                                rs.getString("product_name"),
                                rs.getString("category_name"),
                                rs.getDouble("buying_price"),
                                rs.getDouble("selling_price"),
                                rs.getInt("quantity")
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to load products!").show();
        }

        tblProducts.setItems(FXCollections.observableArrayList(list));
    }
    
    private Product readForm() {
        String name = txtProductName.getText().trim();
        String category = cmbCategory.getValue();
        String barcode = txtBarcode.getText().trim();
        String buying = txtBuyingPrice.getText().trim();
        String selling = txtSellingPrice.getText().trim();
        String qty = txtQuantity.getText().trim();
        String reorder = txtReorderLevel.getText().trim();

        if (!name.matches(PRODUCT_NAME_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Product Name").show();
        } else if (category == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a Category").show();
        } else if (!barcode.matches(BARCODE_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Barcode").show();
        } else if (!buying.matches(PRICE_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Buying Price").show();
        } else if (!selling.matches(PRICE_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Selling Price").show();
        } else if (!qty.matches(NUMBER_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Quantity").show();
        } else if (!reorder.matches(NUMBER_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Reorder Level").show();
        } else {
            Product p = new Product();
            p.setName(name);
            p.setCategoryId(categoryMap.get(category));
            // barcode UNIQUE නිසා හිස් එකක් නම් NULL විදිහට save කරනවා
            p.setBarcode(barcode.isEmpty() ? null : barcode);
            p.setBuyingPrice(Double.parseDouble(buying));
            p.setSellingPrice(Double.parseDouble(selling));
            p.setQuantity(Integer.parseInt(qty));
            p.setReorderLevel(Integer.parseInt(reorder));
            return p;
        }
        return null;
    }

    private void fillForm(Product p) {
        txtProductId.setText(String.valueOf(p.getProductId()));
        txtProductName.setText(p.getName());
        cmbCategory.setValue(getCategoryNameById(p.getCategoryId()));
        txtBarcode.setText(p.getBarcode() == null ? "" : p.getBarcode());
        txtBuyingPrice.setText(String.valueOf(p.getBuyingPrice()));
        txtSellingPrice.setText(String.valueOf(p.getSellingPrice()));
        txtQuantity.setText(String.valueOf(p.getQuantity()));
        txtReorderLevel.setText(String.valueOf(p.getReorderLevel()));
    }

    private void cleanFields() {
        txtProductId.setText("");
        txtProductName.setText("");
        cmbCategory.setValue(null);
        txtBarcode.setText("");
        txtBuyingPrice.setText("");
        txtSellingPrice.setText("");
        txtQuantity.setText("");
        txtReorderLevel.setText("");
    }
}
