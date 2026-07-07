package com.techmart.arquillian;

import com.techmart.ejb.InventoryServiceBean;
import com.techmart.ejb.OrderServiceBean;
import com.techmart.entity.*;
import jakarta.ejb.EJB;
import org.jboss.arquillian.container.test.api.Deployment;
import org.jboss.arquillian.junit5.ArquillianExtension;
import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.asset.StringAsset;
import org.jboss.shrinkwrap.api.spec.WebArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(ArquillianExtension.class)
public class OrderProcessingIT {

    @EJB private OrderServiceBean orderService;
    @EJB private InventoryServiceBean inventoryService;

    @Deployment
    public static WebArchive createDeployment() {
        return ShrinkWrap.create(WebArchive.class, "techmart-test.war")
                .addPackages(true, "com.techmart")
                .addAsResource("META-INF/persistence.xml", "META-INF/persistence.xml")
                // Use StringAsset for beans.xml to avoid file path issues
                .addAsWebInfResource(new StringAsset("<beans bean-discovery-mode=\"all\"/>"), "beans.xml");
//        return ShrinkWrap.create(WebArchive.class, "techmart-test.war")
//                .addPackages(true, "com.techmart")
//                .addAsResource("META-INF/persistence.xml", "META-INF/persistence.xml")
//                .addAsWebInfResource("beans.xml")
//                .addAsWebInfResource(new File("src/main/webapp/WEB-INF/beans.xml"), "beans.xml");
    }

    @Test
    public void testReserveStockAndOrderFlow() {
        boolean reserved = inventoryService.reserveStock(1L, 1L, 10);
        assertTrue(reserved, "Should successfully reserve stock");

        assertTrue(inventoryService.getTotalAvailableStock(1L) >= 0);
    }
}
