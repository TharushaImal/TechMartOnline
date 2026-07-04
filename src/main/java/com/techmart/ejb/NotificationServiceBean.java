package com.techmart.ejb;

import com.techmart.entity.*;
import jakarta.ejb.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.concurrent.Future;
import java.util.logging.Logger;

@Stateless
public class NotificationServiceBean {

    private static final Logger LOGGER = Logger.getLogger(NotificationServiceBean.class.getName());

    @PersistenceContext(unitName = "TechMartPU")
    private EntityManager em;

    @EJB
    private SystemMonitorBean monitor;


    @Asynchronous
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public Future<Boolean> sendOrderConfirmationAsync(Long orderId, Long userId) {
        long start = monitor.startTimer();
        try {
            LOGGER.info("[ASYNC] Sending order confirmation — thread: " + Thread.currentThread().getName());

            Order order = em.find(Order.class, orderId);
            User user  = em.find(User.class, userId);

            if (order == null || user == null) {
                LOGGER.warning("[ASYNC] Order or user not found — orderId: " + orderId);
                return new AsyncResult<>(false);
            }

            JmsMessage jmsMsg = getLatestJmsMessageForOrder(orderId);

            Notification notification = new Notification(
                    user,
                    Notification.NotificationType.ORDER_CONFIRMED,
                    "Order Confirmed! ",
                    "Your order #" + orderId + " has been confirmed. "
                            + "Total: " + order.getFinalAmount()
                            + ". We'll notify you when it ships.",
                    jmsMsg
            );
            notification.setOrder(order);
            em.persist(notification);
            simulateEmailDispatch(user.getEmail(), notification.getTitle(), notification.getMessage());

            monitor.recordMetric(PerformanceMetric.MetricType.ASYNC_TASK,
                    "NotificationServiceBean", "sendOrderConfirmationAsync", start, true);

            LOGGER.info("[ASYNC] Order confirmation sent to: " + user.getEmail());
            return new AsyncResult<>(true);

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.ASYNC_TASK,
                    "NotificationServiceBean", "sendOrderConfirmationAsync", start, false);
            LOGGER.severe("[ASYNC] Notification failed: " + e.getMessage());
            return new AsyncResult<>(false);
        }
    }


    @Asynchronous
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public Future<Boolean> sendShippingNotificationAsync(Long orderId, Long userId, String trackingCode) {
        long start = monitor.startTimer();
        try {
            LOGGER.info("[ASYNC] Sending shipping notification — thread: " + Thread.currentThread().getName());

            Order order = em.find(Order.class, orderId);
            User  user  = em.find(User.class, userId);
            if (order == null || user == null) return new AsyncResult<>(false);

            JmsMessage jmsMsg = getLatestJmsMessageForOrder(orderId);

            Notification notification = new Notification(
                    user,
                    Notification.NotificationType.ORDER_SHIPPED,
                    "Your Order Has Shipped! ",
                    "Order #" + orderId + " is on its way! "
                            + "Tracking code: " + trackingCode,
                    jmsMsg
            );
            notification.setOrder(order);
            em.persist(notification);

            simulateEmailDispatch(user.getEmail(), notification.getTitle(),
                    notification.getMessage());

            monitor.recordMetric(PerformanceMetric.MetricType.ASYNC_TASK,
                    "NotificationServiceBean", "sendShippingNotificationAsync", start, true);
            return new AsyncResult<>(true);

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.ASYNC_TASK,
                    "NotificationServiceBean", "sendShippingNotificationAsync", start, false);
            LOGGER.severe("[ASYNC] Shipping notification failed: " + e.getMessage());
            return new AsyncResult<>(false);
        }
    }


    @Asynchronous
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public Future<Boolean> sendLowStockAlertAsync(String productName, String warehouseName, int currentQty) {
        long start = monitor.startTimer();
        try {
            LOGGER.warning("[ASYNC] LOW STOCK ALERT — " + productName + " at " + warehouseName + ": qty=" + currentQty);

            List<User> admins = em.createQuery(
                            "SELECT u FROM User u WHERE u.role = :role AND u.active = true",
                            User.class)
                    .setParameter("role", User.Role.Admin).getResultList();

            JmsMessage jmsMsg = new JmsMessage(
                    JmsMessage.DestinationType.TOPIC,
                    "jms/InventoryTopic",
                    JmsMessage.MessageType.SYSTEM_ALERT,
                    "{\"product\":\"" + productName + "\",\"qty\":" + currentQty + "}");
            em.persist(jmsMsg);

            for (User admin : admins) {
                Notification alert = new Notification(
                        admin,
                        Notification.NotificationType.LOW_STOCK,
                        " Low Stock Alert",
                        "Product '" + productName + "' at " + warehouseName
                                + " is running low. Current stock: " + currentQty + " units.",
                        jmsMsg);
                em.persist(alert);
            }

            monitor.recordMetric(PerformanceMetric.MetricType.ASYNC_TASK,
                    "NotificationServiceBean", "sendLowStockAlertAsync", start, true);
            LOGGER.info("[ASYNC] Low stock alerts sent to " + admins.size() + " admins");
            return new AsyncResult<>(true);

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.ASYNC_TASK,
                    "NotificationServiceBean", "sendLowStockAlertAsync", start, false);
            return new AsyncResult<>(false);
        }
    }


    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public boolean sendSystemAlertSync(String title, String message) {
        long start = monitor.startTimer();
        try {
            List<User> admins = em.createQuery(
                            "SELECT u FROM User u WHERE u.role = :role AND u.active = true", User.class
            ).setParameter("role", User.Role.Admin).getResultList();

            JmsMessage jmsMsg = new JmsMessage(
                    JmsMessage.DestinationType.TOPIC,
                    "jms/InventoryTopic",
                    JmsMessage.MessageType.SYSTEM_ALERT,
                    "{\"title\":\"" + title + "\"}"
            );
            em.persist(jmsMsg);

            for (User admin : admins) {
                Notification alert = new Notification(admin, Notification.NotificationType.SYSTEM, title, message, jmsMsg);
                em.persist(alert);
            }

            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "NotificationServiceBean", "sendSystemAlertSync", start, true);
            return true;

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "NotificationServiceBean", "sendSystemAlertSync", start, false);
            LOGGER.severe("Sync alert failed: " + e.getMessage());
            return false;
        }
    }


    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Notification> getUnreadNotifications(Long userId) {
        return em.createNamedQuery("Notification.findUnreadByUser", Notification.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void markAsRead(Long notificationId) {
        Notification n = em.find(Notification.class, notificationId);
        if (n != null) {
            n.setRead(true);
            em.merge(n);
        }
    }


    private JmsMessage getLatestJmsMessageForOrder(Long orderId) {
        try {
            return em.createQuery(
                            "SELECT m FROM JmsMessage m WHERE m.messageType = 'ORDER_PLACED' "
                                    + "ORDER BY m.sentAt DESC", JmsMessage.class)
                    .setMaxResults(1)
                    .getSingleResult();
        } catch (Exception e) {
            JmsMessage fallback = new JmsMessage(
                    JmsMessage.DestinationType.QUEUE,
                    "jms/OrderQueue",
                    JmsMessage.MessageType.NOTIFICATION,
                    "{\"orderId\":" + orderId + "}");
            em.persist(fallback);
            return fallback;
        }
    }

    private void simulateEmailDispatch(String email, String subject, String body) {
        try {
            Thread.sleep(75);
            LOGGER.info("[EMAIL TO] To: " + email + " | Subject: " + subject);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
