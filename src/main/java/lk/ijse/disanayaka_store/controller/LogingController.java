package lk.ijse.disanayaka_store.controller;

import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import lk.ijse.disanayaka_store.Disanayaka_store;
import lk.ijse.disanayaka_store.db.DBConnection;

public class LogingController implements Initializable {

    public static int loggedUserId = 1;
    public static String loggedUsername = "admin";
    public static String loggedRole = "OWNER";

    @FXML 
    private AnchorPane mainPane;
    
    @FXML 
    private ImageView bgImage;
    
    @FXML 
    private ImageView eyeIcon;
    
    @FXML 
    private Hyperlink forgetPassword;
    
    @FXML 
    private PasswordField getPassword;
    
    @FXML 
    private TextField getPasswordText;
    
    @FXML 
    private TextField getUserName;
    
    @FXML 
    private Button logingBtn;
    

    private boolean passwordVisible = false;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        bgImage.fitWidthProperty().bind(mainPane.widthProperty());
        bgImage.fitHeightProperty().bind(mainPane.heightProperty());
        getPasswordText.textProperty().bindBidirectional(getPassword.textProperty());
    }

    @FXML
    void togglePassword(MouseEvent event) {
        passwordVisible = !passwordVisible;
        getPasswordText.setVisible(passwordVisible);
        getPasswordText.setManaged(passwordVisible);
        getPassword.setVisible(!passwordVisible);
        getPassword.setManaged(!passwordVisible);
        eyeIcon.setOpacity(passwordVisible ? 1.0 : 0.55);

        if (passwordVisible) {
            getPasswordText.requestFocus();
            getPasswordText.positionCaret(getPasswordText.getText().length());
        } else {
            getPassword.requestFocus();
            getPassword.positionCaret(getPassword.getText().length());
        }
    }

    @FXML
    void clickLog(ActionEvent event) throws IOException {
        String username = getUserName.getText().trim();
        String password = getPassword.getText().trim();
        if (username.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "User Name is required").show();
            return;
        }
        if (password.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Password is required").show();
            return;
        }

        try {
            Connection conn = DBConnection.getInstance().getConnection();
            PreparedStatement pstmt = conn.prepareStatement(
                    "SELECT * FROM users WHERE username = ? AND password_hash = ? AND status = 'ACTIVE'"
            );
            pstmt.setString(1, username);
            pstmt.setString(2, password);

            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                int userId = rs.getInt("user_id");
                String role = rs.getString("role");

                loggedUserId = userId;
                loggedUsername = username;
                loggedRole = role;

                FXMLLoader loader = new FXMLLoader(
                        Disanayaka_store.class.getResource("/views/DashBoard.fxml")
                );
                Parent dashboard = loader.load();
                DashboardController controller = loader.getController();
                controller.setUserDetails(username, role);
                Stage stage = (Stage) logingBtn.getScene().getWindow();
                stage.setScene(new Scene(dashboard));
                stage.centerOnScreen();
                stage.show();
            } else {
                new Alert(Alert.AlertType.ERROR, "Invalid username or password!").show();
            }
            rs.close();
            pstmt.close();
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Login Error: " + e.getMessage()).show();
        }
    }

    @FXML
    void clickForgotPassword(ActionEvent event) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reset Password");
        dialog.setHeaderText("Reset Account Password\nVerify using Store Contact No or Owner Password");

        ButtonType resetBtnType = new ButtonType("Reset Password", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(resetBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(12);
        grid.setPadding(new Insets(20, 20, 10, 20));

        TextField txtResetUser = new TextField(getUserName.getText().trim());
        txtResetUser.setPromptText("Enter username");

        PasswordField txtVerify = new PasswordField();
        txtVerify.setPromptText("Store Contact No or Owner Password");

        PasswordField txtNewPass = new PasswordField();
        txtNewPass.setPromptText("Minimum 4 characters");

        PasswordField txtConfirmPass = new PasswordField();
        txtConfirmPass.setPromptText("Re-enter new password");

        grid.add(new Label("Username :"), 0, 0);
        grid.add(txtResetUser, 1, 0);
        grid.add(new Label("Security Verification :"), 0, 1);
        grid.add(txtVerify, 1, 1);
        grid.add(new Label("New Password :"), 0, 2);
        grid.add(txtNewPass, 1, 2);
        grid.add(new Label("Confirm Password :"), 0, 3);
        grid.add(txtConfirmPass, 1, 3);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == resetBtnType) {
            String username = txtResetUser.getText().trim();
            String verification = txtVerify.getText().trim();
            String newPass = txtNewPass.getText().trim();
            String confirmPass = txtConfirmPass.getText().trim();

            if (username.isEmpty() || verification.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
                new Alert(Alert.AlertType.WARNING, "All fields are required!").show();
                return;
            }
            if (newPass.length() < 4) {
                new Alert(Alert.AlertType.WARNING, "New password must be at least 4 characters!").show();
                return;
            }
            if (!newPass.equals(confirmPass)) {
                new Alert(Alert.AlertType.WARNING, "Passwords do not match!").show();
                return;
            }

            try {
                Connection conn = DBConnection.getInstance().getConnection();

                boolean userExists = false;
                try (PreparedStatement userStmt = conn.prepareStatement(
                        "SELECT user_id FROM users WHERE username = ?")) {
                    userStmt.setString(1, username);
                    try (ResultSet rs = userStmt.executeQuery()) {
                        userExists = rs.next();
                    }
                }
                if (!userExists) {
                    new Alert(Alert.AlertType.ERROR, "Username not found!").show();
                    return;
                }

                boolean verified = false;
                try (PreparedStatement storeStmt = conn.prepareStatement(
                        "SELECT contact FROM store_settings WHERE setting_id = 1")) {
                    try (ResultSet rs = storeStmt.executeQuery()) {
                        if (rs.next() && verification.equals(rs.getString("contact"))) {
                            verified = true;
                        }
                    }
                }

                if (!verified) {
                    try (PreparedStatement ownerStmt = conn.prepareStatement(
                            "SELECT user_id FROM users WHERE role = 'OWNER' AND status = 'ACTIVE' AND password_hash = ?")) {
                        ownerStmt.setString(1, verification);
                        try (ResultSet rs = ownerStmt.executeQuery()) {
                            if (rs.next()) {
                                verified = true;
                            }
                        }
                    }
                }

                if (!verified) {
                    new Alert(Alert.AlertType.ERROR, "Invalid Store Contact No or Owner Password!").show();
                    return;
                }

                try (PreparedStatement updateStmt = conn.prepareStatement(
                        "UPDATE users SET password_hash = ? WHERE username = ?")) {
                    updateStmt.setString(1, newPass);
                    updateStmt.setString(2, username);
                    if (updateStmt.executeUpdate() > 0) {
                        new Alert(Alert.AlertType.INFORMATION,
                                "Password reset successfully! You can now login with your new password.").show();
                        getUserName.setText(username);
                        getPassword.clear();
                    }
                }

            } catch (SQLException e) {
                e.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Database error: " + e.getMessage()).show();
            }
        }
    }
}
