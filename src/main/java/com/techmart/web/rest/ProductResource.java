package com.techmart.web.rest;

import com.techmart.ejb.ProductServiceBean;
import com.techmart.entity.Product;
import jakarta.ejb.EJB;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/products")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProductResource {

    @EJB
    private ProductServiceBean productServiceBean;


    @GET
    public Response getProducts(@QueryParam("search") String searchKeyword, @QueryParam("category") Long categoryId) {

        try {
            List<Product> products;

            if (searchKeyword != null && !searchKeyword.isBlank()) {
                products = productServiceBean.searchByName(searchKeyword);
            } else if (categoryId != null) {
                products = productServiceBean.getProductsByCategory(categoryId);
            } else {
                products = productServiceBean.getAllProducts();
            }
            return Response.ok(products).build();

        } catch (Exception e) {
            return Response.serverError().entity("{\"error\":\"Failed to fetch products: " + e.getMessage() + "\"}").build();
        }
    }


    @GET
    @Path("/{id}")
    public Response getProductById(@PathParam("id") Long id) {
        try {
            Product product = productServiceBean.getProductById(id);
            if (product == null) {
                return Response.status(Response.Status.NOT_FOUND).entity("{\"error\":\"Product not found: " + id + "\"}").build();
            }
            return Response.ok(product).build();
        } catch (Exception e) {
            return Response.serverError().entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }


    @POST
    public Response createProduct(Product product) {
        try {
            Product created = productServiceBean.createProduct(product);
            return Response.status(Response.Status.CREATED).entity(created).build();
        } catch (Exception e) {
            return Response.serverError().entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }


    @PUT
    @Path("/{id}")
    public Response updateProduct(@PathParam("id") Long id, Product product) {
        try {
            product = productServiceBean.updateProduct(product);
            return Response.ok(product).build();
        } catch (Exception e) {
            return Response.serverError().entity("{\"error\":\"" + e.getMessage() + "\"}").build();
        }
    }
}
