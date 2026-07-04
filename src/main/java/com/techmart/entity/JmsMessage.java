package com.techmart.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "jms_messages")
@NamedQueries({
        @NamedQuery(
                name  = "JmsMessage.findAll",
                query = "SELECT m FROM JmsMessage m ORDER BY m.sentAt DESC"
        ),
        @NamedQuery(
                name  = "JmsMessage.findByStatus",
                query = "SELECT m FROM JmsMessage m WHERE m.status = :status"
        ),
        @NamedQuery(
                name  = "JmsMessage.findFailed",
                query = "SELECT m FROM JmsMessage m WHERE m.status = 'FAILED' OR m.status = 'REDELIVERED'"
        ),
        @NamedQuery(
                name  = "JmsMessage.findByType",
                query = "SELECT m FROM JmsMessage m WHERE m.messageType = :type ORDER BY m.sentAt DESC"
        )
})
public class JmsMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    // ----------------------------------------------------------------
    // ENUMS — match your DB ENUMs exactly
    // ----------------------------------------------------------------

    public enum DestinationType { QUEUE, TOPIC }

    public enum MessageType {
        ORDER_PLACED, INVENTORY_UPDATE, NOTIFICATION, SYSTEM_ALERT
    }

    public enum MessageStatus { SENT, DELIVERED, FAILED, REDELIVERED }

    // ----------------------------------------------------------------
    // PRIMARY KEY
    // ----------------------------------------------------------------

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    // ----------------------------------------------------------------
    // BASIC COLUMNS
    // ----------------------------------------------------------------

    // The actual JMS message ID assigned by the broker (Payara's OpenMQ)
    @Column(name = "jms_id", length = 255)
    private String jmsId;

    @Enumerated(EnumType.STRING)
    @Column(name = "destination_type", nullable = false, length = 10)
    private DestinationType destinationType;

    @Column(name = "destination_name", nullable = false, length = 255)
    private String destinationName;

    @Enumerated(EnumType.STRING)
    @Column(name = "message_type", nullable = false, length = 30)
    private MessageType messageType;

    // JSON payload stored as text — contains the actual message data
    @Column(name = "payload", columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 15)
    private MessageStatus status = MessageStatus.SENT;

    @Column(name = "sent_at", updatable = false)
    private LocalDateTime sentAt;

    // Set by the MDB when the message is successfully processed
    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "retry_count")
    private int retryCount = 0;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;


    @PrePersist
    protected void onCreate() {
        this.sentAt = LocalDateTime.now();
    }


    public JmsMessage() {
    }

    public JmsMessage(DestinationType destinationType, String destinationName, MessageType messageType, String payload) {
        this.destinationType = destinationType;
        this.destinationName = destinationName;
        this.messageType = messageType;
        this.payload = payload;
    }

    public JmsMessage(Long id, String jmsId, DestinationType destinationType, String destinationName, MessageType messageType, String payload, MessageStatus status, LocalDateTime sentAt, LocalDateTime processedAt, int retryCount, String errorMessage) {
        this.id = id;
        this.jmsId = jmsId;
        this.destinationType = destinationType;
        this.destinationName = destinationName;
        this.messageType = messageType;
        this.payload = payload;
        this.status = status;
        this.sentAt = sentAt;
        this.processedAt = processedAt;
        this.retryCount = retryCount;
        this.errorMessage = errorMessage;
    }


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getJmsId() {
        return jmsId;
    }

    public void setJmsId(String jmsId) {
        this.jmsId = jmsId;
    }

    public DestinationType getDestinationType() {
        return destinationType;
    }

    public void setDestinationType(DestinationType destinationType) {
        this.destinationType = destinationType;
    }

    public String getDestinationName() {
        return destinationName;
    }

    public void setDestinationName(String destinationName) {
        this.destinationName = destinationName;
    }

    public MessageType getMessageType() {
        return messageType;
    }

    public void setMessageType(MessageType messageType) {
        this.messageType = messageType;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public MessageStatus getStatus() {
        return status;
    }

    public void setStatus(MessageStatus status) {
        this.status = status;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public void setSentAt(LocalDateTime sentAt) {
        this.sentAt = sentAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(int retryCount) {
        this.retryCount = retryCount;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }


    @Override
    public String toString() {
        return "JmsMessage{id=" + id + ", type=" + messageType
                + ", destination='" + destinationName + "', status=" + status + "}";
    }
}
