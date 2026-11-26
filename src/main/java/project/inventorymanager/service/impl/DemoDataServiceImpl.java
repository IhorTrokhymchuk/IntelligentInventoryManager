package project.inventorymanager.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import project.inventorymanager.demodata.DemandProfile;
import project.inventorymanager.demodata.SyntheticDemandGenerator;
import project.inventorymanager.dto.demodata.DemoDataResponseDto;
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
import project.inventorymanager.service.DemoDataService;

/**
 * Fills the database with a reproducible synthetic sales history (shipments and
 * replenishments) used to demonstrate and evaluate demand forecasting.
 */
@Service
@RequiredArgsConstructor
public class DemoDataServiceImpl implements DemoDataService {
    public static final String CATEGORY_NAME = "Автозапчастини (демо)";
    public static final String WAREHOUSE_LOCATION = "Демо-склад";
    public static final int MIN_PRODUCTS = 1;
    public static final int MAX_PRODUCTS = 500;
    public static final int MIN_MONTHS = 6;
    public static final int MAX_MONTHS = 60;
    private static final long WAREHOUSE_CAPACITY = 1_000_000L;
    private static final int MAX_ORDERS_PER_MONTH = 4;
    private static final int LAST_ORDER_DAY = 28;
    private static final int FIRST_WORK_HOUR = 9;
    private static final int WORK_HOURS = 9;
    private static final String[] PART_NAMES = {
        "Фільтр масляний", "Фільтр повітряний", "Фільтр салону", "Фільтр паливний",
        "Колодки гальмівні передні", "Колодки гальмівні задні", "Диск гальмівний",
        "Свічка запалювання", "Котушка запалювання", "Ремінь ГРМ", "Ролик натяжний",
        "Помпа водяна", "Термостат", "Амортизатор передній", "Амортизатор задній",
        "Опора амортизатора", "Наконечник кермової тяги", "Сайлентблок важеля",
        "Підшипник маточини", "Датчик ABS", "Лямбда-зонд", "Щітки склоочисника",
        "Лампа фари H7", "Зчеплення комплект", "Радіатор охолодження"
    };
    private final CategoryRepositoryService categoryRepositoryService;
    private final WarehouseRepositoryService warehouseRepositoryService;
    private final ProductRepositoryService productRepositoryService;
    private final InventoryRepositoryService inventoryRepositoryService;
    private final InventoryActionRepositoryService inventoryActionRepositoryService;
    private final InventoryActionTypeRepositoryService inventoryActionTypeRepositoryService;
    private final Clock clock;

    @Override
    @Transactional
    public DemoDataResponseDto generate(long seed, int products, int months) {
        validate(products, months);
        categoryRepositoryService.isExistWithName(CATEGORY_NAME);
        Category category = categoryRepositoryService.save(createCategory());
        Warehouse warehouse = warehouseRepositoryService.save(createWarehouse());
        InventoryActionType shipment = inventoryActionTypeRepositoryService
                .getByTypeName(InventoryActionType.InventoryActionTypeName.SHIPMENT);
        InventoryActionType replenishment = inventoryActionTypeRepositoryService
                .getByTypeName(InventoryActionType.InventoryActionTypeName.REPLENISHMENT);
        SyntheticDemandGenerator generator = new SyntheticDemandGenerator(seed);
        Random random = generator.getRandom();
        YearMonth start = YearMonth.now(clock).minusMonths(months);
        long[] counters = new long[2];
        long totalStock = 0;
        for (int i = 0; i < products; i++) {
            DemandProfile profile = DemandProfile.forIndex(i, products);
            Product product = productRepositoryService.save(
                    createProduct(i, profile, category, random));
            long[] demand = generator.generate(profile, months);
            Simulation simulation = new Simulation(product, warehouse, shipment, replenishment);
            long stock = simulation.run(demand, start, random, counters);
            Inventory inventory = new Inventory();
            inventory.setProduct(product);
            inventory.setWarehouse(warehouse);
            inventory.setQuantity(stock);
            inventoryRepositoryService.save(inventory);
            totalStock += stock;
        }
        warehouse.setFreeCapacity(WAREHOUSE_CAPACITY - totalStock);
        warehouseRepositoryService.save(warehouse);
        return new DemoDataResponseDto(seed, products, months, start.toString(),
                start.plusMonths(months - 1L).toString(), counters[0], counters[1]);
    }

