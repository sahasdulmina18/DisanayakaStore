package lk.ijse.disanayaka_store.model.tables;

public class UserTbl {
    private int id;
    private String fullName;
    private String username;
    private String role;
    private String status;

    public UserTbl() {
    }

    public UserTbl(int id, String fullName, String username, String role, String status) {
        this.id = id;
        this.fullName = fullName;
        this.username = username;
        this.role = role;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    
}
