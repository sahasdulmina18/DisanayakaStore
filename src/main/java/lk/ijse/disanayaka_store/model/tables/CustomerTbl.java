package lk.ijse.disanayaka_store.model.tables;

public class CustomerTbl {
    private int id;
    private String name;
    private String nic;
    private String contact;
    private String address;
    private double credit;

    public CustomerTbl() {
    }

    public CustomerTbl(int id, String name, String nic, String contact, String address, double credit) {
        this.id = id;
        this.name = name;
        this.nic = nic;
        this.contact = contact;
        this.address = address;
        this.credit = credit;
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

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public double getCredit() {
        return credit;
    }

    public void setCredit(double credit) {
        this.credit = credit;
    }

    
}
