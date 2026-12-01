package lk.ijse.disanayaka_store.model;

public class User {
    private String u_id;
    private String u_name;
    private String u_passord;
    private String u_fullName;
    private String u_role;
    private String u_status;

    public User() {
        
    }

    public User(String u_id, String u_name, String u_passord, String u_fullName, String u_role, String u_status) {
        this.u_id = u_id;
        this.u_name = u_name;
        this.u_passord = u_passord;
        this.u_fullName = u_fullName;
        this.u_role = u_role;
        this.u_status = u_status;
    }

    @Override
    public String toString() {
        return "User{" + "u_id=" + u_id + ", u_name=" + u_name + ", u_passord=" + u_passord + ", u_fullName=" + u_fullName + ", u_role=" + u_role + ", u_status=" + u_status + '}';
    }

    public String getU_id() {
        return u_id;
    }

    public void setU_id(String u_id) {
        this.u_id = u_id;
    }

    public String getU_name() {
        return u_name;
    }

    public void setU_name(String u_name) {
        this.u_name = u_name;
    }

    public String getU_passord() {
        return u_passord;
    }

    public void setU_passord(String u_passord) {
        this.u_passord = u_passord;
    }

    public String getU_fullName() {
        return u_fullName;
    }

    public void setU_fullName(String u_fullName) {
        this.u_fullName = u_fullName;
    }

    public String getU_role() {
        return u_role;
    }

    public void setU_role(String u_role) {
        this.u_role = u_role;
    }

    public String getU_status() {
        return u_status;
    }

    public void setU_status(String u_status) {
        this.u_status = u_status;
    }
    
    
    
    
    
}
