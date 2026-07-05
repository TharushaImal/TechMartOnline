package com.techmart.web.jsf;

import com.techmart.ejb.OrderServiceBean;
import com.techmart.ejb.ShoppingCartBean;
import com.techmart.entity.CartItem;
import com.techmart.entity.Order;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.SessionScoped;
import jakarta.inject.Named;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;
import java.util.logging.Logger;

@Named("cartController")
@SessionScoped
public class CartController implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(CartController.class.getName());

    @EJB
    private ShoppingCartBean cartBean;

    @EJB
    private OrderServiceBean orderService;


    public void initCart(Long userId) {
        try {
            cartBean.initializeCart(userId);
        } catch (Exception e) {
            LOGGER.severe("Cart init failed: " + e.getMessage());
        }
    }


    public String addToCart(Long productId) {
        try {
            cartBean.addItem(productId, 1);
            return null;
        } catch (IllegalStateException e) {
            LOGGER.warning("Add to cart failed: " + e.getMessage());
            return null;
        }
    }

    public String removeFromCart(Long productId) {
        try {
            cartBean.removeItem(productId);
            return null;
        } catch (Exception e) {
            LOGGER.warning("Remove from cart failed: " + e.getMessage());
            return null;
        }
    }

    public String updateQuantity(Long productId, int newQty) {
        try {
            cartBean.updateItemQuantity(productId, newQty);
            return null;
        } catch (Exception e) {
            LOGGER.warning("Update quantity failed: " + e.getMessage());
            return null;
        }
    }


    public String checkout(Long shippingAddressId) {
        try {
            Long sessionId = cartBean.getSessionId();
            Order order    = orderService.placeOrder(sessionId, shippingAddressId);
            cartBean.checkoutComplete();

            LOGGER.info("Checkout complete — order: " + order.getId());
            return "orderConfirmation?faces-redirect=true&orderId=" + order.getId();

        } catch (IllegalStateException e) {
            LOGGER.warning("Checkout failed: " + e.getMessage());
            return null;
        }
    }

    public String clearCart() {
        cartBean.clearCart();
        return null;
    }

    public List<CartItem> getCartItems() {
        try {
            return cartBean.getCartItems();
        } catch (Exception e) {
            return List.of();
        }
    }

    public BigDecimal getCartTotal() {
        try {
            return cartBean.getCartTotal();
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    public int getItemCount() {
        try {
            return cartBean.getItemCount();
        } catch (Exception e) {
            return 0;
        }
    }

    public boolean isCartEmpty() {
        try {
            return cartBean.isEmpty();
        } catch (Exception e) {
            return true;
        }
    }
}
