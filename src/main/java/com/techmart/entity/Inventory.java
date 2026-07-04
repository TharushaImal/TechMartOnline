package com.techmart.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "inventory")
@NamedQueries({
        @NamedQuery(
                name  = "Inventory.findByProduct",
                query = "SELECT i FROM Inventory i WHERE i.product.id = :productId"
        ),
        @NamedQuery(
                name  = "Inventory.findByWarehouse",
                query = "SELECT i FROM Inventory i WHERE i.warehouse.id = :warehouseId"
        ),
        @NamedQuery(
                name  = "Inventory.findByProductAndWarehouse",
                query = "SELECT i FROM Inventory i WHERE i.product.id = :productId AND i.warehouse.id = :warehouseId"
        ),
        @NamedQuery(
                name  = "Inventory.findLowStock",
                query = "SELECT i FROM Inventory i WHERE i.qty <= i.reorderLevel"
        )
})
public class Inventory implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "products_id", referencedColumnName = "id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouses_id", referencedColumnName = "id", nullable = false)
    private Warehouse warehouse;

    @Column(name = "qty", nullable = false)
    private int qty = 0;

    @Column(name = "reserved_qty")
    private int reservedQty = 0;

    @Column(name = "reorder_level")
    private int reorderLevel = 10;

    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;

    @OneToMany(mappedBy = "inventory", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<InventoryLog> logs;


    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.lastUpdated = LocalDateTime.now();
    }

    public Inventory() {
    }

    public Inventory(Long id, Product product, Warehouse warehouse, int qty, int reservedQty, int reorderLevel, LocalDateTime lastUpdated, List<InventoryLog> logs) {
        this.id = id;
        this.product = product;
        this.warehouse = warehouse;
        this.qty = qty;
        this.reservedQty = reservedQty;
        this.reorderLevel = reorderLevel;
        this.lastUpdated = lastUpdated;
        this.logs = logs;
    }

    public Inventory(Product product, Warehouse warehouse, int qty) {
        this.product = product;
        this.warehouse = warehouse;
        this.qty = qty;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public Warehouse getWarehouse() {
        return warehouse;
    }

    public void setWarehouse(Warehouse warehouse) {
        this.warehouse = warehouse;
    }

    public int getQty() {
        return qty;
    }

    public void setQty(int qty) {
        this.qty = qty;
    }

    public int getReservedQty() {
        return reservedQty;
    }

    public void setReservedQty(int reservedQty) {
        this.reservedQty = reservedQty;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    public LocalDateTime getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(LocalDateTime lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public List<InventoryLog> getLogs() {
        return logs;
    }

    public void setLogs(List<InventoryLog> logs) {
        this.logs = logs;
    }


    public int getAvailableQty() {
        return this.qty - this.reservedQty;
    }

    public boolean isLowStock() {
        return this.qty <= this.reorderLevel;
    }


    @Override
    public String toString() {
        return "Inventory{id=" + id + ", product=" + (product != null ? product.getSku() : "null")
                + ", warehouse=" + (warehouse != null ? warehouse.getName() : "null")
                + ", qty=" + qty + ", reserved=" + reservedQty + "}";
    }
}
