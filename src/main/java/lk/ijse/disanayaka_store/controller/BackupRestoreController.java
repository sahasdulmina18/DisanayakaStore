package lk.ijse.disanayaka_store.controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import lk.ijse.disanayaka_store.db.DBConnection;
import lk.ijse.disanayaka_store.model.tables.BackupLogTbl;

import java.io.File;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

public class BackupRestoreController implements Initializable {

    private final String DB_NAME = "disanayaka_stores";
    private final String DB_USER = "root";
    private final String DB_PASSWORD = "your_password"; // password nathnam "" danna

    @FXML
    private Label lblDate;

    @FXML
    private TextField txtBackupPath;

    @FXML
    private TextField txtRestorePath;

    @FXML
    private TableView<BackupLogTbl> tblLog;

    @FXML
    private TableColumn<BackupLogTbl, Integer> colId;

    @FXML
    private TableColumn<BackupLogTbl, String> colFile;

    @FXML
    private TableColumn<BackupLogTbl, String> colDate;

    @FXML
    private TableColumn<BackupLogTbl, String> colTime;

    @FXML
    private TableColumn<BackupLogTbl, String> colDoneBy;

    @FXML
    private TableColumn<BackupLogTbl, String> colStatus;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy");
        lblDate.setText(LocalDate.now().format(dateFormat));

        colId.setCellValueFactory(new PropertyValueFactory<>("logId"));
        colFile.setCellValueFactory(new PropertyValueFactory<>("fileName"));
        colDate.setCellValueFactory(new PropertyValueFactory<>("logDate"));
        colTime.setCellValueFactory(new PropertyValueFactory<>("logTime"));
        colDoneBy.setCellValueFactory(new PropertyValueFactory<>("doneBy"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        loadLogs();
    }

    @FXML
    void clickBrowseBackup(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Backup File");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQL Files", "*.sql"));
        chooser.setInitialFileName("disanayaka_stores_" + LocalDate.now() + ".sql");

        File file = chooser.showSaveDialog(txtBackupPath.getScene().getWindow());
        if (file != null) {
            txtBackupPath.setText(file.getAbsolutePath());
        }
    }

    @FXML
    void clickBackupNow(ActionEvent event) {
        String path = txtBackupPath.getText().trim();
        if (path.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Warning", "Please select a backup location first.");
            return;
        }

        File backupFile = new File(path);

        new Thread(() -> {
            try {
                List<String> cmd = new ArrayList<>();
                cmd.add("mysqldump");
                cmd.add("-u" + DB_USER);
                if (!DB_PASSWORD.isEmpty()) {
                    cmd.add("-p" + DB_PASSWORD);
                }
                cmd.add(DB_NAME);
                cmd.add("-r");
                cmd.add(backupFile.getAbsolutePath());

                ProcessBuilder pb = new ProcessBuilder(cmd);
                Process process = pb.start();
                int result = process.waitFor();

                Platform.runLater(() -> {
                    if (result == 0) {
                        saveLog(backupFile.getName(), "Backup Success");
                        loadLogs();
                        txtBackupPath.clear();
                        showAlert(Alert.AlertType.INFORMATION, "Success", "Database backup completed!");
                    } else {
                        saveLog(backupFile.getName(), "Backup Failed");
                        loadLogs();
                        showAlert(Alert.AlertType.ERROR, "Failed", "Backup failed. Check MySQL username or password.");
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    saveLog(backupFile.getName(), "Backup Failed");
                    loadLogs();
                    showAlert(Alert.AlertType.ERROR, "Error", e.getMessage());
                });
            }
        }).start();
    }

    @FXML
    void clickBrowseRestore(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Backup File");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQL Files", "*.sql"));

        File file = chooser.showOpenDialog(txtRestorePath.getScene().getWindow());
        if (file != null) {
            txtRestorePath.setText(file.getAbsolutePath());
        }
    }

    @FXML
    void clickRestoreNow(ActionEvent event) {
        String path = txtRestorePath.getText().trim();
        if (path.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Warning", "Please select an SQL file to restore.");
            return;
        }

        File sqlFile = new File(path);
        if (!sqlFile.exists()) {
            showAlert(Alert.AlertType.ERROR, "Error", "Selected file does not exist.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure? Current data in " + DB_NAME + " will be replaced.",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Confirm Restore");
        confirm.setHeaderText(null);
        confirm.showAndWait();

        if (confirm.getResult() != ButtonType.YES) {
            return;
        }

        new Thread(() -> {
            try {
                List<String> cmd = new ArrayList<>();
                cmd.add("mysql");
                cmd.add("-u" + DB_USER);
                if (!DB_PASSWORD.isEmpty()) {
                    cmd.add("-p" + DB_PASSWORD);
                }
                cmd.add(DB_NAME);

                ProcessBuilder pb = new ProcessBuilder(cmd);
                pb.redirectInput(sqlFile);
                Process process = pb.start();
                int result = process.waitFor();

                Platform.runLater(() -> {
                    if (result == 0) {
                        saveLog(sqlFile.getName(), "Restore Success");
                        loadLogs();
                        txtRestorePath.clear();
                        showAlert(Alert.AlertType.INFORMATION, "Success", "Database restored successfully!");
                    } else {
                        saveLog(sqlFile.getName(), "Restore Failed");
                        loadLogs();
                        showAlert(Alert.AlertType.ERROR, "Failed", "Restore failed. Check MySQL username or password.");
                    }
                });

            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    saveLog(sqlFile.getName(), "Restore Failed");
                    loadLogs();
                    showAlert(Alert.AlertType.ERROR, "Error", e.getMessage());
                });
            }
        }).start();
    }

    private void loadLogs() {
        ObservableList<BackupLogTbl> list = FXCollections.observableArrayList();
        String sql = "SELECT * FROM backup_log ORDER BY log_id DESC";

        try {
            Connection con = DBConnection.getInstance().getConnection();
            PreparedStatement pstm = con.prepareStatement(sql);
            ResultSet rst = pstm.executeQuery();

            while (rst.next()) {
                list.add(new BackupLogTbl(
                        rst.getInt("log_id"),
                        rst.getString("file_name"),
                        rst.getString("log_date"),
                        rst.getString("log_time"),
                        rst.getString("done_by"),
                        rst.getString("status")
                ));
            }
            tblLog.setItems(list);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void saveLog(String fileName, String status) {
        String sql = "INSERT INTO backup_log (file_name, log_date, log_time, done_by, status) VALUES (?, ?, ?, ?, ?)";
        String date = LocalDate.now().toString();
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));

        try {
            Connection con = DBConnection.getInstance().getConnection();
            PreparedStatement pstm = con.prepareStatement(sql);
            pstm.setString(1, fileName);
            pstm.setString(2, date);
            pstm.setString(3, time);
            pstm.setString(4, "Admin");
            pstm.setString(5, status);
            pstm.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}