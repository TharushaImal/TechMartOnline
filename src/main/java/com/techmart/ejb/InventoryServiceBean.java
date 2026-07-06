package com.techmart.ejb;

import com.techmart.entity.*;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;
import java.util.logging.Logger;

@Stateless
public class InventoryServiceBean {

    private static final Logger LOGGER = Logger.getLogger(InventoryServiceBean.class.getName());

    @PersistenceContext(unitName = "TechMartPU")
    private EntityManager em;

    @EJB
    private SystemMonitorBean monitor;


    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public Inventory findByProductAndWarehouse(Long productId, Long warehouseId) {
        long start = monitor.startTimer();
        try {
            Inventory result = em.createNamedQuery(
                            "Inventory.findByProductAndWarehouse", Inventory.class)
                    .setParameter("productId", productId)
                    .setParameter("warehouseId", warehouseId)
                    .setMaxResults(1)
                    .getResultList()
                    .stream()
                    .findFirst()
                    .orElse(null);
            monitor.recordMetric(PerformanceMetric.MetricType.DB_QUERY,
                    "InventoryServiceBean", "findByProductAndWarehouse", start, true);
            return result;
        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.DB_QUERY,
                    "InventoryServiceBean", "findByProductAndWarehouse", start, false);
            return null;
        }
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Inventory> getInventoryByProduct(Long productId) {
        return em.createNamedQuery("Inventory.findByProduct", Inventory.class)
                .setParameter("productId", productId)
                .getResultList();
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Inventory> getLowStockItems() {
        long start = monitor.startTimer();
        List<Inventory> result = em.createNamedQuery("Inventory.findLowStock", Inventory.class)
                .getResultList();
        monitor.recordMetric(PerformanceMetric.MetricType.DB_QUERY,
                "InventoryServiceBean", "getLowStockItems", start, true);
        return result;
    }


    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public int getTotalAvailableStock(Long productId) {
        long start = monitor.startTimer();
        try {
            List<Inventory> inventories = getInventoryByProduct(productId);
            int total = inventories.stream()
                    .mapToInt(Inventory::getAvailableQty)
                    .sum();
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "InventoryServiceBean", "getTotalAvailableStock", start, true);
            return total;
        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "InventoryServiceBean", "getTotalAvailableStock", start, false);
            throw e;
        }
    }


    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public boolean reserveStock(Long productId, Long warehouseId, int quantity) {
        long start = monitor.startTimer();
        try {
            Inventory inventory = findByProductAndWarehouse(productId, warehouseId);
            if (inventory == null) {
                LOGGER.warning("No inventory found for product " + productId
                        + " at warehouse " + warehouseId);
                return false;
            }
            if (inventory.getAvailableQty() < quantity) {
                LOGGER.warning("Insufficient stock: available="
                        + inventory.getAvailableQty() + ", requested=" + quantity);
                return false;
            }

            inventory.setReservedQty(inventory.getReservedQty() + quantity);
            em.merge(inventory);
            createInventoryLog(inventory, InventoryLog.ChangeType.RESERVATION, inventory.getQty(), quantity, inventory.getQty());
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "InventoryServiceBean", "reserveStock", start, true);
            LOGGER.info("Reserved " + quantity + " units of product " + productId);
            return true;

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "InventoryServiceBean", "reserveStock", start, false);
            LOGGER.severe("Stock reservation failed: " + e.getMessage());
            throw e;
        }
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void deductStock(Long productId, Long warehouseId, int quantity) {
        long start = monitor.startTimer();
        try {
            Inventory inventory = findByProductAndWarehouse(productId, warehouseId);
            if (inventory == null) throw new IllegalStateException("Inventory not found");

            int qtyBefore = inventory.getQty();
            int qtyAfter  = qtyBefore - quantity;

            inventory.setQty(qtyAfter);
            inventory.setReservedQty(Math.max(0, inventory.getReservedQty() - quantity));
            em.merge(inventory);

            createInventoryLog(inventory, InventoryLog.ChangeType.SALE, qtyBefore, -quantity, qtyAfter);

            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "InventoryServiceBean", "deductStock", start, true);
            LOGGER.info("Deducted " + quantity + " units from product " + productId);

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "InventoryServiceBean", "deductStock", start, false);
            throw e;
        }
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void releaseReservation(Long productId, Long warehouseId, int quantity) {
        Inventory inventory = findByProductAndWarehouse(productId, warehouseId);
        if (inventory != null) {
            inventory.setReservedQty(Math.max(0, inventory.getReservedQty() - quantity));
            em.merge(inventory);
            createInventoryLog(inventory, InventoryLog.ChangeType.RELEASE, inventory.getQty(), quantity, inventory.getQty());
            LOGGER.info("Released reservation of " + quantity
                    + " units for product " + productId);
        }
    }


    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void restockProduct(Long productId, Long warehouseId, int quantity, String notes) {
        long start = monitor.startTimer();
        try {
            Inventory inventory = findByProductAndWarehouse(productId, warehouseId);
            if (inventory == null) {
                Product product   = em.find(Product.class, productId);
                Warehouse warehouse = em.find(Warehouse.class, warehouseId);
                inventory = new Inventory(product, warehouse, quantity);
                em.persist(inventory);
            } else {
                int qtyBefore = inventory.getQty();
                inventory.setQty(qtyBefore + quantity);
                em.merge(inventory);
                createInventoryLog(inventory, InventoryLog.ChangeType.RESTOCK, qtyBefore, quantity, inventory.getQty());
            }

            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "InventoryServiceBean", "restockProduct", start, true);
            LOGGER.info("Restocked " + quantity + " units of product " + productId
                    + " at warehouse " + warehouseId);

        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "InventoryServiceBean", "restockProduct", start, false);
            throw e;
        }
    }


    private void createInventoryLog(Inventory inventory, InventoryLog.ChangeType type, int qtyBefore, int qtyChange, int qtyAfter) {
        InventoryLog log = new InventoryLog(
                inventory,
                inventory.getProduct(),
                inventory.getWarehouse(),
                type,
                qtyBefore,
                qtyChange,
                qtyAfter
        );
        em.persist(log);
    }
}
