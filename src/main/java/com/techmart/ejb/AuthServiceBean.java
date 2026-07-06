package com.techmart.ejb;

import com.techmart.entity.User;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.List;

@Stateless
public class AuthServiceBean {

    @PersistenceContext
    private EntityManager em;

    public User authenticate(String email, String password) {

        List<User> users = em.createQuery(
                        "SELECT u FROM User u WHERE u.email = :email AND u.password = :password", User.class)
                .setParameter("email", email)
                .setParameter("password", password)
                .getResultList();

        if (users.isEmpty()) {
            return null;
        }
        return users.get(0);
    }
}
