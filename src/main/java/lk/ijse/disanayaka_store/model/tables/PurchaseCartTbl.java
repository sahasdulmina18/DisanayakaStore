package lk.ijse.disanayaka_store.model.tables;

public class PurchaseCartTbl {
    private int productId;
    private String productName;
    private double unitCost;
    private int qty;
    private double total;

    public PurchaseCartTbl() {
    }

    public PurchaseCartTbl(int productId, String productName, double unitCost, int qty, double total) {
        this.productId = productId;
        this.productName = productName;
        this.unitCost = unitCost;
        this.qty = qty;
        this.total = total;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public double getUnitCost() {
        return unitCost;
    }

    public void setUnitCost(double unitCost) {
        this.unitCost = unitCost;
    }

    public int getQty() {
        return qty;
    }

    public void setQty(int qty) {
        this.qty = qty;
    }

    public double getTotal() {
        return total;
    }

    public void setTotal(double total) {
        this.total = total;
    }
    

    
}
