package com.techmart.web.rest;

import com.techmart.ejb.SystemMonitorBean;
import com.techmart.entity.PerformanceMetric;
import jakarta.ejb.EJB;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Path("/metrics")
@Produces(MediaType.APPLICATION_JSON)
public class MetricsResource {

    @EJB
    private SystemMonitorBean systemMonitorBean;

    @PersistenceContext(unitName = "TechMartPU")
    private EntityManager entityManager;

    @GET
    @Path("/summary")
    public Response getSummary() {
        try {
            Map<String, Object> summary = new HashMap<>();
            summary.put("totalRequests", systemMonitorBean.getTotalRequests());
            summary.put("failedRequests", systemMonitorBean.getFailedRequests());
            summary.put("startupTime", systemMonitorBean.getStartupTime().toString());
            summary.put("uptimeMinutes", getUptimeMinutes());
            summary.put("successRate", calculateSuccessRate());
            summary.put("timestamp", LocalDateTime.now().toString());

            return Response.ok(summary).build();
        } catch (Exception e) {
            return Response.serverError().entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }


    @GET
    @Path("/ejb")
    public Response getEjbMetrics() {
        try {
            List<PerformanceMetric> metrics = entityManager
                    .createNamedQuery("PerformanceMetric.findByType", PerformanceMetric.class)
                    .setParameter("type", PerformanceMetric.MetricType.EJB_RESPONSE)
                    .setMaxResults(100)
                    .getResultList();
            return Response.ok(metrics).build();
        } catch (Exception e) {
            return Response.serverError().entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }


    @GET
    @Path("/jms")
    public Response getJmsMetrics() {
        try {
            List<PerformanceMetric> metrics = entityManager
                    .createNamedQuery("PerformanceMetric.findByType", PerformanceMetric.class)
                    .setParameter("type", PerformanceMetric.MetricType.JMS_THROUGHPUT)
                    .setMaxResults(100)
                    .getResultList();
            return Response.ok(metrics).build();
        } catch (Exception e) {
            return Response.serverError().entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }


    @GET
    @Path("/async")
    public Response getAsyncMetrics() {
        try {
            List<PerformanceMetric> metrics = entityManager
                    .createNamedQuery("PerformanceMetric.findByType", PerformanceMetric.class)
                    .setParameter("type", PerformanceMetric.MetricType.ASYNC_TASK)
                    .setMaxResults(100)
                    .getResultList();
            return Response.ok(metrics).build();
        } catch (Exception e) {
            return Response.serverError().entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }

    @GET
    @Path("/slow")
    public Response getSlowOperations(@QueryParam("threshold") Long thresholdMs) {

        long threshold = (thresholdMs != null) ? thresholdMs : 500L;

        try {
            List<PerformanceMetric> slow = entityManager
                    .createNamedQuery("PerformanceMetric.findSlowOperations", PerformanceMetric.class)
                    .setParameter("threshold", threshold)
                    .setMaxResults(50)
                    .getResultList();

            Map<String, Object> result = new HashMap<>();
            result.put("thresholdMs", threshold);
            result.put("count", slow.size());
            result.put("operations", slow);
            return Response.ok(result).build();

        } catch (Exception e) {
            return Response.serverError().entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }

    @GET
    @Path("/component/{name}")
    public Response getComponentMetrics(@PathParam("name") String componentName) {
        try {
            List<PerformanceMetric> metrics = entityManager
                    .createNamedQuery("PerformanceMetric.findByComponent", PerformanceMetric.class)
                    .setParameter("component", componentName)
                    .setMaxResults(50)
                    .getResultList();

            double avgResponseTime = metrics.stream()
                    .mapToLong(PerformanceMetric::getRespTimeMs)
                    .average()
                    .orElse(0.0);

            long successCount = 0L;
            for (PerformanceMetric metric : metrics) {
                if (metric.isSuccess()) {
                    successCount++;
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("component", componentName);
            result.put("totalCalls", metrics.size());
            result.put("avgResponseMs", Math.round(avgResponseTime));
            result.put("successCount", successCount);
            result.put("failureCount", metrics.size() - successCount);
            result.put("recentMetrics", metrics);

            return Response.ok(result).build();

        } catch (Exception e) {
            return Response.serverError().entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }


    private long getUptimeMinutes() {
        LocalDateTime startup = systemMonitorBean.getStartupTime();
        if (startup == null) {
            return 0;
        }
        return java.time.Duration.between(startup, LocalDateTime.now()).toMinutes();
    }


    private double calculateSuccessRate() {
        long total = systemMonitorBean.getTotalRequests();
        long failed = systemMonitorBean.getFailedRequests();
        if (total == 0) {
            return 100.0;
        }
        return Math.round(((double) (total - failed) / total) * 10000.0) / 100.0;
    }
}
