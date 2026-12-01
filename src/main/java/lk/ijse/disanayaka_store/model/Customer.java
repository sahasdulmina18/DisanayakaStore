package lk.ijse.disanayaka_store.model;

public class Customer {
    private int customerId;
    private String name;
    private String nic;
    private String contact;
    private String email;
    private String address;
    private double creditBalance;

    public Customer() {
    }

    public Customer(int customerId, String name, String nic, String contact, String email, String address, double creditBalance) {
        this.customerId = customerId;
        this.name = name;
        this.nic = nic;
        this.contact = contact;
        this.email = email;
        this.address = address;
        this.creditBalance = creditBalance;
    }

    @Override
    public String toString() {
        return "Customer{" + "customerId=" + customerId + ", name=" + name + ", nic=" + nic + ", contact=" + contact + ", email=" + email + ", address=" + address + ", creditBalance=" + creditBalance + '}';
    }

    public int getCustomerId() {
        return customerId;
    }

    public void setCustomerId(int customerId) {
        this.customerId = customerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getNic() {
        return nic;
    }

    public void setNic(String nic) {
        this.nic = nic;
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

    public double getCreditBalance() {
        return creditBalance;
    }

    public void setCreditBalance(double creditBalance) {
        this.creditBalance = creditBalance;
    }

    
}
