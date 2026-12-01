package lk.ijse.disanayaka_store.controller;

import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import lk.ijse.disanayaka_store.Disanayaka_store;
import lk.ijse.disanayaka_store.db.DBConnection;

public class DashboardController implements Initializable {

    @FXML
    private Button backupRestoreBtn;

    @FXML
    private HBox chartContainer;

    @FXML
    private Label currentUserLabel;

    @FXML
    private Button customersBtn;

    @FXML
    private Button dashboardBtn;

    @FXML
    private Label dateLabel;

    @FXML
    private Button inventoryBtn;

    @FXML
    private Label lblRecentCustomer;

    @FXML
    private Label lblRecentOrder;

    @FXML
    private Label lblRecentProduct;

    @FXML
    private Label lblRecentSale;

    @FXML
    private Button logoutBtn;

    @FXML
    private BorderPane mainBorder;

    @FXML
    private AnchorPane mainPane;

    @FXML
    private Button mySalesBtn;

    @FXML
    private Button productsBtn;

    @FXML
    private Button purchasesBtn;

    @FXML
    private Button receiptsBtn;

    @FXML
    private Button reportsBtn;

    @FXML
    private Button salesBtn;

    @FXML
    private Button settingsBtn;

    @FXML
    private Button suppliersBtn;

    @FXML
    private Label totalCustomersLabel;

    @FXML
    private Label totalOrdersLabel;

    @FXML
    private Label totalProductsLabel;

    @FXML
    private Label totalSalesLabel;

    @FXML
    private Button userManagementBtn;

    @FXML
    private Label userRoleLabel;

    private static final String ACTIVE_COLOR_STYLE =
            "-fx-background-color: #32B84A; -fx-background-radius: 8; -fx-font-weight: bold;";
    private static final String INACTIVE_COLOR_STYLE =
            "-fx-background-color: transparent; -fx-background-radius: 0; -fx-font-weight: normal;";

    private List<Node> dashboardNodes;
    private List<Button> navButtons;
    private final Map<Button, String> defaultStyles = new HashMap<>();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMMM yyyy"));
        dateLabel.setText(today);

        dashboardNodes = new ArrayList<>(mainPane.getChildren());

        navButtons = new ArrayList<>(List.of(
                dashboardBtn, productsBtn, inventoryBtn, suppliersBtn,
                purchasesBtn, salesBtn, customersBtn, receiptsBtn,
                reportsBtn, userManagementBtn, settingsBtn,
                backupRestoreBtn, mySalesBtn
        ));

        for (Button btn : navButtons) {
            if (btn != null) {
                defaultStyles.put(btn, stripColorStyle(btn.getStyle()));
            }
        }

