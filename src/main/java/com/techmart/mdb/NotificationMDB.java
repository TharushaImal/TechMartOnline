package com.techmart.mdb;


import com.techmart.ejb.NotificationServiceBean;
import com.techmart.ejb.SystemMonitorBean;
import com.techmart.entity.Inventory;
import com.techmart.entity.JmsMessage;
import com.techmart.entity.PerformanceMetric;
import jakarta.ejb.*;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;
import jakarta.jms.TextMessage;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;

@MessageDriven(
        activationConfig = {
                @ActivationConfigProperty(
                        propertyName = "destinationType",
                        propertyValue = "jakarta.jms.Topic"
                ),
                @ActivationConfigProperty(
                        propertyName = "destination",
                        propertyValue = "InventoryTopic"
                ),
                @ActivationConfigProperty(
                        propertyName = "acknowledgeMode",
                        propertyValue = "Auto-acknowledge"
                )
//                @ActivationConfigProperty(
//                        propertyName = "messageSelector",
//                        propertyValue = "messageType IN ('INVENTORY_UPDATE', 'SYSTEM_ALERT')"
//                ),
//                @ActivationConfigProperty(
//                        propertyName = "subscriptionDurability",
//                        propertyValue = "NonDurable"
//                )
        }
)
public class NotificationMDB implements MessageListener {

    private static final Logger LOGGER = Logger.getLogger(NotificationMDB.class.getName());

    @PersistenceContext(unitName = "TechMartPU")
    private EntityManager em;

    @EJB
    private NotificationServiceBean notificationService;

    @EJB
    private SystemMonitorBean monitor;

    @Override
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void onMessage(Message message) {
        long start = monitor.startTimer();
        LOGGER.info("[MDB] NotificationMDB.onMessage() — thread: " + Thread.currentThread().getName());

        if (!(message instanceof TextMessage)) {
            LOGGER.warning("[MDB] NotificationMDB received non-TextMessage — skipping.");
            return;
        }
        TextMessage textMessage = (TextMessage) message;

        try {
            String payload = textMessage.getText();
            String messageType = message.getStringProperty("messageType");
            LOGGER.info("[MDB] NotificationMDB received — type: " + messageType + ", payload: " + payload);

            if (messageType == null) {
                LOGGER.warning("[MDB] No messageType property — skipping.");
                return;
            }

            switch (messageType != null ? messageType : "") {
                case "INVENTORY_UPDATE":
                    processInventoryUpdate(payload, textMessage.getJMSMessageID());
                    break;
                case "SYSTEM_ALERT":
                    processSystemAlert(payload, textMessage.getJMSMessageID());
                    break;
                default:
                    LOGGER.info("[MDB] NotificationMDB — unhandled messageType: " + messageType);
            }

            monitor.recordMetric(
                    PerformanceMetric.MetricType.JMS_THROUGHPUT,
                    "NotificationMDB", "onMessage", start, true);

        } catch (JMSException e) {
            LOGGER.severe("[MDB] NotificationMDB JMS read error: " + e.getMessage());
            monitor.recordMetric(PerformanceMetric.MetricType.JMS_THROUGHPUT,
                    "NotificationMDB", "onMessage", start, false);
        } catch (Exception e) {
            LOGGER.severe("[MDB] NotificationMDB processing error: " + e.getMessage());
            monitor.recordMetric(PerformanceMetric.MetricType.JMS_THROUGHPUT,
                    "NotificationMDB", "onMessage", start, false);
            throw new RuntimeException("NotificationMDB processing failed", e);
        }
    }


    private void processInventoryUpdate(String payload, String jmsMessageId) {
        LOGGER.info("[MDB] Processing INVENTORY_UPDATE: " + payload);

        List<Inventory> lowStockItems = em.createNamedQuery("Inventory.findLowStock", Inventory.class).getResultList();
        if (!lowStockItems.isEmpty()) {
            LOGGER.warning("[MDB] Found " + lowStockItems.size() + " low stock items — sending async alerts");

            for (Inventory inv : lowStockItems) {
                notificationService.sendLowStockAlertAsync(
                        inv.getProduct().getName(),
                        inv.getWarehouse().getName(),
                        inv.getQty()
                );
            }
        } else {
            LOGGER.info("[MDB] Inventory update processed — all stock levels OK.");
        }
        updateJmsMessageStatus(jmsMessageId, JmsMessage.MessageStatus.DELIVERED);
    }


    private void processSystemAlert(String payload, String jmsMessageId) {
        LOGGER.info("[MDB] Processing SYSTEM_ALERT: " + payload);
        boolean sent = notificationService.sendSystemAlertSync(
                "System Alert", "Automated system notification: " + payload);

        if (sent) {
            LOGGER.info("[MDB] System alert delivered successfully.");
            updateJmsMessageStatus(jmsMessageId, JmsMessage.MessageStatus.DELIVERED);
        } else {
            LOGGER.warning("[MDB] System alert delivery failed.");
            updateJmsMessageStatus(jmsMessageId, JmsMessage.MessageStatus.FAILED);
        }
    }


    private void updateJmsMessageStatus(String jmsId, JmsMessage.MessageStatus status) {
        try {
            JmsMessage record = em.createQuery(
                            "SELECT m FROM JmsMessage m WHERE m.jmsId = :jmsId", JmsMessage.class)
                    .setParameter("jmsId", jmsId).getSingleResult();
            record.setStatus(status);
            record.setProcessedAt(LocalDateTime.now());
            em.merge(record);
        } catch (Exception e) {
            LOGGER.warning("[MDB] Could not update JMS status record: " + e.getMessage());
        }
    }
}
