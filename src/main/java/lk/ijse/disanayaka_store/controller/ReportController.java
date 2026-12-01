package lk.ijse.disanayaka_store.controller;


import java.net.URL;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;


public class ReportController implements Initializable {
    
    @FXML
    private Button btnClear;

    @FXML
    private Button btnExport;

    @FXML
    private Button btnGenerate;

    @FXML
    private Button btnPrint;

    @FXML
    private ComboBox<?> cmbReportType;

    @FXML
    private TableColumn<?, ?> colAmount;

    @FXML
    private TableColumn<?, ?> colDate;

    @FXML
    private TableColumn<?, ?> colDescription;

    @FXML
    private TableColumn<?, ?> colQty;

    @FXML
    private TableColumn<?, ?> colRefNo;

    @FXML
    private DatePicker dpFrom;

    @FXML
    private DatePicker dpTo;

    @FXML
    private Label lblDate;

    @FXML
    private Label lblNetProfit;

    @FXML
    private Label lblTotalPurchases;

    @FXML
    private Label lblTotalSales;

    @FXML
    private TableView<?> tblReport;

    @FXML
    void clickClearBtn(ActionEvent event) {

    }

    @FXML
    void clickExportReport(ActionEvent event) {

    }

    @FXML
    void clickGenerateReport(ActionEvent event) {

    }

    @FXML
    void clickPrintReport(ActionEvent event) {

    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
    }
    

       
}
