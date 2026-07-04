package com.techmart.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "shopping_sessions")
@NamedQueries({
        @NamedQuery(
                name  = "ShoppingSession.findActiveByUser",
                query = "SELECT s FROM ShoppingSession s WHERE s.user.id = :userId AND s.status = 'ACTIVE'"
        ),
        @NamedQuery(
                name  = "ShoppingSession.findByToken",
                query = "SELECT s FROM ShoppingSession s WHERE s.sessionToken = :token"
        ),
        @NamedQuery(
                name  = "ShoppingSession.findExpired",
                query = "SELECT s FROM ShoppingSession s WHERE s.expiresAt < :now AND s.status = 'ACTIVE'"
        )
})
public class ShoppingSession implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum SessionStatus { ACTIVE, CHECKED_OUT, ABANDONED, EXPIRED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "users_id", referencedColumnName = "id", nullable = false)
    private User user;

    @OneToMany(mappedBy = "shoppingSession", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<CartItem> cartItems;

    @OneToOne(mappedBy = "shoppingSession", fetch = FetchType.LAZY)
    private Order order;

    @Column(name = "session_token", unique = true, length = 255)
    private String sessionToken;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private SessionStatus status = SessionStatus.ACTIVE;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "last_accessed")
    private LocalDateTime lastAccessed;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt    = LocalDateTime.now();
        this.lastAccessed = LocalDateTime.now();
        this.expiresAt    = LocalDateTime.now().plusHours(2);
    }

    @PreUpdate
    protected void onUpdate() {
        this.lastAccessed = LocalDateTime.now();
    }


    public ShoppingSession() {
    }

    public ShoppingSession(User user, String sessionToken) {
        this.user = user;
        this.sessionToken = sessionToken;
    }

    public ShoppingSession(Long id, User user, List<CartItem> cartItems, Order order, String sessionToken, SessionStatus status, LocalDateTime createdAt, LocalDateTime lastAccessed, LocalDateTime expiresAt) {
        this.id = id;
        this.user = user;
        this.cartItems = cartItems;
        this.order = order;
        this.sessionToken = sessionToken;
        this.status = status;
        this.createdAt = createdAt;
        this.lastAccessed = lastAccessed;
        this.expiresAt = expiresAt;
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

    public List<CartItem> getCartItems() {
        return cartItems;
    }

    public void setCartItems(List<CartItem> cartItems) {
        this.cartItems = cartItems;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public String getSessionToken() {
        return sessionToken;
    }

    public void setSessionToken(String sessionToken) {
        this.sessionToken = sessionToken;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public void setStatus(SessionStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getLastAccessed() {
        return lastAccessed;
    }

    public void setLastAccessed(LocalDateTime lastAccessed) {
        this.lastAccessed = lastAccessed;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }


    @Override
    public String toString() {
        return "ShoppingSession{id=" + id + ", status=" + status
                + ", user=" + (user != null ? user.getUsername() : "null") + "}";
    }
}
