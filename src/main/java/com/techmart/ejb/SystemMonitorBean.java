package com.techmart.ejb;

import com.techmart.entity.PerformanceMetric;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.ejb.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

@Singleton
@Startup
@ConcurrencyManagement(ConcurrencyManagementType.CONTAINER)
public class SystemMonitorBean {

    private static final Logger LOGGER = Logger.getLogger(SystemMonitorBean.class.getName());

    @PersistenceContext(unitName = "TechMartPU")
    private EntityManager em;

    private final Map<String, AtomicLong> requestCounts = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> totalRespTimes = new ConcurrentHashMap<>();
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong failedRequests = new AtomicLong(0);
    private LocalDateTime startupTime;

    @PostConstruct
    public void onStartup() {
        this.startupTime = LocalDateTime.now();
        LOGGER.info("---------------------------------------");
        LOGGER.info("  TechMart SystemMonitorBean Started");
        LOGGER.info("  Startup time: " + startupTime);
        LOGGER.info("  Performance monitoring is now Active");
        LOGGER.info("---------------------------------------");
    }

    @PreDestroy
    public void onShutdown() {
        LOGGER.info("  SystemMonitorBean Stopped. Total requests: "
                + totalRequests.get() + ", Failed requests: " + failedRequests.get());
    }

    @Lock(LockType.READ)
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void recordMetric(PerformanceMetric.MetricType type, String componentName, String operationName, long startTimeMs, boolean success) {

        long respTimeMs = System.currentTimeMillis() - startTimeMs;
        totalRequests.incrementAndGet();
        if (!success) failedRequests.incrementAndGet();

        String key = componentName + "." + operationName;
        requestCounts.computeIfAbsent(key, k -> new AtomicLong(0)).incrementAndGet();
        totalRespTimes.computeIfAbsent(key, k -> new AtomicLong(0)).addAndGet(respTimeMs);

        try {
            PerformanceMetric metric = new PerformanceMetric(type, componentName, operationName, respTimeMs, success);
            em.persist(metric);
        } catch (Exception e) {
            LOGGER.warning("  Performance metric failed: " + e.getMessage());
        }
    }

    @Lock(LockType.READ)
    public long getTotalRequests() {
        return totalRequests.get();
    }

    @Lock(LockType.READ)
    public long getFailedRequests() {
        return failedRequests.get();
    }

    @Lock(LockType.READ)
    public double getAverageResponseTime(String componentName, String operationName) {
        String key = componentName + "." + operationName;
        AtomicLong count = requestCounts.get(key);
        AtomicLong total = totalRespTimes.get(key);
        if (count == null || count.get() == 0) return 0.0;
        return (double) total.get() / count.get();
    }

    @Lock(LockType.READ)
    public LocalDateTime getStartupTime() {
        return startupTime;
    }

    @Lock(LockType.READ)
    public Map<String, AtomicLong> getRequestCounts() {
        return requestCounts;
    }

    public long startTimer(){
        return System.currentTimeMillis();
    }

}
