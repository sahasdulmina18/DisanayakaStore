package lk.ijse.disanayaka_store.controller;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import lk.ijse.disanayaka_store.Disanayaka_store;
import lk.ijse.disanayaka_store.db.DBConnection;

import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Properties;
import java.util.Random;
import java.util.ResourceBundle;

public class ForgotPasswordController implements Initializable {
    
    private final String SENDER_EMAIL = "sahasdulmina18@gmail.com";
    private final String APP_PASSWORD = "fztjshycwoaetjpg";

    @FXML private AnchorPane mainPane;
    @FXML private ImageView bgImage;
    @FXML private TextField txtUsername;
    @FXML private Button btnSendOtp;
    @FXML private Label lblOtpStatus;
    @FXML private TextField txtOtp;
    @FXML private Button btnVerifyOtp;
    @FXML private PasswordField txtNewPassword;
    @FXML private PasswordField txtConfirmPassword;
    @FXML private Button btnResetPassword;

    private String generatedOtp;
    private LocalDateTime otpExpiry;
    private boolean otpVerified = false;
    private String verifiedUsername;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        bgImage.fitWidthProperty().bind(mainPane.widthProperty());
        bgImage.fitHeightProperty().bind(mainPane.heightProperty());
    }

    public void setInitialUsername(String username) {
        if (username != null && !username.isEmpty()) {
            txtUsername.setText(username);
        }
    }

    @FXML
    void clickSendOtp(ActionEvent event) {
        String username = txtUsername.getText().trim();
        if (username.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Warning", "Please enter your username first.");
            return;
        }

        try {
            Connection con = DBConnection.getInstance().getConnection();

            // 1. Check active user exists
            String userSql = "SELECT user_id FROM users WHERE username = ? AND status = 'ACTIVE'";
            PreparedStatement pstmUser = con.prepareStatement(userSql);
            pstmUser.setString(1, username);
            ResultSet rsUser = pstmUser.executeQuery();
            if (!rsUser.next()) {
                showAlert(Alert.AlertType.ERROR, "Error", "Active user not found for username: " + username);
                return;
            }

            // 2. Get Owner email from database
            String ownerSql = "SELECT email FROM users WHERE role = 'OWNER' AND status = 'ACTIVE' AND email IS NOT NULL AND email <> '' LIMIT 1";
            PreparedStatement pstmOwner = con.prepareStatement(ownerSql);
            ResultSet rsOwner = pstmOwner.executeQuery();
            if (!rsOwner.next()) {
                showAlert(Alert.AlertType.ERROR, "Error", "Owner email is not configured in the database.");
                return;
            }

            String ownerEmail = rsOwner.getString("email").trim();

            // 3. Generate 6-digit OTP (valid for 5 minutes)
            generatedOtp = String.valueOf(100000 + new Random().nextInt(900000));
            otpExpiry = LocalDateTime.now().plusMinutes(5);
            otpVerified = false;
            verifiedUsername = username;

            btnSendOtp.setDisable(true);
            lblOtpStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #168bd0;");
            lblOtpStatus.setText("Sending OTP to owner's email...");

            // 4. Send email in background thread
            new Thread(() -> {
                try {
                    sendOtpEmail(ownerEmail, username, generatedOtp);
                    Platform.runLater(() -> {
                        btnSendOtp.setDisable(false);
                        btnSendOtp.setText("Resend OTP");
                        txtOtp.setDisable(false);
                        btnVerifyOtp.setDisable(false);
                        lblOtpStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #1b8a3d; -fx-font-weight: bold;");
                        lblOtpStatus.setText("OTP sent to " + maskEmail(ownerEmail) + " (valid for 5 mins)");
                    });
                } catch (Exception e) {
                    e.printStackTrace();
                    Platform.runLater(() -> {
                        btnSendOtp.setDisable(false);
                        lblOtpStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #B83232;");
                        lblOtpStatus.setText("Failed to send OTP email.");
                        showAlert(Alert.AlertType.ERROR, "Email Error", "Could not send OTP: " + e.getMessage());
                    });
                }
            }).start();

        } catch (SQLException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        }
    }

    @FXML
    void clickVerifyOtp(ActionEvent event) {
        String enteredOtp = txtOtp.getText().trim();
        if (enteredOtp.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Warning", "Please enter the OTP.");
            return;
        }
        if (generatedOtp == null || otpExpiry == null) {
            showAlert(Alert.AlertType.WARNING, "Warning", "Please request an OTP first.");
            return;
        }
        if (LocalDateTime.now().isAfter(otpExpiry)) {
            showAlert(Alert.AlertType.ERROR, "Expired", "OTP has expired. Please click Resend OTP.");
            return;
        }
        if (!enteredOtp.equals(generatedOtp)) {
            showAlert(Alert.AlertType.ERROR, "Invalid OTP", "Incorrect OTP. Please try again.");
            return;
        }

        // OTP Verified -> unlock password fields
        otpVerified = true;
        txtUsername.setDisable(true);
        btnSendOtp.setDisable(true);
        txtOtp.setDisable(true);
        btnVerifyOtp.setDisable(true);

        txtNewPassword.setDisable(false);
        txtConfirmPassword.setDisable(false);
        btnResetPassword.setDisable(false);

        lblOtpStatus.setStyle("-fx-font-size: 12px; -fx-text-fill: #1b8a3d; -fx-font-weight: bold;");
        lblOtpStatus.setText("✓ OTP Verified! Enter your new password below.");
    }

    @FXML
    void clickResetPassword(ActionEvent event) {
        if (!otpVerified || verifiedUsername == null) {
            showAlert(Alert.AlertType.ERROR, "Access Denied", "Verify OTP before changing password.");
            return;
        }

        String newPass = txtNewPassword.getText().trim();
        String confirmPass = txtConfirmPassword.getText().trim();

        if (newPass.isEmpty() || confirmPass.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Warning", "Please enter and confirm your new password.");
            return;
        }
        if (newPass.length() < 4) {
            showAlert(Alert.AlertType.WARNING, "Warning", "Password must be at least 4 characters.");
            return;
        }
        if (!newPass.equals(confirmPass)) {
            showAlert(Alert.AlertType.WARNING, "Warning", "Passwords do not match.");
            return;
        }

        String sql = "UPDATE users SET password_hash = ? WHERE username = ? AND status = 'ACTIVE'";
        try {
            Connection con = DBConnection.getInstance().getConnection();
            PreparedStatement pstm = con.prepareStatement(sql);
            pstm.setString(1, newPass);
            pstm.setString(2, verifiedUsername);

            if (pstm.executeUpdate() > 0) {
                showAlert(Alert.AlertType.INFORMATION, "Success", "Password changed successfully! Please login.");
                goToLogin();
            } else {
                showAlert(Alert.AlertType.ERROR, "Failed", "Could not update password.");
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", e.getMessage());
        }
    }

    @FXML
    void clickBackToLogin(ActionEvent event) {
        try {
            goToLogin();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void goToLogin() throws IOException {
        FXMLLoader loader = new FXMLLoader(Disanayaka_store.class.getResource("/views/loging.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) mainPane.getScene().getWindow();
        stage.setScene(new Scene(root));
        stage.centerOnScreen();
        stage.show();
    }

    private void sendOtpEmail(String toEmail, String username, String otp) throws Exception {
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(SENDER_EMAIL, APP_PASSWORD);
            }
        });

        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(SENDER_EMAIL));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
        message.setSubject("Disanayaka Stores - Password Reset OTP");
        message.setText("Password reset requested for user: " + username
                + "\n\nYour OTP Code is: " + otp
                + "\n\nThis code will expire in 5 minutes.");

        Transport.send(message);
    }

    private String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 2) return email;
        return email.substring(0, 2) + "***" + email.substring(atIndex);
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}