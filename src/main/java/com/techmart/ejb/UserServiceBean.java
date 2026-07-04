package com.techmart.ejb;

import com.techmart.entity.PerformanceMetric;
import com.techmart.entity.User;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.NoResultException;
import jakarta.persistence.PersistenceContext;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.List;
import java.util.logging.Logger;

@Stateless
public class UserServiceBean {

    private static final Logger LOGGER = Logger.getLogger(UserServiceBean.class.getName());

    @PersistenceContext(unitName = "TechMartPU")
    private EntityManager em;

    @EJB
    private SystemMonitorBean monitor;


    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public User authenticate(String username, String plainPassword) {
        long start = monitor.startTimer();
        try {
            User user = em.createNamedQuery("User.findByUsername", User.class)
                    .setParameter("username", username).getSingleResult();

            String hashedInput = hashPassword(plainPassword);
            if (user.getPasswordHash().equals(hashedInput)) {
                monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                        "UserServiceBean", "authenticate", start, true);
                LOGGER.info("  User authenticated: " + username);
                return user;
            }
            return null;

        } catch (NoResultException e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "UserServiceBean", "authenticate", start, false);
            return null;
        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "UserServiceBean", "authenticate", start, false);
            LOGGER.severe("  Authentication error: " + e.getMessage());
            throw e;
        }
    }


    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public User registerUser(String username, String email, String plainPassword, String fname, String lname) {
        long start = monitor.startTimer();
        try {
            if (usernameExists(username)) {
                throw new IllegalArgumentException("Username already taken: " + username);
            }
            if (emailExists(email)) {
                throw new IllegalArgumentException("Email already registered: " + email);
            }

            User user = new User(username, email, hashPassword(plainPassword), fname, lname);
            em.persist(user);
            em.flush();

            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "UserServiceBean", "registerUser", start, true);
            LOGGER.info("  New user registered: " + username);
            return user;

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            monitor.recordMetric(PerformanceMetric.MetricType.EJB_RESPONSE,
                    "UserServiceBean", "registerUser", start, false);
            LOGGER.severe("  Registration error: " + e.getMessage());
            throw e;
        }
    }


    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public User findById(Long id) {
        return em.find(User.class, id);
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public User findByEmail(String email) {
        try {
            return em.createNamedQuery("User.findByEmail", User.class)
                    .setParameter("email", email)
                    .getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }

    @TransactionAttribute(TransactionAttributeType.SUPPORTS)
    public List<User> getAllUsers() {
        return em.createNamedQuery("User.findAll", User.class).getResultList();
    }


    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public User updateProfile(User user) {
        return em.merge(user);
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void changePassword(Long userId, String newPlainPassword) {
        User user = em.find(User.class, userId);
        if (user != null) {
            user.setPasswordHash(hashPassword(newPlainPassword));
            em.merge(user);
            LOGGER.info("  Password changed for user: " + userId);
        }
    }

    @TransactionAttribute(TransactionAttributeType.REQUIRED)
    public void deactivateUser(Long userId) {
        User user = em.find(User.class, userId);
        if (user != null) {
            user.setActive(false);
            em.merge(user);
        }
    }


    private boolean usernameExists(String username) {
        Long count = em.createQuery(
                        "SELECT COUNT(u) FROM User u WHERE u.username = :username", Long.class)
                .setParameter("username", username)
                .getSingleResult();
        return count > 0;
    }

    private boolean emailExists(String email) {
        Long count = em.createQuery(
                        "SELECT COUNT(u) FROM User u WHERE u.email = :email", Long.class)
                .setParameter("email", email)
                .getSingleResult();
        return count > 0;
    }


    private String hashPassword(String plainPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(plainPassword.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
