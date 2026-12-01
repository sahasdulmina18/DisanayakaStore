package lk.ijse.disanayaka_store.model.tables;

public class ReceiptTbl {
    private String receiptId;
    private String customer;
    private String date;
    private String method;
    private double amount;

    public ReceiptTbl() {
    }

    public ReceiptTbl(String receiptId, String customer, String date, String method, double amount) {
        this.receiptId = receiptId;
        this.customer = customer;
        this.date = date;
        this.method = method;
        this.amount = amount;
    }

    public String getReceiptId() {
        return receiptId;
    }

    public void setReceiptId(String receiptId) {
        this.receiptId = receiptId;
    }

    public String getCustomer() {
        return customer;
    }

    public void setCustomer(String customer) {
        this.customer = customer;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    
}