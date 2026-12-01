package lk.ijse.disanayaka_store.model.tables;

public class SupplierTbl {
    private int id;
    private String name;
    private String company;
    private String contact;
    private String email;
    private String category;

    public SupplierTbl() {
    }

    public SupplierTbl(int id, String name, String company, String contact, String email, String category) {
        this.id = id;
        this.name = name;
        this.company = company;
        this.contact = contact;
        this.email = email;
        this.category = category;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    
}

