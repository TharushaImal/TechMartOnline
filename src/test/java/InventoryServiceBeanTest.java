import com.techmart.ejb.InventoryServiceBean;
import com.techmart.ejb.SystemMonitorBean;
import com.techmart.entity.Inventory;
import com.techmart.entity.Product;
import com.techmart.entity.Warehouse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceBeanTest {
    @Mock
    private EntityManager em;

    @Mock
    private SystemMonitorBean monitor;

    @InjectMocks
    private InventoryServiceBean inventoryService;

    private Product product;
    private Warehouse warehouse;
    private Inventory inventory;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(1L);
        warehouse = new Warehouse();
        warehouse.setId(1L);
        inventory = new Inventory(product, warehouse, 100);
        inventory.setQty(100);
    }

    @Test
    void reserveStock_Success() {
        TypedQuery<Inventory> query = mock(TypedQuery.class);
        when(em.createNamedQuery(anyString(), eq(Inventory.class)))
                .thenReturn(query);

        when(query.setParameter(anyString(), anyLong())).thenReturn(query);
        when(query.setMaxResults(anyInt())).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(inventory));

        boolean result = inventoryService.reserveStock(1L, 1L, 20);

        assertTrue(result, "Stock reservation should succeed");
        assertEquals(20, inventory.getReservedQty());

        verify(em).merge(inventory);

        verify(monitor, atLeastOnce()).recordMetric(
                any(), anyString(), anyString(), anyLong(), eq(true)
        );
    }

    @Test
    void getLowStockItems_ReturnsItems() {
        TypedQuery<Inventory> query = mock(TypedQuery.class);
        when(em.createNamedQuery(anyString(), eq(Inventory.class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(inventory));

        List<Inventory> lowStock = inventoryService.getLowStockItems();

        assertNotNull(lowStock);
        assertFalse(lowStock.isEmpty());
    }
}
