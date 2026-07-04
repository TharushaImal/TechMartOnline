package com.techmart.mdb;

import com.techmart.ejb.NotificationServiceBean;
import com.techmart.ejb.OrderServiceBean;
import com.techmart.ejb.SystemMonitorBean;
import com.techmart.entity.JmsMessage;
import com.techmart.entity.Order;
import com.techmart.entity.PerformanceMetric;
import jakarta.ejb.*;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;
import jakarta.jms.TextMessage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.time.LocalDateTime;
import java.util.concurrent.Future;
import java.util.logging.Logger;

@MessageDriven(
        activationConfig = {
                @ActivationConfigProperty(
                        propertyName  = "destinationType",
                        propertyValue = "jakarta.jms.Queue"
                ),
                @ActivationConfigProperty(
                        propertyName  = "destination",
                        propertyValue = "jms/OrderQueue"
                ),
                @ActivationConfigProperty(
                        propertyName  = "acknowledgeMode",
                        propertyValue = "Auto-acknowledge"
                ),
                @ActivationConfigProperty(
                        propertyName  = "maxRedeliveries",
                        propertyValue = "3"
                ),
                @ActivationConfigProperty(
                        propertyName  = "redeliveryDelay",
                        propertyValue = "5000"
                )
        }
)
public class OrderProcessorMDB implements MessageListener {

    private static final Logger LOGGER = Logger.getLogger(OrderProcessorMDB.class.getName());

    @PersistenceContext(unitName = "TechMartPU")
    private EntityManager em;

    @EJB
    private OrderServiceBean orderService;

    @EJB
    private NotificationServiceBean notificationService;

    @EJB
    private SystemMonitorBean monitor;


    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void onMessage(Message message) {

        long start = monitor.startTimer();

        LOGGER.info("[MDB] OrderProcessorMDB.onMessage() — thread: " + Thread.currentThread().getName());

        if (!(message instanceof TextMessage)) {
            LOGGER.warning("[MDB] Received non-TextMessage — ignoring.");
            return;
        }
        TextMessage textMessage = (TextMessage) message;
        String payload = null;

        try {
            payload = textMessage.getText();
            String messageType = message.getStringProperty("messageType");
            long   orderId     = message.getLongProperty("orderId");
            long   userId      = message.getLongProperty("userId");

            LOGGER.info("[MDB] Processing message — type: " + messageType + ", orderId: " + orderId + ", payload: " + payload);

            if ("ORDER_PLACED".equals(messageType)) {
                processOrderPlaced(orderId, userId, textMessage.getJMSMessageID());
            } else {
                LOGGER.warning("[MDB] Unknown messageType: " + messageType);
            }
            monitor.recordMetric(
                    PerformanceMetric.MetricType.JMS_THROUGHPUT,
                    "OrderProcessorMDB", "onMessage", start, true);

        } catch (JMSException e) {
            LOGGER.severe("[MDB] JMS read error: " + e.getMessage());
            monitor.recordMetric(PerformanceMetric.MetricType.JMS_THROUGHPUT,
                    "OrderProcessorMDB", "onMessage", start, false);

        } catch (Exception e) {
            LOGGER.severe("[MDB] Order processing failed — will retry. Error: " + e.getMessage());
            monitor.recordMetric(PerformanceMetric.MetricType.JMS_THROUGHPUT,
                    "OrderProcessorMDB", "onMessage", start, false);
            throw new RuntimeException("Order processing failed — triggering redelivery", e);
        }
    }

    private void processOrderPlaced(long orderId, long userId, String jmsMessageId) throws Exception {

        LOGGER.info("[MDB] Processing ORDER_PLACED for order: " + orderId);
        Order order = orderService.updateOrderStatus(orderId, Order.OrderStatus.CONFIRMED);

        if (order == null) {
            throw new IllegalStateException("Order not found: " + orderId);
        }

        updateJmsMessageStatus(jmsMessageId, JmsMessage.MessageStatus.DELIVERED);

        Future<Boolean> notificationFuture = notificationService.sendOrderConfirmationAsync(orderId, userId);

        LOGGER.info("[MDB] Async notification dispatched for order: " + orderId
                + " — future submitted, not waiting for result.");

        orderService.updateOrderStatus(orderId, Order.OrderStatus.PROCESSING);

        LOGGER.info("[MDB] Order " + orderId + " fully processed → PROCESSING status set.");
    }


    private void updateJmsMessageStatus(String jmsId, JmsMessage.MessageStatus status) {
        try {
            JmsMessage record = em.createQuery("SELECT m FROM JmsMessage m WHERE m.jmsId = :jmsId", JmsMessage.class)
                    .setParameter("jmsId", jmsId).getSingleResult();
            record.setStatus(status);
            record.setProcessedAt(LocalDateTime.now());
            em.merge(record);
        } catch (Exception e) {
            LOGGER.warning("[MDB] Could not update JMS tracking record: " + e.getMessage());
        }
    }
}
