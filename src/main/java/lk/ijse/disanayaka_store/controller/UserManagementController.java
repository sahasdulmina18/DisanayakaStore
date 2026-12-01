
package lk.ijse.disanayaka_store.controller;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import lk.ijse.disanayaka_store.db.DBConnection;
import lk.ijse.disanayaka_store.model.tables.UserTbl;

public class UserManagementController implements Initializable {

    @FXML private Label lblTotalUsers;
    @FXML private Label lblDate;
    @FXML private ComboBox<String> cmbSearchType;
    @FXML private TextField txtSearch;

    @FXML private TextField txtUserId;
    @FXML private TextField txtFullName;
    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private ComboBox<String> cmbRole;
    @FXML private ComboBox<String> cmbStatus;

    @FXML private TableView<UserTbl> tblUsers;
    @FXML private TableColumn<UserTbl, Integer> colId;
    @FXML private TableColumn<UserTbl, String> colFullName;
    @FXML private TableColumn<UserTbl, String> colUsername;
    @FXML private TableColumn<UserTbl, String> colRole;
    @FXML private TableColumn<UserTbl, String> colStatus;

    private final String NAME_REGEX = "^[A-Za-z][A-Za-z .'-]{1,99}$";
    private final String USERNAME_REGEX = "^[A-Za-z0-9_]{3,30}$";
    private final String NUMBER_REGEX = "^\\d{1,9}$";

