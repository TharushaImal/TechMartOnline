package com.techmart.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "inventory_logs")
@NamedQueries({
        @NamedQuery(
                name  = "InventoryLog.findByProduct",
                query = "SELECT l FROM InventoryLog l WHERE l.product.id = :productId ORDER BY l.changedAt DESC"
        ),
        @NamedQuery(
                name  = "InventoryLog.findByWarehouse",
                query = "SELECT l FROM InventoryLog l WHERE l.warehouse.id = :warehouseId ORDER BY l.changedAt DESC"
        ),
        @NamedQuery(
                name  = "InventoryLog.findByType",
                query = "SELECT l FROM InventoryLog l WHERE l.type = :type ORDER BY l.changedAt DESC"
        )
})
public class InventoryLog implements Serializable {

        private static final long serialVersionUID = 1L;


        public enum ChangeType {
                RESTOCK, SALE, RESERVATION, RELEASE, ADJUSTMENT
        }

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        @Column(name = "id", nullable = false, updatable = false)
        private Long id;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "inventory_id", referencedColumnName = "id", nullable = false)
        private Inventory inventory;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "products_id", referencedColumnName = "id", nullable = false)
        private Product product;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "warehouses_id", referencedColumnName = "id", nullable = false)
        private Warehouse warehouse;

        @ManyToOne(fetch = FetchType.LAZY)
        @JoinColumn(name = "changed_by", referencedColumnName = "id")
        private User changedBy;

        @Enumerated(EnumType.STRING)
        @Column(name = "type", nullable = false, length = 20)
        private ChangeType type;

        @Column(name = "qty_before", nullable = false, updatable = false)
        private int qtyBefore;

        @Column(name = "qty_change", nullable = false, updatable = false)
        private int qtyChange;

        @Column(name = "qty_after", nullable = false, updatable = false)
        private int qtyAfter;

        @Column(name = "changed_at", updatable = false)
        private LocalDateTime changedAt;

        @Column(name = "notes", length = 260)
        private String notes;


        @PrePersist
        protected void onCreate() {
                this.changedAt = LocalDateTime.now();
        }

        public InventoryLog() {
        }

        public InventoryLog(Long id, Inventory inventory, Product product, Warehouse warehouse, User changedBy, ChangeType type, int qtyBefore, int qtyChange, int qtyAfter, LocalDateTime changedAt, String notes) {
                this.id = id;
                this.inventory = inventory;
                this.product = product;
                this.warehouse = warehouse;
                this.changedBy = changedBy;
                this.type = type;
                this.qtyBefore = qtyBefore;
                this.qtyChange = qtyChange;
                this.qtyAfter = qtyAfter;
                this.changedAt = changedAt;
                this.notes = notes;
        }

        public InventoryLog(Inventory inventory, Product product, Warehouse warehouse, ChangeType type, int qtyBefore, int qtyChange, int qtyAfter) {
                this.inventory = inventory;
                this.product = product;
                this.warehouse = warehouse;
                this.type = type;
                this.qtyBefore = qtyBefore;
                this.qtyChange = qtyChange;
                this.qtyAfter = qtyAfter;
        }

        public Long getId() {
                return id;
        }

        public void setId(Long id) {
                this.id = id;
        }

        public Inventory getInventory() {
                return inventory;
        }

        public void setInventory(Inventory inventory) {
                this.inventory = inventory;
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

        public User getChangedBy() {
                return changedBy;
        }

        public void setChangedBy(User changedBy) {
                this.changedBy = changedBy;
        }

        public ChangeType getType() {
                return type;
        }

        public void setType(ChangeType type) {
                this.type = type;
        }

        public int getQtyBefore() {
                return qtyBefore;
        }

        public void setQtyBefore(int qtyBefore) {
                this.qtyBefore = qtyBefore;
        }

        public int getQtyChange() {
                return qtyChange;
        }

        public void setQtyChange(int qtyChange) {
                this.qtyChange = qtyChange;
        }

        public int getQtyAfter() {
                return qtyAfter;
        }

        public void setQtyAfter(int qtyAfter) {
                this.qtyAfter = qtyAfter;
        }

        public LocalDateTime getChangedAt() {
                return changedAt;
        }

        public void setChangedAt(LocalDateTime changedAt) {
                this.changedAt = changedAt;
        }

        public String getNotes() {
                return notes;
        }

        public void setNotes(String notes) {
                this.notes = notes;
        }

        @Override
        public String toString() {
                return "InventoryLog{id=" + id + ", type=" + type
                        + ", qtyBefore=" + qtyBefore + ", qtyChange=" + qtyChange
                        + ", qtyAfter=" + qtyAfter + "}";
        }
}
