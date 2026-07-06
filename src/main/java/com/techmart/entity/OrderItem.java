package com.techmart.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
@NamedQueries({
        @NamedQuery(
                name  = "OrderItem.findByOrder",
                query = "SELECT oi FROM OrderItem oi WHERE oi.order.id = :orderId"
        ),
        @NamedQuery(
                name  = "OrderItem.findByProduct",
                query = "SELECT oi FROM OrderItem oi WHERE oi.product.id = :productId"
        )
})
public class OrderItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "orders_id", referencedColumnName = "id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "products_id", referencedColumnName = "id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouses_id", referencedColumnName = "id", nullable = false)
    private Warehouse warehouse;

    @Column(name = "qty", nullable = false)
    private int qty;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "subtotal", nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    public OrderItem() {
    }

    public OrderItem(Long id, Order order, Product product, Warehouse warehouse, int qty, BigDecimal unitPrice, BigDecimal subtotal) {
        this.id = id;
        this.order = order;
        this.product = product;
        this.warehouse = warehouse;
        this.qty = qty;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
    }

    public OrderItem(Order order, Product product, Warehouse warehouse, int qty, BigDecimal unitPrice) {
        this.order = order;
        this.product = product;
        this.warehouse = warehouse;
        this.qty = qty;
        this.unitPrice = unitPrice;
        // compute subtotal to ensure DB NOT NULL constraint satisfied
        if (unitPrice != null) {
            this.subtotal = unitPrice.multiply(java.math.BigDecimal.valueOf(qty));
        } else {
            this.subtotal = java.math.BigDecimal.ZERO;
        }
    }

    @PrePersist
    protected void ensureSubtotal() {
        if (this.subtotal == null) {
            if (this.unitPrice != null) {
                this.subtotal = this.unitPrice.multiply(java.math.BigDecimal.valueOf(this.qty));
            } else {
                this.subtotal = java.math.BigDecimal.ZERO;
            }
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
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

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }


    @Override
    public String toString() {
        return "OrderItem{id=" + id + ", product="
                + (product != null ? product.getSku() : "null")
                + ", qty=" + qty + ", subtotal=" + subtotal + "}";
    }
}
