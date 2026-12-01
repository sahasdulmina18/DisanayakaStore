package lk.ijse.disanayaka_store.model.tables;

public class SaleCartTbl {
    private int productId;
    private String productName;
    private double buyingPrice;
    private double unitPrice;
    private int qty;
    private double total;

    public SaleCartTbl() {
    }

    public SaleCartTbl(int productId, String productName, double buyingPrice, double unitPrice, int qty, double total) {
        this.productId = productId;
        this.productName = productName;
        this.buyingPrice = buyingPrice;
        this.unitPrice = unitPrice;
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

    public double getBuyingPrice() {
        return buyingPrice;
    }

    public void setBuyingPrice(double buyingPrice) {
        this.buyingPrice = buyingPrice;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(double unitPrice) {
        this.unitPrice = unitPrice;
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
