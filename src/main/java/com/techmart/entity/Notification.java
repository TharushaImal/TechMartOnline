package com.techmart.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@NamedQueries({
        @NamedQuery(
                name  = "Notification.findByUser",
                query = "SELECT n FROM Notification n WHERE n.user.id = :userId ORDER BY n.sentAt DESC"
        ),
        @NamedQuery(
                name  = "Notification.findUnreadByUser",
                query = "SELECT n FROM Notification n WHERE n.user.id = :userId AND n.read = false ORDER BY n.sentAt DESC"
        ),
        @NamedQuery(
                name  = "Notification.findByOrder",
                query = "SELECT n FROM Notification n WHERE n.order.id = :orderId"
        )
})
public class Notification implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum NotificationType {
        ORDER_CONFIRMED, ORDER_SHIPPED, ORDER_DELIVERED, LOW_STOCK, SYSTEM
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "users_id", referencedColumnName = "id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "orders_id", referencedColumnName = "id")
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jms_messages_id", referencedColumnName = "id", nullable = false)
    private JmsMessage jmsMessage;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 25)
    private NotificationType type;

    @Column(name = "title", nullable = false, length = 260)
    private String title;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "`read`")
    private boolean read = false;

    @Column(name = "sent_at", updatable = false)
    private LocalDateTime sentAt;


    @PrePersist
    protected void onCreate() {
        this.sentAt = LocalDateTime.now();
    }


    public Notification() {
    }

    public Notification(User user, NotificationType type, String title, String message, JmsMessage jmsMessage) {
        this.user = user;
        this.type = type;
        this.title = title;
        this.message = message;
        this.jmsMessage = jmsMessage;
    }

    public Notification(Long id, User user, Order order, JmsMessage jmsMessage, NotificationType type, String title, String message, boolean read, LocalDateTime sentAt) {
        this.id = id;
        this.user = user;
        this.order = order;
        this.jmsMessage = jmsMessage;
        this.type = type;
        this.title = title;
        this.message = message;
        this.read = read;
        this.sentAt = sentAt;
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

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public JmsMessage getJmsMessage() {
        return jmsMessage;
    }

    public void setJmsMessage(JmsMessage jmsMessage) {
        this.jmsMessage = jmsMessage;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }


    @Override
    public String toString() {
        return "Notification{id=" + id + ", type=" + type
                + ", user=" + (user != null ? user.getUsername() : "null")
                + ", read=" + read + "}";
    }
}
