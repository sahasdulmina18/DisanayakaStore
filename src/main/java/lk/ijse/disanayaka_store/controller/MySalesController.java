package lk.ijse.disanayaka_store.controller;

import java.net.URL;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.cell.PropertyValueFactory;
import lk.ijse.disanayaka_store.db.DBConnection;
import lk.ijse.disanayaka_store.model.tables.MySaleTbl;

public class MySalesController implements Initializable {

    @FXML 
    private Label lblCashierName;
    
    @FXML 
    private Label lblDate;
    
    @FXML 
    private DatePicker dpFrom;
    
    @FXML 
    private DatePicker dpTo;
    
    @FXML 
    private Label lblTodaySales;
    
    @FXML 
    private Label lblTotalOrders;
    
    @FXML 
    private Label lblTotalRevenue;
    

    @FXML 
    private TableView<MySaleTbl> tblMySales;
    
    @FXML 
    private TableColumn<MySaleTbl, String> colSaleId;
    
    @FXML 
    private TableColumn<MySaleTbl, String> colDateTime;
    
    @FXML 
    private TableColumn<MySaleTbl, String> colCustomer;
    
    @FXML 
    private TableColumn<MySaleTbl, String> colMethod;
    
    @FXML 
    private TableColumn<MySaleTbl, Double> colNetAmount;
    
    @FXML 
    private TableColumn<MySaleTbl, Double> colPaidAmount;
    

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblCashierName.setText(LogingController.loggedUsername);
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));

        colSaleId.setCellValueFactory(new PropertyValueFactory<>("saleId"));
        colDateTime.setCellValueFactory(new PropertyValueFactory<>("dateTime"));
        colCustomer.setCellValueFactory(new PropertyValueFactory<>("customer"));
        colMethod.setCellValueFactory(new PropertyValueFactory<>("method"));
        colNetAmount.setCellValueFactory(new PropertyValueFactory<>("netAmount"));
        colPaidAmount.setCellValueFactory(new PropertyValueFactory<>("paidAmount"));

        dpFrom.setValue(LocalDate.now().withDayOfMonth(1));
        dpTo.setValue(LocalDate.now());

        loadTodaySummary();
        loadSalesTable(dpFrom.getValue(), dpTo.getValue());
    }

    private void loadTodaySummary() {
        String sql = "SELECT COALESCE(SUM(net_amount), 0) AS today_total FROM sales "
                + "WHERE user_id = ? AND DATE(sale_date) = CURRENT_DATE";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, LogingController.loggedUserId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        lblTodaySales.setText(String.format("Rs. %,.2f", rs.getDouble("today_total")));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadSalesTable(LocalDate from, LocalDate to) {
        List<MySaleTbl> list = new ArrayList<>();
        double totalRev = 0;

        String sql = "SELECT s.sale_id, s.sale_date, COALESCE(c.name, 'Walk-in Customer') AS cust, "
                + "s.payment_method, s.net_amount, s.paid_amount "
                + "FROM sales s LEFT JOIN customers c ON s.customer_id = c.customer_id "
                + "WHERE s.user_id = ? AND DATE(s.sale_date) BETWEEN ? AND ? "
                + "ORDER BY s.sale_date DESC";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, LogingController.loggedUserId);
                pstmt.setDate(2, Date.valueOf(from));
                pstmt.setDate(3, Date.valueOf(to));
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        double net = rs.getDouble("net_amount");
                        totalRev += net;
                        list.add(new MySaleTbl(
                                rs.getString("sale_id"),
                                rs.getString("sale_date"),
                                rs.getString("cust"),
                                rs.getString("payment_method"),
                                net,
                                rs.getDouble("paid_amount")
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to load sales history!").show();
        }

        tblMySales.setItems(FXCollections.observableArrayList(list));
        lblTotalOrders.setText(String.valueOf(list.size()));
        lblTotalRevenue.setText(String.format("Rs. %,.2f", totalRev));
    }

    @FXML
    void clickFilter(ActionEvent event) {
        if (dpFrom.getValue() == null || dpTo.getValue() == null) {
            new Alert(Alert.AlertType.WARNING, "Please select both dates").show();
            return;
        }
        loadSalesTable(dpFrom.getValue(), dpTo.getValue());
    }

    @FXML
    void clickReset(ActionEvent event) {
        dpFrom.setValue(LocalDate.now().withDayOfMonth(1));
        dpTo.setValue(LocalDate.now());
        loadTodaySummary();
        loadSalesTable(dpFrom.getValue(), dpTo.getValue());
    }

    @FXML
    void clickViewReceipt(ActionEvent event) {
        MySaleTbl selected = tblMySales.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Select an invoice from the table first").show();
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("Invoice  : ").append(selected.getSaleId()).append("\n");
        sb.append("Date     : ").append(selected.getDateTime()).append("\n");
        sb.append("Customer : ").append(selected.getCustomer()).append("\n");
        sb.append("------------------------------------------\n");

        String sql = "SELECT p.product_name, sd.unit_price, sd.quantity, sd.total "
                + "FROM sale_details sd JOIN products p ON sd.product_id = p.product_id "
                + "WHERE sd.sale_id = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, selected.getSaleId());
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        sb.append(String.format("%-20s x%-3d  Rs. %,.2f\n",
                                rs.getString("product_name"),
                                rs.getInt("quantity"),
                                rs.getDouble("total")));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        sb.append("------------------------------------------\n");
        sb.append(String.format("NET TOTAL : Rs. %,.2f\n", selected.getNetAmount()));

        TextArea area = new TextArea(sb.toString());
        area.setEditable(false);
        area.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 12px;");

        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.setTitle("Invoice Details - " + selected.getSaleId());
        dialog.setHeaderText("Items Sold");
        dialog.getDialogPane().setContent(area);
        dialog.showAndWait();
    }
}