    private void validate(int products, int months) {
        if (products < MIN_PRODUCTS || products > MAX_PRODUCTS) {
            throw new IllegalArgumentException("Products count must be between "
                    + MIN_PRODUCTS + " and " + MAX_PRODUCTS);
        }
        if (months < MIN_MONTHS || months > MAX_MONTHS) {
            throw new IllegalArgumentException("Months must be between "
                    + MIN_MONTHS + " and " + MAX_MONTHS);
        }
    }

    private Category createCategory() {
        Category category = new Category();
        category.setName(CATEGORY_NAME);
        category.setDescription("Синтетичні дані для демонстрації прогнозування попиту");
        return category;
    }

    private Warehouse createWarehouse() {
        Warehouse warehouse = new Warehouse();
        warehouse.setLocation(WAREHOUSE_LOCATION);
        warehouse.setCapacity(WAREHOUSE_CAPACITY);
        warehouse.setFreeCapacity(WAREHOUSE_CAPACITY);
        return warehouse;
    }

    private Product createProduct(
            int index, DemandProfile profile, Category category, Random random) {
        String code = String.format("DEMO-%04d", index + 1);
        productRepositoryService.isExistWithUniqCodeThrowException(code);
        Set<Category> categories = new HashSet<>();
        categories.add(category);
        Product product = new Product();
        product.setName(PART_NAMES[index % PART_NAMES.length] + " " + code);
        product.setUniqCode(code);
        BigDecimal wholesale = BigDecimal.valueOf(100 + random.nextInt(2900));
        product.setWholesalePrice(wholesale);
        product.setRetailPrice(wholesale.multiply(BigDecimal.valueOf(1.3))
                .setScale(2, RoundingMode.HALF_UP));
        product.setCategories(categories);
        product.setDescription("Синтетичний товар, профіль попиту: " + profile.name());
        return product;
    }

    /**
     * Replays monthly demand as individual orders. Stock is replenished in batches
     * before an order whenever it is insufficient, so every order is fulfilled and
     * shipments equal the generated demand.
     */
    private class Simulation {
        private final Product product;
        private final Warehouse warehouse;
        private final InventoryActionType shipment;
        private final InventoryActionType replenishment;

        Simulation(Product product, Warehouse warehouse,
                   InventoryActionType shipment, InventoryActionType replenishment) {
            this.product = product;
            this.warehouse = warehouse;
            this.shipment = shipment;
            this.replenishment = replenishment;
        }

        long run(long[] demand, YearMonth start, Random random, long[] counters) {
            long batch = Math.max(5, Math.round(Arrays.stream(demand).average().orElse(0) * 2));
            long stock = 0;
            for (int m = 0; m < demand.length; m++) {
                if (demand[m] == 0) {
                    continue;
                }
                int orders = (int) Math.min(demand[m], 1 + random.nextInt(MAX_ORDERS_PER_MONTH));
                long[] quantities = split(demand[m], orders, random);
                int[] days = random.ints(orders, 1, LAST_ORDER_DAY + 1).sorted().toArray();
                YearMonth month = start.plusMonths(m);
                for (int j = 0; j < orders; j++) {
                    LocalDateTime time = month.atDay(days[j]).atTime(
                            FIRST_WORK_HOUR + 1 + random.nextInt(WORK_HOURS - 1),
                            random.nextInt(60));
                    if (stock < quantities[j]) {
                        long quantity = quantities[j] - stock + batch;
                        save(replenishment, quantity, time.minusHours(1));
                        stock += quantity;
                        counters[1]++;
                    }
                    save(shipment, quantities[j], time);
                    stock -= quantities[j];
                    counters[0]++;
                }
            }
            return stock;
        }

        private long[] split(long total, int parts, Random random) {
            long[] result = new long[parts];
            Arrays.fill(result, 1);
            for (long left = total - parts; left > 0; left--) {
                result[random.nextInt(parts)]++;
            }
            return result;
        }

        private void save(InventoryActionType type, long quantity, LocalDateTime time) {
            InventoryAction action = new InventoryAction();
            action.setProduct(product);
            action.setWarehouse(warehouse);
            action.setInventoryActionType(type);
            action.setQuantity(quantity);
            action.setCreatedAt(time);
            action.setWholesalePrice(product.getWholesalePrice());
            action.setRetailPrice(product.getRetailPrice());
            inventoryActionRepositoryService.save(action);
        }
    }
}
