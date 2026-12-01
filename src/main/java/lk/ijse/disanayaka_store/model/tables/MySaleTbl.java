package lk.ijse.disanayaka_store.model.tables;

public class MySaleTbl {
    private String saleId;
    private String dateTime;
    private String customer;
    private String method;
    private double netAmount;
    private double paidAmount;

    public MySaleTbl() {
    }

    public MySaleTbl(String saleId, String dateTime, String customer, String method, double netAmount, double paidAmount) {
        this.saleId = saleId;
        this.dateTime = dateTime;
        this.customer = customer;
        this.method = method;
        this.netAmount = netAmount;
        this.paidAmount = paidAmount;
    }

    public String getSaleId() {
        return saleId;
    }

    public void setSaleId(String saleId) {
        this.saleId = saleId;
    }

    public String getDateTime() {
        return dateTime;
    }

    public void setDateTime(String dateTime) {
        this.dateTime = dateTime;
    }

    public String getCustomer() {
        return customer;
    }

    public void setCustomer(String customer) {
        this.customer = customer;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public double getNetAmount() {
        return netAmount;
    }

    public void setNetAmount(double netAmount) {
        this.netAmount = netAmount;
    }

    public double getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(double paidAmount) {
        this.paidAmount = paidAmount;
    }

    
}