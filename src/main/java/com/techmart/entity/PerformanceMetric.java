package com.techmart.entity;

import jakarta.persistence.*;

import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
@Table(name = "performance_metrics")
@NamedQueries({
        @NamedQuery(
                name  = "PerformanceMetric.findAll",
                query = "SELECT p FROM PerformanceMetric p ORDER BY p.recordedAt DESC"
        ),
        @NamedQuery(
                name  = "PerformanceMetric.findByType",
                query = "SELECT p FROM PerformanceMetric p WHERE p.type = :type ORDER BY p.recordedAt DESC"
        ),
        @NamedQuery(
                name  = "PerformanceMetric.findByComponent",
                query = "SELECT p FROM PerformanceMetric p WHERE p.componentName = :component ORDER BY p.recordedAt DESC"
        ),
        @NamedQuery(
                name  = "PerformanceMetric.findSlowOperations",
                query = "SELECT p FROM PerformanceMetric p WHERE p.respTimeMs > :threshold ORDER BY p.respTimeMs DESC"
        ),
        @NamedQuery(
                name  = "PerformanceMetric.averageResponseByComponent",
                query = "SELECT p.componentName, AVG(p.respTimeMs) FROM PerformanceMetric p GROUP BY p.componentName"
        )
})
public class PerformanceMetric implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum MetricType {
        EJB_RESPONSE, JMS_THROUGHPUT, DB_QUERY, HTTP_REQUEST, ASYNC_TASK
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private MetricType type;

    @Column(name = "component_name", length = 100)
    private String componentName;

    @Column(name = "operation_name", length = 100)
    private String operationName;

    @Column(name = "resp_time_ms", nullable = false)
    private long respTimeMs;

    @Column(name = "success")
    private boolean success = true;

    @Column(name = "thread_name", length = 100)
    private String threadName;

    @Column(name = "recorded_at", updatable = false)
    private LocalDateTime recordedAt;


    @PrePersist
    protected void onCreate() {
        this.recordedAt = LocalDateTime.now();
        if (this.threadName == null) {
            this.threadName = Thread.currentThread().getName();
        }
    }


    public PerformanceMetric() {
    }

    public PerformanceMetric(MetricType type, String componentName, String operationName, long respTimeMs, boolean success) {
        this.type = type;
        this.componentName = componentName;
        this.operationName = operationName;
        this.respTimeMs = respTimeMs;
        this.success = success;
    }

    public PerformanceMetric(MetricType type, String componentName, String operationName, long respTimeMs) {
        this(type, componentName, operationName, respTimeMs, true);
    }


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public MetricType getType() {
        return type;
    }

    public void setType(MetricType type) {
        this.type = type;
    }

    public String getComponentName() {
        return componentName;
    }

    public void setComponentName(String componentName) {
        this.componentName = componentName;
    }

    public String getOperationName() {
        return operationName;
    }

    public void setOperationName(String operationName) {
        this.operationName = operationName;
    }

    public long getRespTimeMs() {
        return respTimeMs;
    }

    public void setRespTimeMs(long respTimeMs) {
        this.respTimeMs = respTimeMs;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getThreadName() {
        return threadName;
    }

    public void setThreadName(String threadName) {
        this.threadName = threadName;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }


    @Override
    public String toString() {
        return "PerformanceMetric{id=" + id + ", type=" + type
                + ", component='" + componentName + "', operation='" + operationName
                + "', respTimeMs=" + respTimeMs + ", success=" + success + "}";
    }
}
