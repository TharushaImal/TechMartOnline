package com.techmart.ejb;

import com.techmart.entity.*;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.ejb.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceContextType;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

@Stateful
@StatefulTimeout(value = 30, unit = TimeUnit.MINUTES)
public class ShoppingCartBean {

    private static final Logger LOGGER = Logger.getLogger(ShoppingCartBean.class.getName());

    @PersistenceContext(unitName = "TechMartPU", type = PersistenceContextType.TRANSACTION)
    private EntityManager em;

    @EJB
    private SystemMonitorBean monitor;

    @EJB
    private InventoryServiceBean inventoryService;

    private User currentUser;
    private ShoppingSession session;
    private List<CartItem> cartItems = new ArrayList<>();
    private boolean initialized = false;

    @PostConstruct
    public void onCreated() {
        LOGGER.info("ShoppingCartBean instance CREATED — " + "Payara assigned this instance to a new client session");
        cartItems = new ArrayList<>();
        initialized = false;
    }

    @PreDestroy
    public void onDestroyed() {
        if (session != null && !cartItems.isEmpty()) {
            try {
                persistCartState();
                LOGGER.info("ShoppingCartBean DESTROYED — cart state saved for session: " + session.getId());
            } catch (Exception e) {
                LOGGER.warning("Could not persist cart on destroy: " + e.getMessage());
            }
        }
    }


    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void initializeCart(Long userId) {
        long start = monitor.startTimer();
        try {
            this.currentUser = em.find(User.class, userId);
            if (currentUser == null) {
                throw new IllegalArgumentException("User not found: " + userId);
            }

            List<ShoppingSession> activeSessions = em.createNamedQuery(
                            "ShoppingSession.findActiveByUser", ShoppingSession.class)
                    .setParameter("userId", userId)
                    .getResultList();

            if (!activeSessions.isEmpty()) {
                this.session = activeSessions.get(0);
                this.cartItems = em.createNamedQuery(
                                "CartItem.findBySession", CartItem.class)
                        .setParameter("sessionId", session.getId())
                        .getResultList();
                LOGGER.info("Restored existing cart — " + cartItems.size() + " items");
            } else {
                String token = UUID.randomUUID().toString();
                this.session = new ShoppingSession(currentUser, token);
                em.persist(session);
                this.cartItems = new ArrayList<>();
                LOGGER.info("New shopping session created: " + token);
            }

            this.initialized = true;
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE, "ShoppingCartBean", "initializeCart", start, true);

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE, "ShoppingCartBean", "initializeCart", start, false);
            throw e;
        }
    }


    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void addItem(Long productId, int quantity) {
        ensureInitialized();
        long start = monitor.startTimer();
        try {
            Product product = em.find(Product.class, productId);
            if (product == null) {
                throw new IllegalArgumentException("Product not found: " + productId);
            }

            for (CartItem item : cartItems) {
                if (item.getProduct().getId().equals(productId)) {
                    int newQty = item.getQty() + quantity;
                    item.setQty(newQty);
                    em.merge(item);
                    LOGGER.info("Updated cart item quantity: product=" + productId + ", newQty=" + newQty);
                    monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE, "ShoppingCartBean", "addItem", start, true);
                    return;
                }
            }

            int available = inventoryService.getTotalAvailableStock(productId);
            if (available < quantity) {
                throw new IllegalStateException("Insufficient stock. Available: " + available);
            }

            CartItem newItem = new CartItem(session, product, quantity, product.getPrice());
            em.persist(newItem);
            cartItems.add(newItem);

            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE, "ShoppingCartBean", "addItem", start, true);
            LOGGER.info("Added to cart: " + product.getSku() + " x" + quantity);

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE, "ShoppingCartBean", "addItem", start, false);
            throw e;
        }
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void removeItem(Long productId) {
        ensureInitialized();
        CartItem toRemove = null;
        for (CartItem item : cartItems) {
            if (item.getProduct().getId().equals(productId)) {
                toRemove = item;
                break;
            }
        }

        if (toRemove != null) {
            em.remove(em.contains(toRemove) ? toRemove : em.merge(toRemove));
            cartItems.remove(toRemove);
            LOGGER.info("Removed from cart: product=" + productId);
        }
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void updateItemQuantity(Long productId, int newQuantity) {
        ensureInitialized();
        if (newQuantity <= 0) {
            removeItem(productId);
            return;
        }

        for (CartItem item : cartItems) {
            if (item.getProduct().getId().equals(productId)) {
                item.setQty(newQuantity);
                em.merge(item);
                return;
            }
        }
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void clearCart() {
        ensureInitialized();
        for (CartItem item : cartItems) {
            if (em.contains(item)) {
                em.remove(item);
            } else {
                em.remove(em.merge(item));
            }
        }
        cartItems.clear();
        LOGGER.info("Cart cleared for session: " + session.getId());
    }


    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public List<CartItem> getCartItems() {
        ensureInitialized();
        return new ArrayList<>(cartItems);
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public int getItemCount() {
        return cartItems.size();
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public BigDecimal getCartTotal() {
        return cartItems.stream().map(CartItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public boolean isEmpty() {
        return cartItems.isEmpty();
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public Long getSessionId() {
        return session != null ? session.getId() : null;
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public User getCurrentUser() {
        return currentUser;
    }


    @Remove
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void abandonCart() {
        if (session != null) {
            session.setStatus(ShoppingSession.SessionStatus.ABANDONED);
            em.merge(session);
            LOGGER.info("Cart abandoned — session: " + session.getId());
        }
    }

    @Remove
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public void checkoutComplete() {
        LOGGER.info("Checkout complete — ShoppingCartBean instance being removed. "
                + "Payara will call @PreDestroy and destroy this instance.");
    }


    private void ensureInitialized() {
        if (!initialized) {
            throw new IllegalStateException("ShoppingCartBean not initialized. Call initializeCart(userId) first.");
        }
    }

    private void persistCartState() {
        if (session != null) {
            session.setLastAccessed(java.time.LocalDateTime.now());
            em.merge(session);
        }
    }
}