    private static final String SEARCH_BY_USERNAME = "By Username";
    private static final String SEARCH_BY_NAME = "By Full Name";
    private static final String SEARCH_BY_ID = "By User ID";

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblDate.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));

        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colFullName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));

        cmbSearchType.setItems(FXCollections.observableArrayList(
                SEARCH_BY_USERNAME, SEARCH_BY_NAME, SEARCH_BY_ID
        ));
        cmbSearchType.getSelectionModel().selectFirst();

        cmbRole.setItems(FXCollections.observableArrayList("OWNER", "CASHIER"));
        cmbStatus.setItems(FXCollections.observableArrayList("ACTIVE", "INACTIVE"));

        tblUsers.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                fillFormFromDb(newV.getId());
            }
        });

        loadUserTable();
    }

    private void fillFormFromDb(int userId) {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setInt(1, userId);
                try (ResultSet rs = pstmt.executeQuery()) {
                    if (rs.next()) {
                        txtUserId.setText(String.valueOf(rs.getInt("user_id")));
                        txtFullName.setText(rs.getString("full_name"));
                        txtUsername.setText(rs.getString("username"));
                        txtPassword.setText(rs.getString("password_hash"));
                        cmbRole.setValue(rs.getString("role"));
                        cmbStatus.setValue(rs.getString("status"));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    void clickAddUser(ActionEvent event) {
        String fullName = txtFullName.getText().trim();
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText().trim();
        String role = cmbRole.getValue();
        String status = cmbStatus.getValue();

        if (!validateInputs(fullName, username, password, role, status)) return;

        String sql = "INSERT INTO users (full_name, username, password_hash, role, status) VALUES (?, ?, ?, ?, ?)";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, fullName);
                pstmt.setString(2, username);
                pstmt.setString(3, password);
                pstmt.setString(4, role);
                pstmt.setString(5, status);

                if (pstmt.executeUpdate() > 0) {
                    new Alert(Alert.AlertType.INFORMATION, "User added successfully!").show();
                    cleanFields();
                    loadUserTable();
                }
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            new Alert(Alert.AlertType.WARNING, "This username already exists!").show();
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to add user!").show();
        }
    }

    @FXML
    void clickUpdateUser(ActionEvent event) {
        if (txtUserId.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Select a user from the table first").show();
            return;
        }
        int id = Integer.parseInt(txtUserId.getText().trim());
        String fullName = txtFullName.getText().trim();
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText().trim();
        String role = cmbRole.getValue();
        String status = cmbStatus.getValue();

        if (!validateInputs(fullName, username, password, role, status)) return;

        if (id == LogingController.loggedUserId && "INACTIVE".equals(status)) {
            new Alert(Alert.AlertType.WARNING, "You cannot deactivate your own logged-in account!").show();
            return;
        }

        String sql = "UPDATE users SET full_name=?, username=?, password_hash=?, role=?, status=? WHERE user_id=?";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                pstmt.setString(1, fullName);
                pstmt.setString(2, username);
                pstmt.setString(3, password);
                pstmt.setString(4, role);
                pstmt.setString(5, status);
                pstmt.setInt(6, id);

                if (pstmt.executeUpdate() > 0) {
                    new Alert(Alert.AlertType.INFORMATION, "User updated successfully!").show();
                    cleanFields();
                    loadUserTable();
                }
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            new Alert(Alert.AlertType.WARNING, "This username already exists!").show();
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to update user!").show();
        }
    }

    @FXML
    void clickDeleteUser(ActionEvent event) {
        if (txtUserId.getText().trim().isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Select a user from the table first").show();
            return;
        }
        int id = Integer.parseInt(txtUserId.getText().trim());
        if (id == LogingController.loggedUserId) {
            new Alert(Alert.AlertType.WARNING, "You cannot delete your currently logged-in account!").show();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to delete this user?", ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> choice = confirm.showAndWait();

        if (choice.isPresent() && choice.get() == ButtonType.YES) {
            String sql = "DELETE FROM users WHERE user_id = ?";
            try {
                Connection conn = DBConnection.getInstance().getConnection();
                try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                    pstmt.setInt(1, id);
                    if (pstmt.executeUpdate() > 0) {
                        new Alert(Alert.AlertType.INFORMATION, "User deleted successfully!").show();
                        cleanFields();
                        loadUserTable();
                    }
                }
            } catch (SQLException e) {
                e.printStackTrace();
                new Alert(Alert.AlertType.ERROR, "Unable to delete user!").show();
            }
        }
    }

    @FXML
    void clickSearchUser(ActionEvent event) {
        String keyword = txtSearch.getText().trim();
        String type = cmbSearchType.getValue();

        if (keyword.isEmpty()) {
            loadUserTable();
            return;
        }

        if (SEARCH_BY_ID.equals(type)) {
            if (!keyword.matches(NUMBER_REGEX)) {
                new Alert(Alert.AlertType.WARNING, "User ID must be a number").show();
                return;
            }
            fillTable("WHERE user_id = ?", keyword);
        } else if (SEARCH_BY_NAME.equals(type)) {
            fillTable("WHERE full_name LIKE ?", "%" + keyword + "%");
        } else {
            fillTable("WHERE username LIKE ?", "%" + keyword + "%");
        }
    }

    @FXML
    void clickClearBtn(ActionEvent event) {
        cleanFields();
        tblUsers.getSelectionModel().clearSelection();
    }

    private void loadUserTable() {
        fillTable("", null);
    }

    private void fillTable(String whereClause, String param) {
        List<UserTbl> list = new ArrayList<>();
        String sql = "SELECT user_id, full_name, username, role, status FROM users " + whereClause + " ORDER BY user_id";
        try {
            Connection conn = DBConnection.getInstance().getConnection();
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {
                if (param != null) {
                    pstmt.setString(1, param);
                }
                try (ResultSet rs = pstmt.executeQuery()) {
                    while (rs.next()) {
                        list.add(new UserTbl(
                                rs.getInt("user_id"),
                                rs.getString("full_name"),
                                rs.getString("username"),
                                rs.getString("role"),
                                rs.getString("status")
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Unable to load users!").show();
        }
        tblUsers.setItems(FXCollections.observableArrayList(list));
        lblTotalUsers.setText(String.valueOf(list.size()));
    }

    private boolean validateInputs(String fullName, String username, String password, String role, String status) {
        if (!fullName.matches(NAME_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Invalid Full Name").show();
            return false;
        }
        if (!username.matches(USERNAME_REGEX)) {
            new Alert(Alert.AlertType.WARNING, "Username must be 3-30 letters, numbers, or underscores").show();
            return false;
        }
        if (password.length() < 4) {
            new Alert(Alert.AlertType.WARNING, "Password must be at least 4 characters").show();
            return false;
        }
        if (role == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a Role").show();
            return false;
        }
        if (status == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a Status").show();
            return false;
        }
        return true;
    }

    private void cleanFields() {
        txtUserId.clear();
        txtFullName.clear();
        txtUsername.clear();
        txtPassword.clear();
        cmbRole.setValue(null);
        cmbStatus.setValue(null);
    }
}

