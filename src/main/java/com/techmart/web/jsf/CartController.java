package com.techmart.web.jsf;

import com.techmart.ejb.OrderServiceBean;
import com.techmart.ejb.ShoppingCartBean;
import com.techmart.ejb.ShoppingCartBean.CartItemDTO;
import com.techmart.entity.CartItem;
import com.techmart.entity.Order;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.SessionScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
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
            LOGGER.info("Cart initialized for userId: " + userId);
        } catch (Exception e) {
            LOGGER.severe("Cart init failed: " + e.getMessage());
        }
    }


    public String addToCart(Long productId) {
        if (!cartBean.isInitialized()) {
            addMessage("Please sign in to add items to your cart.");
            return "/pages/login?faces-redirect=true";
        }
        try {
            cartBean.addItem(productId, 1);
            addInfo("Item added to cart!");
            return null;
        } catch (IllegalStateException e) {
            addMessage("Sorry, insufficient stock: " + e.getMessage());
            return null;
        }catch (Exception e) {
            addMessage("Could not add item. Please try again.");
            LOGGER.warning("addToCart failed: " + e.getMessage());
            return null;
        }
    }

    public String removeFromCart(Long productId) {
        if (!cartBean.isInitialized()) {
            return null;
        }
        try {
            cartBean.removeItem(productId);
            return null;
        } catch (Exception e) {
            LOGGER.warning("Could not remove item.");
            return null;
        }
    }

    public String updateQuantity(Long productId, int newQty) {
        if (!cartBean.isInitialized()) {
            return null;
        }
        try {
            cartBean.updateItemQuantity(productId, newQty);
            return null;
        } catch (Exception e) {
//            LOGGER.warning("Update quantity failed: " + e.getMessage());
            addMessage("Could not update quantity.");
            return null;
        }
    }


    public String checkout(Long shippingAddressId) {
        if (!cartBean.isInitialized()) {
            return "/pages/login?faces-redirect=true";
        }
        try {
            Long sessionId = cartBean.getSessionId();
            orderService.placeOrder(sessionId, shippingAddressId);
            cartBean.checkoutComplete();
            return "/pages/orderConfirmation?faces-redirect=true";

        } catch (Exception e) {
            addMessage("Checkout failed: " + e.getMessage());
            LOGGER.severe("Checkout error: " + e.getMessage());
            return null;
        }
    }

    public String clearCart() {
        if (!cartBean.isInitialized()) {
            return null;
        }
        try {
            cartBean.clearCart();
        } catch (Exception e) {
            LOGGER.warning("clearCart failed: " + e.getMessage());
        }
        return null;
    }

    public List<CartItemDTO> getCartItems() {
        try {
            if (!cartBean.isInitialized()) {
                return List.of();
            }
            return cartBean.getCartItems();
        } catch (Exception e) {
            return List.of();
        }
    }

    public BigDecimal getCartTotal() {
        try {
            if (!cartBean.isInitialized()) {
                return BigDecimal.ZERO;
            }
            return cartBean.getCartTotal();
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    public int getItemCount() {
        try {
            if (!cartBean.isInitialized()) {
                return 0;
            }
            return cartBean.getItemCount();
        } catch (Exception e) {
            return 0;
        }
    }

    public boolean isCartEmpty() {
        try {
            if (!cartBean.isInitialized()) {
                return true;
            }
            return cartBean.isEmpty();
        } catch (Exception e) {
            return true;
        }
    }

    private void addMessage(String msg) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_WARN, msg, null));
    }

    private void addInfo(String msg) {
        FacesContext.getCurrentInstance().addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, msg, null));
    }
}
