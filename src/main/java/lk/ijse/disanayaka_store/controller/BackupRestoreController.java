
package lk.ijse.disanayaka_store.controller;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import javafx.stage.Window;

public class BackupRestoreController implements Initializable {

    @FXML
    private Label lblDate;

    @FXML
    private TextField txtBackupPath;

    @FXML
    private TextArea txtLog;

    @FXML
    private TextField txtRestorePath;

    // Database Details
    private final String DB_NAME = "disanayaka_stores";
    private final String DB_USER = "root";
    private final String DB_PASSWORD = "12345";

    @Override
    public void initialize(URL url, ResourceBundle rb) {

        // Display Current Date
        lblDate.setText(
                LocalDate.now().format(
                        DateTimeFormatter.ofPattern("dd MMM yyyy")
                )
        );

        // Initial Log
        txtLog.appendText(
                "====================================\n"
                + " DISANAYAKA STORES DATABASE MANAGER\n"
                + "====================================\n"
                + "Database : " + DB_NAME + "\n"
                + "Status   : System Ready\n"
                + "====================================\n\n"
        );
    }

    // Browse Backup Location
    @FXML
    void clickBrowseBackup(ActionEvent event) {

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Select Backup Location");

        chooser.setInitialFileName(
                "disanayaka_stores_backup.sql"
        );

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "SQL Files", "*.sql"
                )
        );

        File file = chooser.showSaveDialog(getWindow());

        if (file != null) {

            String path = file.getAbsolutePath();

            if (!path.toLowerCase().endsWith(".sql")) {
                path += ".sql";
            }

            txtBackupPath.setText(path);

            txtLog.appendText(
                    "Backup Location Selected:\n"
                    + path + "\n\n"
            );
        }
    }

    // Create Database Backup
    @FXML
    void clickBackupNow(ActionEvent event) {

        String path = txtBackupPath.getText();

        if (path == null || path.trim().isEmpty()) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Warning",
                    "Please select backup location!"
            );

            return;
        }

        File backupFile = new File(path);

        File parent = backupFile.getAbsoluteFile().getParentFile();

        if (parent == null || !parent.exists()) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Invalid Location",
                    "Selected folder does not exist!"
            );

            return;
        }

        if (backupFile.exists()) {

            Alert confirm = new Alert(
                    Alert.AlertType.CONFIRMATION
            );

            confirm.setTitle("Confirm Backup");
            confirm.setHeaderText("File Already Exists");
            confirm.setContentText(
                    "Do you want to replace the existing backup?"
            );

            if (confirm.showAndWait().orElse(ButtonType.CANCEL)
                    != ButtonType.OK) {
                return;
            }
        }

        File errorFile = new File(path + ".log");

        try {

            txtLog.appendText(
                    "Starting Database Backup...\n"
            );

            ProcessBuilder builder = new ProcessBuilder(
                    "mysqldump",
                    "--host=localhost",
                    "--port=3306",
                    "--user=" + DB_USER,
                    "--single-transaction",
                    "--routines",
                    "--triggers",
                    "--databases",
                    DB_NAME
            );

            // Set Password Without Putting It In Command Arguments
            builder.environment().put(
                    "MYSQL_PWD",
                    DB_PASSWORD
            );

            builder.redirectOutput(backupFile);
            builder.redirectError(errorFile);

            Process process = builder.start();

            int result = process.waitFor();

            if (result == 0
                    && backupFile.exists()
                    && backupFile.length() > 0) {

                txtLog.appendText(
                        "------------------------------------\n"
                        + "BACKUP SUCCESSFUL!\n"
                        + "Database : " + DB_NAME + "\n"
                        + "File     : " + path + "\n"
                        + "------------------------------------\n\n"
                );

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Backup Successful",
                        "Database Backup Created Successfully!"
                );

            } else {

                String error = readError(errorFile);

                backupFile.delete();

                txtLog.appendText(
                        "BACKUP FAILED!\n"
                        + error + "\n\n"
                );

                showAlert(
                        Alert.AlertType.ERROR,
                        "Backup Failed",
                        error
                );
            }

            errorFile.delete();

        } catch (IOException e) {

            txtLog.appendText(
                    "Backup Error: " + e.getMessage() + "\n\n"
            );

            showAlert(
                    Alert.AlertType.ERROR,
                    "Backup Error",
                    "MySQL mysqldump command was not found.\n"
                    + "Check MySQL installation and PATH."
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            txtLog.appendText(
                    "Backup operation interrupted!\n\n"
            );

            showAlert(
                    Alert.AlertType.ERROR,
                    "Interrupted",
                    "Backup operation was interrupted."
            );
        }
    }

    // Browse Restore File
    @FXML
    void clickBrowseRestore(ActionEvent event) {

        FileChooser chooser = new FileChooser();

        chooser.setTitle("Select SQL Backup File");

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "SQL Files", "*.sql"
                )
        );

        File file = chooser.showOpenDialog(getWindow());

        if (file != null) {

            txtRestorePath.setText(
                    file.getAbsolutePath()
            );

            txtLog.appendText(
                    "Restore File Selected:\n"
                    + file.getAbsolutePath() + "\n\n"
            );
        }
    }

    // Restore Database
    @FXML
    void clickRestoreNow(ActionEvent event) {

        String path = txtRestorePath.getText();

        if (path == null || path.trim().isEmpty()) {

            showAlert(
                    Alert.AlertType.WARNING,
                    "Warning",
                    "Please select SQL backup file!"
            );

            return;
        }

        File restoreFile = new File(path);

        if (!restoreFile.exists()
                || !restoreFile.isFile()
                || !restoreFile.getName().toLowerCase().endsWith(".sql")
                || restoreFile.length() == 0) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Invalid File",
                    "Please select a valid SQL backup file!"
            );

            return;
        }

        // Confirmation Before Restore
        Alert confirm = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirm.setTitle("Confirm Database Restore");
        confirm.setHeaderText("Database Restore Warning!");

        confirm.setContentText(
                "Restoring may overwrite existing database data.\n\n"
                + "Make sure you have a current backup.\n\n"
                + "Do you want to continue?"
        );

        if (confirm.showAndWait().orElse(ButtonType.CANCEL)
                != ButtonType.OK) {

            return;
        }

        File errorFile = new File(path + ".restore.log");

        try {

            txtLog.appendText(
                    "Starting Database Restore...\n"
            );

            ProcessBuilder builder = new ProcessBuilder(
                    "mysql",
                    "--host=localhost",
                    "--port=3306",
                    "--user=" + DB_USER
            );

            builder.environment().put(
                    "MYSQL_PWD",
                    DB_PASSWORD
            );

            builder.redirectInput(restoreFile);
            builder.redirectError(errorFile);

            Process process = builder.start();

            int result = process.waitFor();

            if (result == 0) {

                txtLog.appendText(
                        "------------------------------------\n"
                        + "RESTORE SUCCESSFUL!\n"
                        + "Database : " + DB_NAME + "\n"
                        + "File     : " + path + "\n"
                        + "------------------------------------\n\n"
                );

                showAlert(
                        Alert.AlertType.INFORMATION,
                        "Restore Successful",
                        "Database Restored Successfully!"
                );

            } else {

                String error = readError(errorFile);

                txtLog.appendText(
                        "RESTORE FAILED!\n"
                        + error + "\n\n"
                );

                showAlert(
                        Alert.AlertType.ERROR,
                        "Restore Failed",
                        error
                );
            }

            errorFile.delete();

        } catch (IOException e) {

            txtLog.appendText(
                    "Restore Error: " + e.getMessage() + "\n\n"
            );

            showAlert(
                    Alert.AlertType.ERROR,
                    "Restore Error",
                    "MySQL command was not found.\n"
                    + "Check MySQL installation and PATH."
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            txtLog.appendText(
                    "Restore operation interrupted!\n\n"
            );

            showAlert(
                    Alert.AlertType.ERROR,
                    "Interrupted",
                    "Restore operation was interrupted."
            );
        }
    }

    // Read Error File
    private String readError(File file) {

        try {

            return new String(
                    java.nio.file.Files.readAllBytes(
                            file.toPath()
                    )
            );

        } catch (IOException e) {

            return "Unable to read error log: "
                    + e.getMessage();
        }
    }

    // Get Current Window
    private Window getWindow() {

        return txtLog.getScene().getWindow();
    }

    // Display Alert
    private void showAlert(
            Alert.AlertType type,
            String title,
            String message) {

        Alert alert = new Alert(type);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}
