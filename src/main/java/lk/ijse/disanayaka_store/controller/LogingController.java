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
    void clickForgotPassword(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(
            Disanayaka_store.class.getResource("/views/ForgotPassword.fxml")
        );
        Parent root = loader.load();
        ForgotPasswordController controller = loader.getController();
        controller.setInitialUsername(getUserName.getText().trim());

        Stage stage = (Stage) forgetPassword.getScene().getWindow();
        stage.setScene(new Scene(root));
        stage.centerOnScreen();
        stage.show();
    }
}
