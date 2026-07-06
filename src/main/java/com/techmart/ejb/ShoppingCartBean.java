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


    //    private User currentUser;
//    private ShoppingSession session;
    private Long userId;
    private Long sessionId;
    private String sessionToken;
    private List<CartItemDTO> cartItems = new ArrayList<>();
    private boolean initialized = false;


    public static class CartItemDTO implements java.io.Serializable {
        private Long cartItemId;
        private Long productId;
        private String productName;
        private String productSku;
        private BigDecimal unitPrice;
        private int qty;

        public CartItemDTO(Long cartItemId, Long productId, String productName, String productSku, BigDecimal unitPrice, int qty) {
            this.cartItemId = cartItemId;
            this.productId = productId;
            this.productName = productName;
            this.productSku = productSku;
            this.unitPrice = unitPrice;
            this.qty = qty;
        }

        public BigDecimal getSubtotal() {
            if (unitPrice == null) return BigDecimal.ZERO;
            return unitPrice.multiply(BigDecimal.valueOf(qty));
        }

        public Long getCartItemId() {
            return cartItemId;
        }

        public Long getProductId() {
            return productId;
        }

        public String getProductName() {
            return productName;
        }

        public String getProductSku() {
            return productSku;
        }

        public BigDecimal getUnitPrice() {
            return unitPrice;
        }

        public int getQty() {
            return qty;
        }

        public void setQty(int v) {
            this.qty = v;
        }
    }

    @PostConstruct
    public void onCreated() {
        cartItems = new ArrayList<>();
        initialized = false;
        LOGGER.info("ShoppingCartBean instance CREATED by Payara");
    }

    @PreDestroy
    public void onDestroyed() {
        LOGGER.info("ShoppingCartBean instance DESTROYED -- " + "userId=" + userId + ", items=" + cartItems.size());
    }


    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void initializeCart(Long userId) {
        long start = monitor.startTimer();
        try {
            this.userId = userId;
            User user = em.find(User.class, userId);
            if (user == null) {
                throw new IllegalArgumentException("User not found: " + userId);
            }

            List<ShoppingSession> activeSessions = em.createNamedQuery(
                            "ShoppingSession.findActiveByUser", ShoppingSession.class)
                    .setParameter("userId", userId)
                    .setParameter("status", ShoppingSession.SessionStatus.ACTIVE)
                    .getResultList();

            if (!activeSessions.isEmpty()) {
                ShoppingSession existing = activeSessions.get(0);
                this.sessionId = existing.getId();
                this.sessionToken = existing.getSessionToken();

                loadCartItemsFromDB(existing.getId());
                LOGGER.info("Restored existing cart -- " + cartItems.size() + " items for user " + userId);

//                this.session = activeSessions.get(0);
//                this.cartItems = em.createNamedQuery(
//                                "CartItem.findBySession", CartItem.class)
//                        .setParameter("sessionId", session.getId())
//                        .getResultList();
//                LOGGER.info("Restored existing cart — " + cartItems.size() + " items");
            } else {
                ShoppingSession newSession = new ShoppingSession(user, UUID.randomUUID().toString());
                em.persist(newSession);
                em.flush();
                this.sessionId = newSession.getId();
                this.sessionToken = newSession.getSessionToken();
                this.cartItems = new ArrayList<>();
                LOGGER.info("Created new shopping session for user: " + userId);

//                String token = UUID.randomUUID().toString();
//                this.session = new ShoppingSession(currentUser, token);
//                em.persist(session);
//                this.cartItems = new ArrayList<>();
//                LOGGER.info("New shopping session created: " + token);
            }

            this.initialized = true;
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE, "ShoppingCartBean", "initializeCart", start, true);

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE, "ShoppingCartBean", "initializeCart", start, false);
            LOGGER.severe("Cart init failed: " + e.getMessage());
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

            for (CartItemDTO item : cartItems) {
                if (item.getProductId().equals(productId)) {
                    int newQty = item.getQty() + quantity;

                    CartItem dbItem = em.find(CartItem.class, item.getCartItemId());
                    if (dbItem != null) {
                        dbItem.setQty(newQty);
                        em.merge(dbItem);
                    }

                    item.setQty(newQty);
//                    em.merge(item);
                    monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE, "ShoppingCartBean", "addItem", start, true);
                    LOGGER.info("Updated cart item qty: product=" + productId + ", newQty=" + newQty);

                    return;
                }
            }

            int available = inventoryService.getTotalAvailableStock(productId);
            if (available < quantity) {
                throw new IllegalStateException("Insufficient stock. Available: " + available);
            }

            ShoppingSession session = em.find(ShoppingSession.class, sessionId);
            CartItem newDbItem = new CartItem(session, product, quantity, product.getPrice());
            em.persist(newDbItem);
            em.flush();

            cartItems.add(new CartItemDTO(
                    newDbItem.getId(),
                    product.getId(),
                    product.getName(),
                    product.getSku(),
                    product.getPrice(),
                    quantity
            ));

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
        CartItemDTO toRemove = null;
        for (CartItemDTO item : cartItems) {
            if (item.getProductId().equals(productId)) {
                toRemove = item;
                break;
            }
        }

        if (toRemove != null) {
            CartItem dbItem = em.find(CartItem.class, toRemove.getCartItemId());
            if (dbItem != null) {
                em.remove(dbItem);
            }
            cartItems.remove(toRemove);
            LOGGER.info("Removed from cart: product=" + productId);
        }
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void updateItemQuantity(Long productId, int newQty) {
        ensureInitialized();
        if (newQty <= 0) {
            removeItem(productId);
            return;
        }

        for (CartItemDTO item : cartItems) {
            if (item.getProductId().equals(productId)) {
                CartItem dbItem = em.find(CartItem.class, item.getCartItemId());
                if (dbItem != null) {
                    dbItem.setQty(newQty);
                    em.merge(dbItem);
                }
                item.setQty(newQty);
                return;
            }
        }
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void clearCart() {
        ensureInitialized();
        for (CartItemDTO item : cartItems) {
            CartItem dbItem = em.find(CartItem.class, item.getCartItemId());
            if (dbItem != null) {
                em.remove(dbItem);
            }
        }
        cartItems.clear();
        LOGGER.info("Cart cleared for session: " + sessionId);
    }


    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public List<CartItemDTO> getCartItems() {
//        ensureInitialized();
        return new ArrayList<>(cartItems);
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public int getItemCount() {
        return cartItems.size();
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public BigDecimal getCartTotal() {
        return cartItems.stream().map(CartItemDTO::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public boolean isEmpty() {
        return cartItems.isEmpty();
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public Long getSessionId() {
//        return session != null ? session.getId() : null;
        return sessionId;
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public Long getUserId() {
        return userId;
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public boolean isInitialized() {
        return initialized;
    }


    @Remove
    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void abandonCart() {
        if (sessionId != null) {
            ShoppingSession session = em.find(ShoppingSession.class, sessionId);
            if (session != null) {
                session.setStatus(ShoppingSession.SessionStatus.ABANDONED);
                em.merge(session);
            }
        }
        LOGGER.info("Cart abandoned — sessionId: " + sessionId);
    }

    @Remove
    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public void checkoutComplete() {
        LOGGER.info("Checkout complete -- ShoppingCartBean being removed");
    }


    private void ensureInitialized() {
        if (!initialized) {
            throw new IllegalStateException("ShoppingCartBean not initialized. Call initializeCart(userId) first.");
        }
    }

    private void loadCartItemsFromDB(Long sessionId) {
        cartItems = new ArrayList<>();
        List<CartItem> dbItems = em.createNamedQuery("CartItem.findBySession", CartItem.class)
                .setParameter("sessionId", sessionId)
                .getResultList();

        for (CartItem dbItem : dbItems) {
            Product p = dbItem.getProduct();
            cartItems.add(new CartItemDTO(
                    dbItem.getId(),
                    p.getId(),
                    p.getName(),
                    p.getSku(),
                    dbItem.getUnitPrice(),
                    dbItem.getQty()));
        }
        LOGGER.info("Loaded " + cartItems.size() + " cart items from DB into memory");
    }

//    private void persistCartState() {
//        if (session != null) {
//            session.setLastAccessed(java.time.LocalDateTime.now());
//            em.merge(session);
//        }
//    }
}
