package lk.ijse.disanayaka_store.model.tables;

public class InventoryTbl {
    private String sku;
    private String description;
    private int stock;
    private int reorder;
    private String restocked;
    private String health;

    public InventoryTbl() {
    }

    public InventoryTbl(String sku, String description, int stock, int reorder, String restocked, String health) {
        this.sku = sku;
        this.description = description;
        this.stock = stock;
        this.reorder = reorder;
        this.restocked = restocked;
        this.health = health;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getStock() {
        return stock;
    }

    public void setStock(int stock) {
        this.stock = stock;
    }

    public int getReorder() {
        return reorder;
    }

    public void setReorder(int reorder) {
        this.reorder = reorder;
    }

    public String getRestocked() {
        return restocked;
    }

    public void setRestocked(String restocked) {
        this.restocked = restocked;
    }

    public String getHealth() {
        return health;
    }

    public void setHealth(String health) {
        this.health = health;
    }

    
}