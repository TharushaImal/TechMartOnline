package com.techmart.ejb;

import com.techmart.entity.Category;
import com.techmart.entity.PerformanceMetric;
import com.techmart.entity.Product;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.math.BigDecimal;
import java.util.List;
import java.util.logging.Logger;

@Stateless
public class ProductServiceBean {

    private static final Logger LOGGER = Logger.getLogger(ProductServiceBean.class.getName());

    @PersistenceContext(unitName = "TechMartPU")
    private EntityManager em;

    @EJB
    private SystemMonitorBean monitor;

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Product> getAllProducts() {
        long start = monitor.startTimer();
        try {
            List<Product> result = em.createNamedQuery("Product.findAll", Product.class).getResultList();
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "getAllProducts", start, true);
            return result;
        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "getAllProducts", start, false);
            LOGGER.severe("  Error fetching all products: " + e.getMessage());
            throw e;
        }
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public Product getProductById(Long id) {
        long start = monitor.startTimer();
        try {
            Product result = em.find(Product.class, id);
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "getProductById", start, true);
            return result;
        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "getProductById", start, false);
            throw e;
        }
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Product> searchByName(String keyword) {
        long start = monitor.startTimer();
        try {
            List<Product> result = em.createNamedQuery("Product.searchByName", Product.class)
                    .setParameter("name", "%" + keyword + "%")
                    .getResultList();
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "searchByName", start, true);
            return result;
        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "searchByName", start, false);
            throw e;
        }
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Product> getProductsByCategory(Long categoryId) {
        long start = monitor.startTimer();
        try {
            List<Product> result = em.createNamedQuery("Product.findByCategory", Product.class)
                    .setParameter("categoryId", categoryId)
                    .getResultList();
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "getProductsByCategory", start, true);
            return result;
        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "getProductsByCategory", start, false);
            throw e;
        }
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Product createProduct(Product product) {
        long start = monitor.startTimer();
        try {
            em.persist(product);
            em.flush();
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "createProduct", start, true);
            LOGGER.info("  Product created: " + product.getSku());
            return product;
        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "createProduct", start, false);
            LOGGER.severe("Error creating product: " + e.getMessage());
            throw e;
        }
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Product updateProduct(Product product) {
        long start = monitor.startTimer();
        try {
            Product updated = em.merge(product);
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "updateProduct", start, true);
            return updated;
        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "updateProduct", start, false);
            throw e;
        }
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void deactivateProduct(Long productId) {
        Product product = em.find(Product.class, productId);
        if (product != null) {
            product.setActive(false);
            em.merge(product);
            LOGGER.info("  Product deactivated: " + productId);
        }
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Category> getAllCategories() {
        return em.createNamedQuery("Category.findAll", Category.class).getResultList();
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Category> getRootCategories() {
        return em.createNamedQuery("Category.findRootCategories", Category.class).getResultList();
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public Category createCategory(Category category) {
        em.persist(category);
        return category;
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<Product> getProductsByPriceRange(BigDecimal min, BigDecimal max) {
        long start = monitor.startTimer();
        try {
            List<Product> result = em.createQuery(
                            "SELECT p FROM Product p WHERE p.price BETWEEN :min AND :max AND p.active = true",
                            Product.class)
                    .setParameter("min", min)
                    .setParameter("max", max)
                    .getResultList();
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "getProductsByPriceRange", start, true);
            return result;
        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "ProductServiceBean", "getProductsByPriceRange", start, false);
            throw e;
        }
    }
}
