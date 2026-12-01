package lk.ijse.disanayaka_store.controller;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import lk.ijse.disanayaka_store.db.DBConnection;

public class SettingsController implements Initializable {

    @FXML private Label lblUserName;
    @FXML private Label lblUserRole;
    @FXML private Label lblDate;

    // Store & Receipt Profile
    @FXML private TextField txtStoreName;
    @FXML private TextField txtContact;
    @FXML private TextField txtAddress;
    @FXML private TextField txtTaxVat;
    @FXML private TextField txtFooter;

    // POS & Inventory Alerts
    @FXML private HBox toggleAutoPrint;
    @FXML private HBox toggleLowStock;
    @FXML private Spinner<Integer> spnLowStockThreshold;
    @FXML private ComboBox<String> cmbCurrency;
    @FXML private ComboBox<String> cmbPaperSize;

    // Account & Security
    @FXML private TextField txtCurrentUsername;
    @FXML private PasswordField txtOldPassword;
    @FXML private PasswordField txtNewPassword;
    @FXML private PasswordField txtConfirmPassword;

    private boolean isAutoPrintOn = true;
    private boolean isLowStockAlertOn = true;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblUserName.setText(LogingController.loggedUsername);
        lblUserRole.setText(LogingController.loggedRole.toUpperCase());
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMMM yyyy")));
        txtCurrentUsername.setText(LogingController.loggedUsername);

        spnLowStockThreshold.setValueFactory(
                new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 500, 10)
        );
        cmbCurrency.setItems(FXCollections.observableArrayList("Rs.", "LKR", "USD ($)"));
        cmbCurrency.getSelectionModel().selectFirst();

        cmbPaperSize.setItems(FXCollections.observableArrayList("80mm Thermal", "58mm Thermal", "A4 Standard"));
        cmbPaperSize.getSelectionModel().selectFirst();

        loadStoreSettings();
    }

    private void updateToggleVisual(HBox toggleBox, boolean active) {
        if (active) {
            toggleBox.setAlignment(Pos.CENTER_RIGHT);
            toggleBox.setStyle("-fx-background-color: #064E2B; -fx-background-radius: 12; -fx-cursor: hand;");
        } else {
            toggleBox.setAlignment(Pos.CENTER_LEFT);
            toggleBox.setStyle("-fx-background-color: #CBD5E1; -fx-background-radius: 12; -fx-cursor: hand;");
        }
    }

    @FXML
    void clickToggleAutoPrint(MouseEvent event) {
        isAutoPrintOn = !isAutoPrintOn;
        updateToggleVisual(toggleAutoPrint, isAutoPrintOn);
    }

    @FXML
    void clickToggleLowStock(MouseEvent event) {
        isLowStockAlertOn = !isLowStockAlertOn;
        updateToggleVisual(toggleLowStock, isLowStockAlertOn);
    }

    private void loadStoreSettings() {
        String sql = "SELECT * FROM store_settings WHERE setting_id = 1";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(sql)) {
                if (rs.next()) {
                    txtStoreName.setText(rs.getString("store_name"));
                    txtContact.setText(rs.getString("contact"));
                    txtAddress.setText(rs.getString("address"));
                    txtFooter.setText(rs.getString("receipt_footer"));

                    try {
                        txtTaxVat.setText(rs.getString("tax_vat_no"));
                        isAutoPrintOn = rs.getBoolean("auto_print_receipt");
                        isLowStockAlertOn = rs.getBoolean("low_stock_alert");
                        spnLowStockThreshold.getValueFactory().setValue(rs.getInt("low_stock_threshold"));
                        cmbCurrency.setValue(rs.getString("currency"));
                        cmbPaperSize.setValue(rs.getString("paper_size"));
                    } catch (SQLException ignored) {
                        // Fallback defaults if optional columns are not yet added
                    }

                    updateToggleVisual(toggleAutoPrint, isAutoPrintOn);
                    updateToggleVisual(toggleLowStock, isLowStockAlertOn);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void clickSaveStoreInfo(ActionEvent event) {
        String storeName = txtStoreName.getText().trim();
        String contact = txtContact.getText().trim();
        String address = txtAddress.getText().trim();
        String taxVat = txtTaxVat.getText().trim();
        String footer = txtFooter.getText().trim();
        int threshold = spnLowStockThreshold.getValue();
        String currency = cmbCurrency.getValue();
        String paperSize = cmbPaperSize.getValue();

        if (storeName.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Store Name is required!").show();
            return;
        }

        String sql = "UPDATE store_settings SET store_name=?, contact=?, address=?, tax_vat_no=?, "
                + "receipt_footer=?, auto_print_receipt=?, low_stock_alert=?, low_stock_threshold=?, "
                + "currency=?, paper_size=? WHERE setting_id = 1";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, storeName);
                pstmt.setString(2, contact);
                pstmt.setString(3, address);
                pstmt.setString(4, taxVat);
                pstmt.setString(5, footer);
                pstmt.setBoolean(6, isAutoPrintOn);
                pstmt.setBoolean(7, isLowStockAlertOn);
                pstmt.setInt(8, threshold);
                pstmt.setString(9, currency);
                pstmt.setString(10, paperSize);

                if (pstmt.executeUpdate() > 0) {
                    new Alert(Alert.AlertType.INFORMATION, "Store & POS settings saved successfully!").show();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to save settings: " + e.getMessage()).show();
        }
    }

    @FXML
    void clickUpdatePassword(ActionEvent event) {
        String oldPass = txtOldPassword.getText().trim();
        String newPass = txtNewPassword.getText().trim();
        String confirmPass = txtConfirmPassword.getText().trim();

        if (oldPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Please fill all password fields!").show();
            return;
        }
        if (newPass.length() < 4) {
            new Alert(Alert.AlertType.WARNING, "New password must be at least 4 characters!").show();
            return;
        }
        if (!newPass.equals(confirmPass)) {
            new Alert(Alert.AlertType.WARNING, "New password and Confirm password do not match!").show();
            return;
        }

        try {
            Connection conn = DBConnection.getInstance().getConnection();

            String checkSql = "SELECT password_hash FROM users WHERE user_id = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {
                checkStmt.setInt(1, LogingController.loggedUserId);
                try (ResultSet rs = checkStmt.executeQuery()) {
                    if (rs.next()) {
                        if (!rs.getString("password_hash").equals(oldPass)) {
                            new Alert(Alert.AlertType.ERROR, "Current password is incorrect!").show();
                            return;
                        }
                    }
                }
            }

            String updateSql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
            try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                updateStmt.setString(1, newPass);
                updateStmt.setInt(2, LogingController.loggedUserId);
                if (updateStmt.executeUpdate() > 0) {
                    new Alert(Alert.AlertType.INFORMATION, "Password updated successfully!").show();
                    txtOldPassword.clear();
                    txtNewPassword.clear();
                    txtConfirmPassword.clear();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Failed to update password!").show();
        }
    }
}
