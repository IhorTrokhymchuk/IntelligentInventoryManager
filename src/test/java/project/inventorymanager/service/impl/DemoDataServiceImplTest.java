package project.inventorymanager.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import project.inventorymanager.dto.demodata.DemoDataResponseDto;
import project.inventorymanager.exception.repository.EntityAlreadyExistsException;
import project.inventorymanager.model.inventory.Inventory;
import project.inventorymanager.model.inventoryaction.InventoryAction;
import project.inventorymanager.model.inventoryaction.InventoryActionType;
import project.inventorymanager.model.product.Category;
import project.inventorymanager.model.product.Product;
import project.inventorymanager.model.warehouse.Warehouse;
import project.inventorymanager.repositoryservice.CategoryRepositoryService;
import project.inventorymanager.repositoryservice.InventoryActionRepositoryService;
import project.inventorymanager.repositoryservice.InventoryActionTypeRepositoryService;
import project.inventorymanager.repositoryservice.InventoryRepositoryService;
import project.inventorymanager.repositoryservice.ProductRepositoryService;
import project.inventorymanager.repositoryservice.WarehouseRepositoryService;

@ExtendWith(MockitoExtension.class)
class DemoDataServiceImplTest {
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneOffset.UTC);
    @Mock
    private CategoryRepositoryService categoryRepositoryService;
    @Mock
    private WarehouseRepositoryService warehouseRepositoryService;
    @Mock
    private ProductRepositoryService productRepositoryService;
    @Mock
    private InventoryRepositoryService inventoryRepositoryService;
    @Mock
    private InventoryActionRepositoryService inventoryActionRepositoryService;
    @Mock
    private InventoryActionTypeRepositoryService inventoryActionTypeRepositoryService;
    private DemoDataServiceImpl demoDataService;

    @BeforeEach
    void setUp() {
        demoDataService = new DemoDataServiceImpl(
                categoryRepositoryService,
                warehouseRepositoryService,
                productRepositoryService,
                inventoryRepositoryService,
                inventoryActionRepositoryService,
                inventoryActionTypeRepositoryService,
                CLOCK);
    }

    @Test
    @DisplayName("Generated history is consistent: replenishments minus shipments equal stock")
    void generate_validParameters_consistentStock() {
        when(categoryRepositoryService.save(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(warehouseRepositoryService.save(any(Warehouse.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(productRepositoryService.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(inventoryActionTypeRepositoryService.getByTypeName(any()))
                .thenAnswer(invocation -> type(invocation.getArgument(0)));
        when(inventoryActionRepositoryService.save(any(InventoryAction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(inventoryRepositoryService.save(any(Inventory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DemoDataResponseDto result = demoDataService.generate(42, 5, 12);

        assertEquals(5, result.products());
        assertEquals("2025-11", result.fromMonth());
        assertEquals("2026-10", result.toMonth());
        assertTrue(result.shipments() > 0);
        ArgumentCaptor<InventoryAction> actions = ArgumentCaptor.forClass(InventoryAction.class);
        verify(inventoryActionRepositoryService,
                times((int) (result.shipments() + result.replenishments())))
                .save(actions.capture());
        ArgumentCaptor<Inventory> inventories = ArgumentCaptor.forClass(Inventory.class);
        verify(inventoryRepositoryService, times(5)).save(inventories.capture());
        verify(warehouseRepositoryService, times(2)).save(any(Warehouse.class));
        Map<Product, Long> balance = balanceByProduct(actions.getAllValues());
        for (Inventory inventory : inventories.getAllValues()) {
            assertTrue(inventory.getQuantity() >= 0);
            assertEquals(balance.get(inventory.getProduct()), inventory.getQuantity());
        }
    }

    @Test
    @DisplayName("Second generation is rejected when demo category already exists")
    void generate_categoryAlreadyExists_throwsException() {
        doThrow(new EntityAlreadyExistsException("exists"))
                .when(categoryRepositoryService).isExistWithName(DemoDataServiceImpl.CATEGORY_NAME);

        assertThrows(EntityAlreadyExistsException.class,
                () -> demoDataService.generate(42, 5, 12));
        verify(productRepositoryService, never()).save(any(Product.class));
    }

    @Test
    @DisplayName("Invalid parameters are rejected before touching the database")
    void generate_invalidProductsCount_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> demoDataService.generate(42, 0, 12));
        verifyNoInteractions(categoryRepositoryService);
    }

    private static Map<Product, Long> balanceByProduct(List<InventoryAction> actions) {
        Map<Product, Long> balance = new IdentityHashMap<>();
        for (InventoryAction action : actions) {
            long sign = action.getInventoryActionType().getName()
                    == InventoryActionType.InventoryActionTypeName.SHIPMENT ? -1 : 1;
            balance.merge(action.getProduct(), sign * action.getQuantity(), Long::sum);
        }
        return balance;
    }

    private static InventoryActionType type(InventoryActionType.InventoryActionTypeName name) {
        InventoryActionType type = new InventoryActionType();
        type.setName(name);
        return type;
    }
}
