package com.techmart.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "orders")
@NamedQueries({
        @NamedQuery(
                name  = "Order.findAll",
                query = "SELECT o FROM Order o ORDER BY o.placedAt DESC"
        ),
        @NamedQuery(
                name  = "Order.findByUser",
                query = "SELECT o FROM Order o WHERE o.user.id = :userId ORDER BY o.placedAt DESC"
        ),
        @NamedQuery(
                name  = "Order.findByStatus",
                query = "SELECT o FROM Order o WHERE o.status = :status ORDER BY o.placedAt DESC"
        ),
        @NamedQuery(
                name  = "Order.findPendingOrders",
                query = "SELECT o FROM Order o WHERE o.status = 'PENDING' ORDER BY o.placedAt ASC"
        )
})
public class Order implements Serializable {

    private static final long serialVersionUID = 1L;


    public enum OrderStatus {
        PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED, REFUNDED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "users_id", referencedColumnName = "id", nullable = false)
    private User user;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shopping_sessions_id", referencedColumnName = "id", nullable = false)
    private ShoppingSession shoppingSession;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "addresses_id", referencedColumnName = "id", nullable = false)
    private Address shippingAddress;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<OrderItem> orderItems;

    @OneToMany(mappedBy = "order", fetch = FetchType.LAZY)
    private List<Notification> notifications;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Column(name = "total", nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(name = "discount", precision = 10, scale = 2)
    private BigDecimal discount = BigDecimal.ZERO;

    @Column(name = "tax", precision = 10, scale = 2)
    private BigDecimal tax = BigDecimal.ZERO;

    @Column(name = "final_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal finalAmount;

    @Column(name = "placed_at", updatable = false)
    private LocalDateTime placedAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;


    @PrePersist
    protected void onCreate() {
        this.placedAt  = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }


    public Order() {
    }

    public Order(Long id, User user, ShoppingSession shoppingSession, Address shippingAddress, List<OrderItem> orderItems, List<Notification> notifications, OrderStatus status, BigDecimal total, BigDecimal discount, BigDecimal tax, BigDecimal finalAmount, LocalDateTime placedAt, LocalDateTime updatedAt, String notes) {
        this.id = id;
        this.user = user;
        this.shoppingSession = shoppingSession;
        this.shippingAddress = shippingAddress;
        this.orderItems = orderItems;
        this.notifications = notifications;
        this.status = status;
        this.total = total;
        this.discount = discount;
        this.tax = tax;
        this.finalAmount = finalAmount;
        this.placedAt = placedAt;
        this.updatedAt = updatedAt;
        this.notes = notes;
    }

    public Order(User user, ShoppingSession shoppingSession, Address shippingAddress, BigDecimal total, BigDecimal finalAmount) {
        this.user = user;
        this.shoppingSession = shoppingSession;
        this.shippingAddress = shippingAddress;
        this.total = total;
        this.finalAmount = finalAmount;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public ShoppingSession getShoppingSession() {
        return shoppingSession;
    }

    public void setShoppingSession(ShoppingSession shoppingSession) {
        this.shoppingSession = shoppingSession;
    }

    public Address getShippingAddress() {
        return shippingAddress;
    }

    public void setShippingAddress(Address shippingAddress) {
        this.shippingAddress = shippingAddress;
    }

    public List<OrderItem> getOrderItems() {
        return orderItems;
    }

    public void setOrderItems(List<OrderItem> orderItems) {
        this.orderItems = orderItems;
    }

    public List<Notification> getNotifications() {
        return notifications;
    }

    public void setNotifications(List<Notification> notifications) {
        this.notifications = notifications;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public BigDecimal getDiscount() {
        return discount;
    }

    public void setDiscount(BigDecimal discount) {
        this.discount = discount;
    }

    public BigDecimal getTax() {
        return tax;
    }

    public void setTax(BigDecimal tax) {
        this.tax = tax;
    }

    public BigDecimal getFinalAmount() {
        return finalAmount;
    }

    public void setFinalAmount(BigDecimal finalAmount) {
        this.finalAmount = finalAmount;
    }

    public LocalDateTime getPlacedAt() {
        return placedAt;
    }

    public void setPlacedAt(LocalDateTime placedAt) {
        this.placedAt = placedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }


    @Override
    public String toString() {
        return "Order{id=" + id + ", status=" + status + ", finalAmount=" + finalAmount + "}";
    }
}
