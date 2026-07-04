package com.techmart.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "cart_items")
@NamedQueries({
        @NamedQuery(
                name  = "CartItem.findBySession",
                query = "SELECT c FROM CartItem c WHERE c.shoppingSession.id = :sessionId"
        ),
        @NamedQuery(
                name  = "CartItem.findBySessionAndProduct",
                query = "SELECT c FROM CartItem c WHERE c.shoppingSession.id = :sessionId AND c.product.id = :productId"
        )
})
public class CartItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shopping_sessions_id", referencedColumnName = "id", nullable = false)
    private ShoppingSession shoppingSession;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "products_id", referencedColumnName = "id", nullable = false)
    private Product product;

    @Column(name = "qty", nullable = false)
    private int qty;

    @Column(name = "unit_price", precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "added_at", updatable = false)
    private LocalDateTime addedAt;


    @PrePersist
    protected void onCreate() {
        this.addedAt = LocalDateTime.now();
    }


    public CartItem() {
    }

    public CartItem(ShoppingSession shoppingSession, Product product, int qty, BigDecimal unitPrice) {
        this.shoppingSession = shoppingSession;
        this.product = product;
        this.qty = qty;
        this.unitPrice = unitPrice;
    }

    public CartItem(Long id, ShoppingSession shoppingSession, Product product, int qty, BigDecimal unitPrice, LocalDateTime addedAt) {
        this.id = id;
        this.shoppingSession = shoppingSession;
        this.product = product;
        this.qty = qty;
        this.unitPrice = unitPrice;
        this.addedAt = addedAt;
    }


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ShoppingSession getShoppingSession() {
        return shoppingSession;
    }

    public void setShoppingSession(ShoppingSession shoppingSession) {
        this.shoppingSession = shoppingSession;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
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

    public LocalDateTime getAddedAt() {
        return addedAt;
    }

    public void setAddedAt(LocalDateTime addedAt) {
        this.addedAt = addedAt;
    }


    public BigDecimal getSubtotal() {
        if (unitPrice == null) return BigDecimal.ZERO;
        return unitPrice.multiply(BigDecimal.valueOf(qty));
    }

    @Override
    public String toString() {
        return "CartItem{id=" + id + ", product="
                + (product != null ? product.getSku() : "null")
                + ", qty=" + qty + ", unitPrice=" + unitPrice + "}";
    }
}
