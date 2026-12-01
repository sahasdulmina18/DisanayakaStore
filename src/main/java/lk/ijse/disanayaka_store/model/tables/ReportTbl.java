package lk.ijse.disanayaka_store.model.tables;

public class ReportTbl {
    private String refNo;
    private String date;
    private String description;
    private int qty;
    private double amount;

    public ReportTbl() {
    }

    public ReportTbl(String refNo, String date, String description, int qty, double amount) {
        this.refNo = refNo;
        this.date = date;
        this.description = description;
        this.qty = qty;
        this.amount = amount;
    }

    public String getRefNo() {
        return refNo;
    }

    public void setRefNo(String refNo) {
        this.refNo = refNo;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getQty() {
        return qty;
    }

    public void setQty(int qty) {
        this.qty = qty;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }
    


}
