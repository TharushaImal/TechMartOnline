package com.techmart.web.jsf;

import com.techmart.ejb.InventoryServiceBean;
import com.techmart.ejb.OrderServiceBean;
import com.techmart.ejb.SystemMonitorBean;
import com.techmart.entity.Inventory;
import com.techmart.entity.Order;
import com.techmart.entity.PerformanceMetric;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

@Named("dashboardController")
@RequestScoped
public class DashboardController implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(DashboardController.class.getName());

    @EJB
    private SystemMonitorBean systemMonitorBean;

    @EJB
    private InventoryServiceBean inventoryServiceBean;

    @EJB
    private OrderServiceBean orderServiceBean;

    @PersistenceContext(unitName = "TechMartPU")
    private EntityManager entityManager;

    private long totalRequests;
    private long failedRequests;
    private double successRate;
    private long uptimeMinutes;
    private List<PerformanceMetric> recentEjbMetrics;
    private List<PerformanceMetric> recentJmsMetrics;
    private List<PerformanceMetric> recentAsyncMetrics;
    private List<PerformanceMetric> slowOperations;
    private List<Inventory> lowStockItems;
    private List<Order> pendingOrders;
    private Map<String, AtomicLong> requestCounts;


    @PostConstruct
    public void loadDashboardData() {
        try {
            totalRequests = systemMonitorBean.getTotalRequests();
            failedRequests = systemMonitorBean.getFailedRequests();
            if (totalRequests == 0) {
                successRate = 100.0;
            } else {
                successRate = Math.round(((double) (totalRequests - failedRequests) / totalRequests) * 10000.0) / 100.0;
            }

            if (systemMonitorBean.getStartupTime() != null) {
                uptimeMinutes = Duration.between(systemMonitorBean.getStartupTime(), LocalDateTime.now()).toMinutes();
            } else {
                uptimeMinutes = 0;
            }
            requestCounts = systemMonitorBean.getRequestCounts();

            recentEjbMetrics = entityManager.createNamedQuery("PerformanceMetric.findByType", PerformanceMetric.class).setParameter("type", PerformanceMetric.MetricType.EJB_RESPONSE).setMaxResults(20).getResultList();

            recentJmsMetrics = entityManager.createNamedQuery("PerformanceMetric.findByType", PerformanceMetric.class).setParameter("type", PerformanceMetric.MetricType.JMS_THROUGHPUT).setMaxResults(20).getResultList();

            recentAsyncMetrics = entityManager.createNamedQuery("PerformanceMetric.findByType", PerformanceMetric.class).setParameter("type", PerformanceMetric.MetricType.ASYNC_TASK).setMaxResults(20).getResultList();

            slowOperations = entityManager.createNamedQuery("PerformanceMetric.findSlowOperations", PerformanceMetric.class).setParameter("threshold", 500L).setMaxResults(10).getResultList();

            lowStockItems = inventoryServiceBean.getLowStockItems();
            pendingOrders = orderServiceBean.getPendingOrders();

        } catch (Exception e) {
            LOGGER.severe("Dashboard load error: " + e.getMessage());
        }
    }


    public double getAvgEjbResponseMs() {
        if (recentEjbMetrics == null || recentEjbMetrics.isEmpty()) {
            return 0.0;
        } else {
            long sum = 0;
            long count = 0;
            for (PerformanceMetric recentEjbMetric : recentEjbMetrics) {
                long respTimeMs = recentEjbMetric.getRespTimeMs();
                sum += respTimeMs;
                count++;
            }
            if (count > 0) {
                return (double) sum / count;
            }
            return 0.0;
        }
    }

    public double getAvgJmsResponseMs() {
        if (recentJmsMetrics == null || recentJmsMetrics.isEmpty()) {
            return 0.0;
        } else {
            long sum = 0;
            long count = 0;
            for (PerformanceMetric recentJmsMetric : recentJmsMetrics) {
                long respTimeMs = recentJmsMetric.getRespTimeMs();
                sum += respTimeMs;
                count++;
            }
            if (count > 0) {
                return (double) sum / count;
            }
            return 0.0;
        }
    }

    public double getAvgAsyncResponseMs() {
        if (recentAsyncMetrics == null || recentAsyncMetrics.isEmpty()) {
            return 0.0;
        } else {
            long sum = 0;
            long count = 0;
            for (PerformanceMetric recentAsyncMetric : recentAsyncMetrics) {
                long respTimeMs = recentAsyncMetric.getRespTimeMs();
                sum += respTimeMs;
                count++;
            }
            if (count > 0) {
                return (double) sum / count;
            }
            return 0.0;
        }
    }

    public int getLowStockCount() {
        if (lowStockItems == null) {
            return 0;
        }
        return lowStockItems.size();
    }

    public int getPendingOrderCount() {
        if (pendingOrders == null) {
            return 0;
        }
        return pendingOrders.size();
    }

    public String getSystemStatus() {
        if (successRate >= 99.0) {
            return "HEALTHY";
        }
        if (successRate >= 95.0) {
            return "DEGRADED";
        }
        return "CRITICAL";
    }


    public long getTotalRequests() {
        return totalRequests;
    }

    public long getFailedRequests() {
        return failedRequests;
    }

    public double getSuccessRate() {
        return successRate;
    }

    public long getUptimeMinutes() {
        return uptimeMinutes;
    }

    public List<PerformanceMetric> getRecentEjbMetrics() {
        return recentEjbMetrics;
    }

    public List<PerformanceMetric> getRecentJmsMetrics() {
        return recentJmsMetrics;
    }

    public List<PerformanceMetric> getRecentAsyncMetrics() {
        return recentAsyncMetrics;
    }

    public List<PerformanceMetric> getSlowOperations() {
        return slowOperations;
    }

    public List<Inventory> getLowStockItems() {
        return lowStockItems;
    }

    public List<Order> getPendingOrders() {
        return pendingOrders;
    }

    public Map<String, AtomicLong> getRequestCounts() {
        return requestCounts;
    }
}
