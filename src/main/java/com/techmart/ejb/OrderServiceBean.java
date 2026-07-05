package com.techmart.ejb;

import com.techmart.entity.*;
import jakarta.annotation.Resource;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import jakarta.jms.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.lang.IllegalStateException;
import java.math.BigDecimal;
import java.util.List;
import java.util.logging.Logger;

@Stateless
public class OrderServiceBean {

    private static final Logger LOGGER = Logger.getLogger(OrderServiceBean.class.getName());

    @PersistenceContext(unitName = "TechMartPU")
    private EntityManager em;

    @EJB
    private SystemMonitorBean monitor;

    @EJB
    private InventoryServiceBean inventoryService;


    @Inject
    @JMSConnectionFactory("jms/TechMartConnectionFactory")
    private JMSContext jmsContext;


    @Resource(lookup = "jms/OrderQueue")
    private Queue orderQueue;


    @Resource(lookup = "jms/InventoryTopic")
    private Topic inventoryTopic;


    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Order placeOrder(Long sessionId, Long shippingAddressId) {
        long start = monitor.startTimer();
        try {
            ShoppingSession session = em.find(ShoppingSession.class, sessionId);
            if (session == null || session.getStatus() != ShoppingSession.SessionStatus.ACTIVE) {
                throw new IllegalStateException("Invalid or inactive shopping session");
            }
            List<CartItem> cartItems = em.createNamedQuery(
                            "CartItem.findBySession", CartItem.class)
                    .setParameter("sessionId", sessionId)
                    .getResultList();

            if (cartItems.isEmpty()) {
                throw new IllegalStateException("Cannot place order — cart is empty");
            }

            Address shippingAddress = em.find(Address.class, shippingAddressId);
            if (shippingAddress == null) {
                throw new IllegalArgumentException("Shipping address not found");
            }

            BigDecimal total = cartItems.stream().map(CartItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal tax = total.multiply(new BigDecimal("0.10"));
            BigDecimal finalAmount = total.add(tax);

            Order order = new Order(session.getUser(), session, shippingAddress, total, finalAmount);
            order.setTax(tax);
            em.persist(order);
            em.flush();

            for (CartItem cartItem : cartItems) {
                List<?> inventories = em.createNamedQuery("Inventory.findByProduct")
                        .setParameter("productId", cartItem.getProduct().getId())
                        .getResultList();

                if (inventories.isEmpty()) {
                    throw new IllegalStateException(
                            "No inventory found for product: " + cartItem.getProduct().getSku());
                }

                Inventory selectedInventory = null;
                for (Object inv : inventories) {
                    Inventory inventory = (Inventory) inv;
                    if (inventory.getAvailableQty() >= cartItem.getQty()) {
                        selectedInventory = inventory;
                        break;
                    }
                }

                if (selectedInventory == null) {
                    throw new IllegalStateException(
                            "Insufficient stock for: " + cartItem.getProduct().getSku());
                }

                OrderItem orderItem = new OrderItem(
                        order,
                        cartItem.getProduct(),
                        selectedInventory.getWarehouse(),
                        cartItem.getQty(),
                        cartItem.getUnitPrice());
                em.persist(orderItem);

                inventoryService.reserveStock(
                        cartItem.getProduct().getId(),
                        selectedInventory.getWarehouse().getId(),
                        cartItem.getQty());
            }

            session.setStatus(ShoppingSession.SessionStatus.CHECKED_OUT);
            em.merge(session);

            sendOrderPlacedMessage(order);

            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "OrderServiceBean", "placeOrder", start, true);
            LOGGER.info("Order placed successfully: " + order.getId());
            return order;

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "OrderServiceBean", "placeOrder", start, false);
            LOGGER.severe("Order placement failed: " + e.getMessage());
            throw e;
        }
    }


    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Order updateOrderStatus(Long orderId, Order.OrderStatus newStatus) {
        long start = monitor.startTimer();
        try {
            Order order = em.find(Order.class, orderId);
            if (order == null) throw new IllegalArgumentException("Order not found: " + orderId);

            Order.OrderStatus oldStatus = order.getStatus();
            order.setStatus(newStatus);
            em.merge(order);

            if (newStatus == Order.OrderStatus.CONFIRMED) {
                List<OrderItem> items = em.createNamedQuery(
                                "OrderItem.findByOrder", OrderItem.class)
                        .setParameter("orderId", orderId)
                        .getResultList();
                for (OrderItem item : items) {
                    inventoryService.deductStock(
                            item.getProduct().getId(),
                            item.getWarehouse().getId(),
                            item.getQty());
                }
                sendInventoryUpdateMessage(order);
            }

            if (newStatus == Order.OrderStatus.CANCELLED) {
                List<OrderItem> items = em.createNamedQuery(
                                "OrderItem.findByOrder", OrderItem.class)
                        .setParameter("orderId", orderId)
                        .getResultList();
                for (OrderItem item : items) {
                    inventoryService.releaseReservation(
                            item.getProduct().getId(),
                            item.getWarehouse().getId(),
                            item.getQty());
                }
            }

            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "OrderServiceBean", "updateOrderStatus", start, true);
            LOGGER.info("Order " + orderId + " status: " + oldStatus + " → " + newStatus);
            return order;

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "OrderServiceBean", "updateOrderStatus", start, false);
            throw e;
        }
    }


    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public Order findById(Long orderId) {
        return em.find(Order.class, orderId);
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Order> getOrdersByUser(Long userId) {
        return em.createNamedQuery("Order.findByUser", Order.class).setParameter("userId", userId).getResultList();
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Order> getPendingOrders() {
        return em.createNamedQuery("Order.findPendingOrders", Order.class)
                .setParameter("status", Order.OrderStatus.PENDING)
                .getResultList();
    }


    private void sendOrderPlacedMessage(Order order) {
        try {
            String payload = buildOrderPayload(order);
            TextMessage message = jmsContext.createTextMessage(payload);
            message.setStringProperty("messageType", "ORDER_PLACED");
            message.setLongProperty("orderId", order.getId());
            message.setLongProperty("userId", order.getUser().getId());
            jmsContext.createProducer().send(orderQueue, message);

            persistJmsRecord(
                    JmsMessage.DestinationType.QUEUE,
                    "jms/OrderQueue",
                    JmsMessage.MessageType.ORDER_PLACED,
                    payload,
                    message.getJMSMessageID()
            );

            LOGGER.info("JMS ORDER_PLACED sent for order: " + order.getId());
        } catch (JMSException e) {
            LOGGER.severe("Failed to send JMS order message: " + e.getMessage());
            throw new RuntimeException("JMS send failed", e);
        }
    }


    private void sendInventoryUpdateMessage(Order order) {
        try {
            String payload = "{\"orderId\":" + order.getId()
                    + ",\"event\":\"ORDER_CONFIRMED\","
                    + "\"timestamp\":\"" + java.time.LocalDateTime.now() + "\"}";

            TextMessage message = jmsContext.createTextMessage(payload);
            message.setStringProperty("messageType", "INVENTORY_UPDATE");
            jmsContext.createProducer().send(inventoryTopic, message);

            persistJmsRecord(
                    JmsMessage.DestinationType.TOPIC,
                    "jms/InventoryTopic",
                    JmsMessage.MessageType.INVENTORY_UPDATE,
                    payload,
                    message.getJMSMessageID()
            );

            LOGGER.info("JMS INVENTORY_UPDATE sent for confirmed order: " + order.getId());
        } catch (JMSException e) {
            LOGGER.severe("Failed to send inventory update message: " + e.getMessage());
        }
    }

    private void persistJmsRecord(
            JmsMessage.DestinationType destType,
            String destName,
            JmsMessage.MessageType msgType,
            String payload,
            String jmsId) {
        JmsMessage record = new JmsMessage(destType, destName, msgType, payload);
        record.setJmsId(jmsId);
        em.persist(record);
    }

    private String buildOrderPayload(Order order) {
        return "{\"orderId\":" + order.getId()
                + ",\"userId\":" + order.getUser().getId()
                + ",\"finalAmount\":" + order.getFinalAmount()
                + ",\"status\":\"" + order.getStatus() + "\""
                + ",\"placedAt\":\"" + order.getPlacedAt() + "\"}";
    }
}
