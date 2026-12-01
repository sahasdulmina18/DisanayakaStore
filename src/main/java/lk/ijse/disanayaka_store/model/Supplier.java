package lk.ijse.disanayaka_store.model;

public class Supplier {
    private int supplierId;
    private String name;
    private String company;
    private String contact;
    private String email;
    private String address;
    private int categoryId;

    public Supplier() {
    }

    public Supplier(int supplierId, String name, String company, String contact, String email, String address, int categoryId) {
        this.supplierId = supplierId;
        this.name = name;
        this.company = company;
        this.contact = contact;
        this.email = email;
        this.address = address;
        this.categoryId = categoryId;
    }

    @Override
    public String toString() {
        return "Supplier{" + "supplierId=" + supplierId + ", name=" + name + ", company=" + company + ", contact=" + contact + ", email=" + email + ", address=" + address + ", categoryId=" + categoryId + '}';
    }

    public int getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(int supplierId) {
        this.supplierId = supplierId;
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

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    
}