        setActiveButton(dashboardBtn);
        loadDashboardSummary();
    }

    public void loadDashboardSummary() {
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (Statement stmt = conn.createStatement()) {
        
                try (ResultSet rs = stmt.executeQuery("SELECT COALESCE(SUM(net_amount), 0) AS total, COUNT(*) AS cnt FROM sales")) {
                    if (rs.next()) {
                        totalSalesLabel.setText(String.format("Rs. %,.2f", rs.getDouble("total")));
                        totalOrdersLabel.setText(String.valueOf(rs.getInt("cnt")));
                    }
                }
                try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) AS cnt FROM products")) {
                    if (rs.next()) totalProductsLabel.setText(String.valueOf(rs.getInt("cnt")));
                }
                try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) AS cnt FROM customers")) {
                    if (rs.next()) totalCustomersLabel.setText(String.valueOf(rs.getInt("cnt")));
                }

                
                try (ResultSet rs = stmt.executeQuery("SELECT sale_id, net_amount, payment_method FROM sales ORDER BY sale_date DESC LIMIT 1")) {
                    if (rs.next()) {
                        lblRecentSale.setText(String.format("Rs. %,.2f", rs.getDouble("net_amount")));
                        lblRecentOrder.setText("Invoice " + rs.getString("sale_id") + " (" + rs.getString("payment_method") + ")");
                    } else {
                        lblRecentSale.setText("No sales yet");
                        lblRecentOrder.setText("No orders yet");
                    }
                }
                try (ResultSet rs = stmt.executeQuery("SELECT product_name FROM products ORDER BY product_id DESC LIMIT 1")) {
                    if (rs.next()) lblRecentProduct.setText(rs.getString("product_name"));
                    else lblRecentProduct.setText("No products yet");
                }
                try (ResultSet rs = stmt.executeQuery("SELECT name FROM customers ORDER BY customer_id DESC LIMIT 1")) {
                    if (rs.next()) lblRecentCustomer.setText(rs.getString("name"));
                    else lblRecentCustomer.setText("No customers yet");
                }

                
                loadMonthlyChart(stmt);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadMonthlyChart(Statement stmt) throws SQLException {
        Map<YearMonth, Double> monthTotals = new LinkedHashMap<>();
        YearMonth current = YearMonth.now();
        for (int i = 5; i >= 0; i--) {
            monthTotals.put(current.minusMonths(i), 0.0);
        }

        String sql = "SELECT DATE_FORMAT(sale_date, '%Y-%m') AS ym, COALESCE(SUM(net_amount), 0) AS total "
                + "FROM sales WHERE sale_date >= DATE_SUB(CURDATE(), INTERVAL 6 MONTH) GROUP BY ym";
        try (ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                YearMonth ym = YearMonth.parse(rs.getString("ym"));
                if (monthTotals.containsKey(ym)) {
                    monthTotals.put(ym, rs.getDouble("total"));
                }
            }
        }

        double maxVal = 0;
        for (double val : monthTotals.values()) {
            if (val > maxVal) maxVal = val;
        }

        chartContainer.getChildren().clear();
        DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("MMM");

        for (Map.Entry<YearMonth, Double> entry : monthTotals.entrySet()) {
            double val = entry.getValue();
            double barHeight = (maxVal > 0) ? Math.max(12.0, (val / maxVal) * 125.0) : 12.0;

            String barColor;
            if (maxVal > 0 && val == maxVal) {
                barColor = "#159447";
            } else if (val > 0) {
                barColor = "#55BF7A";
            } else {
                barColor = "#B9E6C9";
            }

            Region bar = new Region();
            bar.setPrefWidth(45);
            bar.setPrefHeight(barHeight);
            bar.setMaxHeight(barHeight);
            bar.setStyle("-fx-background-color: " + barColor + "; -fx-background-radius: 6;");

            Tooltip tip = new Tooltip(entry.getKey().format(monthFmt) + ": Rs. " + String.format("%,.2f", val));
            Tooltip.install(bar, tip);

            Region spacer = new Region();
            VBox.setVgrow(spacer, Priority.ALWAYS);

            Label monthLbl = new Label(entry.getKey().format(monthFmt));
            monthLbl.setStyle("-fx-font-size: 12px; -fx-text-fill: #4a5568;");

            VBox col = new VBox(5, spacer, bar, monthLbl);
            col.setAlignment(Pos.BOTTOM_CENTER);
            chartContainer.getChildren().add(col);
        }
    }

    private String stripColorStyle(String style) {
        if (style == null) return "";
        StringBuilder kept = new StringBuilder();
        for (String part : style.split(";")) {
            String p = part.trim();
            if (p.isEmpty()) continue;
            if (p.startsWith("-fx-background-color")
                    || p.startsWith("-fx-background-radius")
                    || p.startsWith("-fx-font-weight")) {
                continue;
            }
            kept.append(p).append("; ");
        }
        return kept.toString();
    }

    public void setUserDetails(String username, String role) {
        currentUserLabel.setText(username);
        userRoleLabel.setText(role.toUpperCase());

        boolean isOwner = role.equalsIgnoreCase("OWNER");

        setButtonVisibility(inventoryBtn, isOwner);
        setButtonVisibility(suppliersBtn, isOwner);
        setButtonVisibility(purchasesBtn, isOwner);
        setButtonVisibility(reportsBtn, isOwner);
        setButtonVisibility(settingsBtn, isOwner);
        setButtonVisibility(userManagementBtn, isOwner);
        setButtonVisibility(backupRestoreBtn, isOwner);
        setButtonVisibility(mySalesBtn, !isOwner);
    }

    private void setButtonVisibility(Button button, boolean visible) {
        if (button != null) {
            button.setVisible(visible);
            button.setManaged(visible);
        }
    }

    private void setActiveButton(Button active) {
        for (Button btn : navButtons) {
            if (btn != null) {
                String base = defaultStyles.get(btn);
                if (btn == active) {
                    btn.setStyle(base + ACTIVE_COLOR_STYLE);
                } else {
                    btn.setStyle(base + INACTIVE_COLOR_STYLE);
                }
            }
        }
    }

    private void loadView(String fxmlName, Button activeBtn) throws IOException {
        Parent view = Disanayaka_store.LoadFxml(fxmlName);
        setAnchorAlignment(view);
        mainPane.getChildren().setAll(view);
        setActiveButton(activeBtn);
    }

    @FXML
    void openDashboard(ActionEvent event) {
        mainPane.getChildren().setAll(dashboardNodes);
        setActiveButton(dashboardBtn);
        loadDashboardSummary();
    }

    @FXML void openProducts(ActionEvent event) throws IOException {
        loadView("Product", productsBtn); 
    }
    
    @FXML void openInventory(ActionEvent event) throws IOException {
        loadView("Inventory", inventoryBtn); 
    }
    
    @FXML void openSuppliers(ActionEvent event) throws IOException { 
        loadView("Supplier", suppliersBtn); 
    }
    
    @FXML void openPurchases(ActionEvent event) throws IOException {
        loadView("Purchase", purchasesBtn);
    }
    
    @FXML void openSales(ActionEvent event) throws IOException { 
        loadView("Sales", salesBtn);
    }
    
    @FXML void openCustomers(ActionEvent event) throws IOException {
        loadView("Customer", customersBtn);
    }
    
    @FXML void openReceipts(ActionEvent event) throws IOException {
        loadView("Receipt", receiptsBtn); 
    }
    
    @FXML void openReports(ActionEvent event) throws IOException { 
        loadView("Report", reportsBtn); 
    }
    
    @FXML void openUserManagement(ActionEvent event) throws IOException { 
        loadView("UserManagement", userManagementBtn);
    }
    
    @FXML void openSettings(ActionEvent event) throws IOException {
        loadView("Settings", settingsBtn);
    }
    
    @FXML void openBackupRestore(ActionEvent event) throws IOException { 
        loadView("BackupRestore", backupRestoreBtn); 
    }
    
    @FXML void openMySales(ActionEvent event) throws IOException {
        loadView("MySales", mySalesBtn); 
    }

    @FXML
    void logout(ActionEvent event) throws IOException {
        Parent login = Disanayaka_store.LoadFxml("loging");
        Stage stage = (Stage) logoutBtn.getScene().getWindow();
        stage.setScene(new Scene(login));
        stage.centerOnScreen();
        stage.show();
    }

    private void setAnchorAlignment(Parent fxml) {
        AnchorPane.setTopAnchor(fxml, 0.0);
        AnchorPane.setBottomAnchor(fxml, 0.0);
        AnchorPane.setRightAnchor(fxml, 0.0);
        AnchorPane.setLeftAnchor(fxml, 0.0);
    }
}
