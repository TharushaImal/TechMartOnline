package com.techmart.web.jsf;

import com.techmart.ejb.InventoryServiceBean;
import com.techmart.ejb.ProductServiceBean;
import com.techmart.entity.Category;
import com.techmart.entity.Product;
import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Named;

import java.io.Serializable;
import java.util.List;
import java.util.logging.Logger;

@Named("productController")
@RequestScoped
public class ProductController implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(ProductController.class.getName());

    @EJB
    private ProductServiceBean productService;

    @EJB
    private InventoryServiceBean inventoryService;

    private List<Product> products;
    private List<Category> categories;
    private Product selectedProduct;
    private String searchKeyword;
    private Long selectedCategoryId;


    @PostConstruct
    public void init() {
        loadProducts();
        loadCategories();
    }


    public String search() {
        if (searchKeyword != null && !searchKeyword.isBlank()) {
            products = productService.searchByName(searchKeyword);
        } else {
            loadProducts();
        }
        return null;
    }

    public String filterByCategory() {
        if (selectedCategoryId != null) {
            products = productService.getProductsByCategory(selectedCategoryId);
        } else {
            loadProducts();
        }
        return null;
    }

    public String viewProduct(Long productId) {
        selectedProduct = productService.getProductById(productId);
        return "productDetail?faces-redirect=true&productId=" + productId;
    }

    public String loadProductDetail(Long productId) {
        selectedProduct = productService.getProductById(productId);
        return null;
    }

    public int getAvailableStock(Long productId) {
        try {
            return inventoryService.getTotalAvailableStock(productId);
        } catch (Exception e) {
            return 0;
        }
    }

    public boolean isInStock(Long productId) {
        return getAvailableStock(productId) > 0;
    }

    private void loadProducts() {
        try {
            products = productService.getAllProducts();
        } catch (Exception e) {
            LOGGER.severe("Failed to load products: " + e.getMessage());
            products = List.of();
        }
    }

    private void loadCategories() {
        try {
            categories = productService.getRootCategories();
        } catch (Exception e) {
            LOGGER.severe("Failed to load categories: " + e.getMessage());
            categories = List.of();
        }
    }


    public List<Product> getProducts() {
        return products;
    }

    public void setProducts(List<Product> products) {
        this.products = products;
    }

    public List<Category> getCategories() {
        return categories;
    }

    public void setCategories(List<Category> categories) {
        this.categories = categories;
    }

    public Product getSelectedProduct() {
        return selectedProduct;
    }

    public void setSelectedProduct(Product selectedProduct) {
        this.selectedProduct = selectedProduct;
    }

    public String getSearchKeyword() {
        return searchKeyword;
    }

    public void setSearchKeyword(String searchKeyword) {
        this.searchKeyword = searchKeyword;
    }

    public Long getSelectedCategoryId() {
        return selectedCategoryId;
    }

    public void setSelectedCategoryId(Long selectedCategoryId) {
        this.selectedCategoryId = selectedCategoryId;
    }
}
