package com.project.warehouse.seeder;

import com.project.warehouse.catalog.supplier.domain.Supplier;
import com.project.warehouse.documents.application.WarehouseDocumentService;
import com.project.warehouse.inventory.application.InventoryCountService;
import com.project.warehouse.inventory.dto.CountInventoryItemRequest;
import com.project.warehouse.identity.application.RoleService;
import com.project.warehouse.orders.customer.application.CustomerOrderService;
import com.project.warehouse.orders.customer.dto.CreateCustomerOrderItemRequest;
import com.project.warehouse.orders.customer.dto.CreateCustomerOrderRequest;
import com.project.warehouse.orders.purchase.application.PurchaseOrderService;
import com.project.warehouse.returns.application.CustomerReturnService;
import com.project.warehouse.returns.dto.CreateCustomerReturnRequest;
import com.project.warehouse.inventory.dto.CreateInventoryCountRequest;
import com.project.warehouse.orders.purchase.dto.CreatePurchaseOrderItemRequest;
import com.project.warehouse.orders.purchase.dto.CreatePurchaseOrderRequest;
import com.project.warehouse.documents.dto.CreateWarehouseDocumentItemRequest;
import com.project.warehouse.documents.dto.CreateWarehouseDocumentRequest;
import com.project.warehouse.orders.customer.dto.CustomerOrderResponse;
import com.project.warehouse.inventory.dto.InventoryCountResponse;
import com.project.warehouse.orders.purchase.dto.PurchaseOrderResponse;
import com.project.warehouse.orders.purchase.dto.ReceivePurchaseOrderItemRequest;
import com.project.warehouse.stock.domain.BatchStatus;
import com.project.warehouse.catalog.category.domain.Category;
import com.project.warehouse.returns.domain.CustomerReturnQuality;
import com.project.warehouse.catalog.product.domain.Product;
import com.project.warehouse.identity.domain.PredefinedRole;
import com.project.warehouse.identity.domain.Role;
import com.project.warehouse.stock.domain.StockEntry;
import com.project.warehouse.catalog.product.domain.UnitType;
import com.project.warehouse.identity.domain.User;
import com.project.warehouse.documents.domain.WarehouseDocumentType;
import com.project.warehouse.location.domain.WarehouseLocation;
import com.project.warehouse.location.domain.WarehouseLocationType;
import com.project.warehouse.catalog.category.infrastructure.CategoryRepository;
import com.project.warehouse.orders.customer.infrastructure.CustomerOrderRepository;
import com.project.warehouse.returns.infrastructure.CustomerReturnRepository;
import com.project.warehouse.inventory.infrastructure.InventoryCountRepository;
import com.project.warehouse.catalog.product.infrastructure.ProductRepository;
import com.project.warehouse.orders.purchase.infrastructure.PurchaseOrderRepository;
import com.project.warehouse.identity.infrastructure.RoleRepository;
import com.project.warehouse.stock.infrastructure.StockEntryRepository;
import com.project.warehouse.catalog.supplier.infrastructure.SupplierRepository;
import com.project.warehouse.identity.infrastructure.UserRepository;
import com.project.warehouse.documents.infrastructure.WarehouseDocumentRepository;
import com.project.warehouse.location.infrastructure.WarehouseLocationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class WarehouseSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(WarehouseSeeder.class);

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final StockEntryRepository stockEntryRepository;
    private final SupplierRepository supplierRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final CustomerOrderRepository customerOrderRepository;
    private final CustomerReturnRepository customerReturnRepository;
    private final InventoryCountRepository inventoryCountRepository;
    private final WarehouseDocumentRepository warehouseDocumentRepository;
    private final WarehouseLocationRepository locationRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PurchaseOrderService purchaseOrderService;
    private final CustomerOrderService customerOrderService;
    private final CustomerReturnService customerReturnService;
    private final InventoryCountService inventoryCountService;
    private final WarehouseDocumentService warehouseDocumentService;

    @Value("${warehouse.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${warehouse.seed.admin.username:}")
    private String adminUsername;

    @Value("${warehouse.seed.admin.password:}")
    private String adminPassword;

    @Value("${warehouse.seed.worker.username:}")
    private String workerUsername;

    @Value("${warehouse.seed.worker.password:}")
    private String workerPassword;

    @Value("${warehouse.seed.specialist.username:}")
    private String specialistUsername;

    @Value("${warehouse.seed.specialist.password:}")
    private String specialistPassword;

    @Value("${warehouse.seed.client.username:}")
    private String clientUsername;

    @Value("${warehouse.seed.client.password:}")
    private String clientPassword;

    public WarehouseSeeder(CategoryRepository categoryRepository,
                           ProductRepository productRepository,
                           StockEntryRepository stockEntryRepository,
                           SupplierRepository supplierRepository,
                           PurchaseOrderRepository purchaseOrderRepository,
                           CustomerOrderRepository customerOrderRepository,
                           CustomerReturnRepository customerReturnRepository,
                           InventoryCountRepository inventoryCountRepository,
                           WarehouseDocumentRepository warehouseDocumentRepository,
                           WarehouseLocationRepository locationRepository,
                           RoleRepository roleRepository,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           PurchaseOrderService purchaseOrderService,
                           CustomerOrderService customerOrderService,
                           CustomerReturnService customerReturnService,
                           InventoryCountService inventoryCountService,
                           WarehouseDocumentService warehouseDocumentService) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.stockEntryRepository = stockEntryRepository;
        this.supplierRepository = supplierRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.customerOrderRepository = customerOrderRepository;
        this.customerReturnRepository = customerReturnRepository;
        this.inventoryCountRepository = inventoryCountRepository;
        this.warehouseDocumentRepository = warehouseDocumentRepository;
        this.locationRepository = locationRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.purchaseOrderService = purchaseOrderService;
        this.customerOrderService = customerOrderService;
        this.customerReturnService = customerReturnService;
        this.inventoryCountService = inventoryCountService;
        this.warehouseDocumentService = warehouseDocumentService;
    }

    @Override
    public void run(String... args) {
        if (!seedEnabled) {
            log.info("WarehouseSeeder disabled (warehouse.seed.enabled=false)");
            return;
        }

        Category nabial = ensureCategory("NAB", "Nabial");
        Category mieso = ensureCategory("MIE", "Mieso");

        ensureProduct("5900000000001", "Mleko 2% 1L", nabial, UnitType.L, 20, 20, 10);
        ensureProduct("5900000000002", "Ser Gouda", nabial, UnitType.KG, 8, 30, 20);
        ensureProduct("5900000000003", "Jogurt naturalny 400g", nabial, UnitType.SZT, 30, 12, 12);
        ensureProduct("5900000000004", "Twarog poltlusty 250g", nabial, UnitType.SZT, 20, 14, 10);
        ensureProduct("5900000000005", "Maslo extra 200g", nabial, UnitType.SZT, 25, 12, 8);
        ensureProduct("5900000000011", "Kefir naturalny 500ml", nabial, UnitType.SZT, 18, 12, 12);
        ensureProduct("5900000000012", "Smietana 18% 400g", nabial, UnitType.SZT, 16, 12, 12);
        ensureProduct("5900000000013", "Mozzarella 125g", nabial, UnitType.SZT, 15, 10, 10);

        ensureProduct("5900000000006", "Wolowina rostbef", mieso, UnitType.KG, 10, 50, 50);
        ensureProduct("5900000000007", "Kurczak filet", mieso, UnitType.KG, 15, 40, 40);
        ensureProduct("5900000000008", "Wieprzowina schab", mieso, UnitType.KG, 12, 45, 40);
        ensureProduct("5900000000009", "Indyk filet", mieso, UnitType.KG, 10, 40, 40);
        ensureProduct("5900000000010", "Kielbasa slaska", mieso, UnitType.KG, 14, 35, 20);
        ensureProduct("5900000000014", "Boczek wedzony", mieso, UnitType.KG, 8, 50, 50);
        ensureProduct("5900000000015", "Mieso mielone wolowe", mieso, UnitType.KG, 12, 35, 30);
        ensureProduct("5900000000016", "Szynka wieprzowa", mieso, UnitType.KG, 10, 45, 40);

        seedLocations();
        assignSeedProductsToSingleColdLocations();
        seedDeliveries();
        seedDemoProcesses();

        migrateViewerRoleToClient();
        Map<String, Role> roles = ensurePredefinedRoles();
        Role adminRole = roles.get(PredefinedRole.ADMIN.name());
        ensureAdminUser(adminRole);
        ensureSeedUser(workerUsername, workerPassword, roles.get(PredefinedRole.WAREHOUSE_WORKER.name()), "worker");
        ensureSeedUser(specialistUsername, specialistPassword, roles.get(PredefinedRole.WAREHOUSE_SPECIALIST.name()), "specialist");
        ensureSeedUser(clientUsername, clientPassword, roles.get(PredefinedRole.CLIENT.name()), "client");

        log.info("WarehouseSeeder completed.");
    }

    private Category ensureCategory(String code, String name) {
        return categoryRepository.findByCode(code)
                .orElseGet(() -> {
                    Category category = new Category();
                    category.setCode(code);
                    category.setName(name);
                    return categoryRepository.save(category);
                });
    }

    private void ensureProduct(String barcode,
                               String name,
                               Category category,
                               UnitType unit,
                               int minStockLevel,
                               int itemWidthCm,
                               int itemLengthCm) {
        Product existing = productRepository.findByBarcode(barcode).orElse(null);
        if (existing != null) {
            boolean changed = false;
            if (existing.getItemWidthCm() == null) {
                existing.setItemWidthCm(itemWidthCm);
                changed = true;
            }
            if (existing.getItemLengthCm() == null) {
                existing.setItemLengthCm(itemLengthCm);
                changed = true;
            }
            if (changed) {
                productRepository.save(existing);
            }
            return;
        }

        Product product = new Product();
        product.setBarcode(barcode);
        product.setName(name);
        product.setCategory(category);
        product.setUnit(unit);
        product.setMinStockLevel(minStockLevel);
        product.setItemWidthCm(itemWidthCm);
        product.setItemLengthCm(itemLengthCm);
        product.setActive(true);
        productRepository.save(product);
    }

    private void seedLocations() {
        ensureLocation("REC-01", "Rampa przyjec", "RECEIVING", WarehouseLocationType.RECEIVING, "REC", "01", null, null, 500, null, null, false);
        ensureLocation("PICK-NAB-01", "Kompletacja nabial", "COLD", WarehouseLocationType.PICKING, "A", "01", "01", "01", 300, 1000, 100, false);
        ensureLocation("PICK-MIE-01", "Kompletacja mieso", "COLD", WarehouseLocationType.PICKING, "B", "01", "01", "01", 250, 1000, 100, false);
        ensureLocation("BULK-NAB-01", "Zapas nabial", "COLD", WarehouseLocationType.BULK, "A", "02", "01", "01", 800, 1000, 100, false);
        ensureLocation("QUAR-01", "Kwarantanna jakosci", "QUALITY", WarehouseLocationType.QUARANTINE, "Q", "01", null, null, 200, null, null, false);

        for (int rackNo = 1; rackNo <= 10; rackNo++) {
            for (int shelfNo = 1; shelfNo <= 5; shelfNo++) {
                String rack = "R" + String.format("%02d", rackNo);
                String shelf = "S" + String.format("%02d", shelfNo);
                ensureLocation(
                        "BULK-" + rack + "-" + shelf,
                        "Regal " + rack + " polka " + shelf,
                        "STORAGE",
                        WarehouseLocationType.BULK,
                        "A01",
                        rack,
                        shelf,
                        null,
                        null,
                        1000,
                        100,
                        false
                );
            }
        }

        for (int rackNo = 1; rackNo <= 10; rackNo++) {
            for (int shelfNo = 1; shelfNo <= 5; shelfNo++) {
                String rack = "R" + String.format("%02d", rackNo);
                String shelf = "S" + String.format("%02d", shelfNo);
                boolean singleCold = rackNo <= 4;
                ensureLocation(
                        "SINGLE-" + rack + "-" + shelf,
                        (singleCold ? "Single Cold" : "Single") + " regal " + rack + " polka " + shelf,
                        singleCold ? "SINGLE_COLD" : "SINGLE",
                        WarehouseLocationType.SINGLE,
                        "S01",
                        rack,
                        shelf,
                        null,
                        null,
                        1000,
                        100,
                        false
                );
            }
        }
    }

    private void assignSeedProductsToSingleColdLocations() {
        List<String> barcodes = List.of(
                "5900000000001",
                "5900000000002",
                "5900000000003",
                "5900000000004",
                "5900000000005",
                "5900000000011",
                "5900000000012",
                "5900000000013",
                "5900000000006",
                "5900000000007",
                "5900000000008",
                "5900000000009",
                "5900000000010",
                "5900000000014",
                "5900000000015",
                "5900000000016"
        );

        for (int index = 0; index < barcodes.size(); index++) {
            Product product = productRepository.findByBarcode(barcodes.get(index)).orElse(null);
            if (product == null) {
                continue;
            }

            int rackNo = (index / 5) + 1;
            int shelfNo = (index % 5) + 1;
            String locationCode = "SINGLE-R" + String.format("%02d", rackNo) + "-S" + String.format("%02d", shelfNo);
            WarehouseLocation location = locationRepository.findByCodeIgnoreCase(locationCode).orElse(null);
            if (location == null) {
                log.warn("Skipping default location assignment. Location not found: {}", locationCode);
                continue;
            }

            Long currentLocationId = product.getDefaultLocation() == null ? null : product.getDefaultLocation().getId();
            if (!Objects.equals(currentLocationId, location.getId())) {
                product.setDefaultLocation(location);
                productRepository.save(product);
            }
        }
    }

    private WarehouseLocation ensureLocation(String code,
                                             String name,
                                             String zone,
                                             WarehouseLocationType type,
                                             String aisle,
                                             String rack,
                                             String shelf,
                                             String bin,
                                             int capacityQuantity,
                                             boolean blocked) {
        return ensureLocation(code, name, zone, type, aisle, rack, shelf, bin, capacityQuantity, null, null, blocked);
    }

    private WarehouseLocation ensureLocation(String code,
                                             String name,
                                             String zone,
                                             WarehouseLocationType type,
                                             String aisle,
                                             String rack,
                                             String shelf,
                                             String bin,
                                             Integer capacityQuantity,
                                             Integer widthCm,
                                             Integer lengthCm,
                                             boolean blocked) {
        return locationRepository.findByCodeIgnoreCase(code)
                .map(location -> {
                    boolean changed = false;
                    if (!Objects.equals(location.getName(), name)) {
                        location.setName(name);
                        changed = true;
                    }
                    if (!Objects.equals(location.getZone(), zone)) {
                        location.setZone(zone);
                        changed = true;
                    }
                    if (!Objects.equals(location.getType(), type)) {
                        location.setType(type);
                        changed = true;
                    }
                    if (!Objects.equals(location.getAisle(), aisle)) {
                        location.setAisle(aisle);
                        changed = true;
                    }
                    if (!Objects.equals(location.getRack(), rack)) {
                        location.setRack(rack);
                        changed = true;
                    }
                    if (!Objects.equals(location.getShelf(), shelf)) {
                        location.setShelf(shelf);
                        changed = true;
                    }
                    if (!Objects.equals(location.getBin(), bin)) {
                        location.setBin(bin);
                        changed = true;
                    }
                    if (!Objects.equals(location.getCapacityQuantity(), capacityQuantity)) {
                        location.setCapacityQuantity(capacityQuantity);
                        changed = true;
                    }
                    if (location.getWidthCm() == null && widthCm != null) {
                        location.setWidthCm(widthCm);
                        changed = true;
                    }
                    if (location.getLengthCm() == null && lengthCm != null) {
                        location.setLengthCm(lengthCm);
                        changed = true;
                    }
                    if (!Objects.equals(location.getBlocked(), blocked)) {
                        location.setBlocked(blocked);
                        changed = true;
                    }
                    return changed ? locationRepository.save(location) : location;
                })
                .orElseGet(() -> {
                    WarehouseLocation location = new WarehouseLocation();
                    location.setCode(code);
                    location.setName(name);
                    location.setZone(zone);
                    location.setType(type);
                    location.setAisle(aisle);
                    location.setRack(rack);
                    location.setShelf(shelf);
                    location.setBin(bin);
                    location.setCapacityQuantity(capacityQuantity);
                    location.setWidthCm(widthCm);
                    location.setLengthCm(lengthCm);
                    location.setActive(true);
                    location.setBlocked(blocked);
                    return locationRepository.save(location);
                });
    }

    private void seedDeliveries() {
        LocalDate today = LocalDate.now();

        ensureDelivery("5900000000001", "B-MLE-001", 120, today.plusDays(14), today.minusDays(2), "Mlekovita", "4.00", "PICK-NAB-01");
        ensureDelivery("5900000000002", "B-SER-001", 45, today.plusDays(30), today.minusDays(3), "SerPol", "20.00", "PICK-NAB-01");
        ensureDelivery("5900000000003", "B-JOG-001", 90, today.plusDays(10), today.minusDays(1), "Mleczna Farma", "2.20", "PICK-NAB-01");
        ensureDelivery("5900000000004", "B-TWA-001", 70, today.plusDays(13), today.minusDays(2), "Mleczna Farma", "3.10", "PICK-NAB-01");
        ensureDelivery("5900000000005", "B-MAS-001", 55, today.plusDays(25), today.minusDays(2), "Mlekovita", "6.50", "PICK-NAB-01");
        ensureDelivery("5900000000007", "B-KUR-001", 80, today.plusDays(7), today.minusDays(1), "Drobiarz", "14.00", "PICK-MIE-01");
        ensureDelivery("5900000000006", "B-WOL-CRIT-001", 18, today.minusDays(1), today.minusDays(4), "Rzeznia Premium", "32.00", "QUAR-01");
        ensureDelivery("5900000000008", "B-SCH-001", 50, today.plusDays(8), today.minusDays(1), "Masarnia Pol", "22.00", "PICK-MIE-01");
        ensureDelivery("5900000000009", "B-IND-001", 65, today.plusDays(11), today.minusDays(1), "Drobiarz", "16.00", "PICK-MIE-01");
        ensureDelivery("5900000000010", "B-KIE-001", 40, today.plusDays(18), today.minusDays(1), "Masarnia Pol", "18.00", "PICK-MIE-01");
        ensureDelivery("5900000000011", "B-KEF-001", 75, today.plusDays(12), today.minusDays(1), "Mleczna Farma", "2.80", "PICK-NAB-01");
        ensureDelivery("5900000000012", "B-SMI-001", 60, today.plusDays(9), today.minusDays(2), "Mleczna Farma", "5.00", "PICK-NAB-01");
        ensureDelivery("5900000000013", "B-MOZ-001", 48, today.plusDays(16), today.minusDays(1), "SerPol", "4.60", "PICK-NAB-01");
        ensureDelivery("5900000000014", "B-BOC-001", 35, today.plusDays(20), today.minusDays(1), "Masarnia Pol", "24.00", "PICK-MIE-01");
        ensureDelivery("5900000000015", "B-MIE-001", 42, today.plusDays(5), today.minusDays(1), "Rzeznia Premium", "21.00", "PICK-MIE-01");
        ensureDelivery("5900000000016", "B-SZY-001", 38, today.plusDays(15), today.minusDays(1), "Masarnia Pol", "19.00", "PICK-MIE-01");
    }

    private void ensureDelivery(String barcode,
                                String batchNo,
                                int quantity,
                                LocalDate expiryDate,
                                LocalDate receivedDate,
                                String supplier,
                                String purchasePrice,
                                String locationCode) {
        Product product = productRepository.findByBarcode(barcode).orElse(null);
        if (product == null) {
            log.warn("Skipping delivery seed. Product not found for barcode={}", barcode);
            return;
        }

        StockEntry existing = stockEntryRepository.findByProductIdAndBatchNo(product.getId(), batchNo).orElse(null);
        if (existing != null) {
            WarehouseLocation targetLocation = resolveSeedDeliveryLocation(product, locationCode);
            Long currentLocationId = existing.getLocation() == null ? null : existing.getLocation().getId();
            Long targetLocationId = targetLocation == null ? null : targetLocation.getId();
            if (!Objects.equals(currentLocationId, targetLocationId)) {
                existing.setLocation(targetLocation);
                stockEntryRepository.save(existing);
            }
            return;
        }

        StockEntry entry = new StockEntry();
        entry.setProduct(product);
        entry.setBatchNo(batchNo);
        entry.setQuantityInitial(quantity);
        entry.setQuantityCurrent(quantity);
        entry.setQuantityReserved(0);
        entry.setStatus(BatchStatus.ACTIVE);
        entry.setExpiryDate(expiryDate);
        entry.setReceivedDate(receivedDate);
        entry.setSupplier(supplier);
        entry.setLocation(resolveSeedDeliveryLocation(product, locationCode));
        entry.setPurchasePrice(new BigDecimal(purchasePrice));
        stockEntryRepository.save(entry);
    }

    private WarehouseLocation resolveSeedDeliveryLocation(Product product, String fallbackLocationCode) {
        if (product.getDefaultLocation() != null) {
            return product.getDefaultLocation();
        }
        return locationRepository.findByCodeIgnoreCase(fallbackLocationCode).orElse(null);
    }

    private void seedDemoProcesses() {
        try {
            seedPurchaseOrderExample();
            seedCustomerOrderExample();
            seedCustomerReturnExample();
            seedInventoryCountExample();
            seedWarehouseDocumentExample();
        } catch (RuntimeException ex) {
            log.warn("Demo process seeding skipped/partial: {}", ex.getMessage());
        }
    }

    private void seedPurchaseOrderExample() {
        if (purchaseOrderRepository.count() > 0) {
            return;
        }

        Product indyk = productByBarcode("5900000000009");
        Product jogurt = productByBarcode("5900000000003");
        var supplier = ensureSupplier("Drobiarz", "5210000001", "zamowienia@drobiarz.example", "+48 500 100 200");

        PurchaseOrderResponse order = purchaseOrderService.create(new CreatePurchaseOrderRequest(
                supplier.getId(),
                LocalDate.now().plusDays(4),
                List.of(
                        new CreatePurchaseOrderItemRequest(indyk.getId(), 40, new BigDecimal("15.50")),
                        new CreatePurchaseOrderItemRequest(jogurt.getId(), 120, new BigDecimal("2.10"))
                )
        ));

        purchaseOrderService.markOrdered(order.id());
        purchaseOrderService.receiveItem(order.id(), order.items().get(0).id(), new ReceivePurchaseOrderItemRequest(
                15,
                "PO-IND-PART-001",
                LocalDate.now().plusDays(12),
                LocalDate.now(),
                new BigDecimal("15.50")
        ));
    }

    private void seedCustomerOrderExample() {
        if (customerOrderRepository.count() > 0) {
            return;
        }

        Product mleko = productByBarcode("5900000000001");
        Product ser = productByBarcode("5900000000002");
        CustomerOrderResponse order = customerOrderService.create(new CreateCustomerOrderRequest(
                "Sklep Demo Centrum",
                List.of(
                        new CreateCustomerOrderItemRequest(mleko.getId(), 8),
                        new CreateCustomerOrderItemRequest(ser.getId(), 3)
                )
        ));
        log.info("Seeded customer order {} with automatic pick tasks", order.orderNo());
    }

    private void seedCustomerReturnExample() {
        if (customerReturnRepository.count() > 0) {
            return;
        }

        Product ser = productByBarcode("5900000000002");
        customerReturnService.create(new CreateCustomerReturnRequest(
                null,
                ser.getId(),
                null,
                2,
                CustomerReturnQuality.DAMAGED,
                "RET-SER-DMG-001",
                LocalDate.now().plusDays(21),
                new BigDecimal("20.00"),
                "Uszkodzone opakowanie po dostawie do klienta"
        ));
    }

    private void seedInventoryCountExample() {
        if (inventoryCountRepository.count() > 0) {
            return;
        }

        List<Long> entryIds = stockEntryRepository.findAllByOrderByExpiryDateAscReceivedDateAscIdAsc().stream()
                .filter(entry -> entry.getQuantityCurrent() != null && entry.getQuantityCurrent() > 0)
                .limit(2)
                .map(StockEntry::getId)
                .toList();
        if (entryIds.isEmpty()) {
            return;
        }

        InventoryCountResponse count = inventoryCountService.create(new CreateInventoryCountRequest(entryIds));
        if (!count.items().isEmpty()) {
            var first = count.items().get(0);
            inventoryCountService.countItem(count.id(), first.id(), new CountInventoryItemRequest(first.systemQuantity()));
        }
    }

    private void seedWarehouseDocumentExample() {
        if (warehouseDocumentRepository.count() > 0) {
            return;
        }

        Product maslo = productByBarcode("5900000000005");
        WarehouseLocation target = locationRepository.findByCodeIgnoreCase("PICK-NAB-01").orElse(null);
        warehouseDocumentService.create(new CreateWarehouseDocumentRequest(
                WarehouseDocumentType.PZ,
                "Mlekovita",
                null,
                target == null ? null : target.getId(),
                "Demo PZ - przyjecie zewnetrzne oczekujace na zatwierdzenie",
                List.of(new CreateWarehouseDocumentItemRequest(
                        maslo.getId(),
                        maslo.getBarcode(),
                        null,
                        "PZ-MAS-DEMO-001",
                        24,
                        LocalDate.now().plusDays(28),
                        new BigDecimal("6.40"),
                        null,
                        target == null ? null : target.getId()
                ))
        ));
    }

    private Product productByBarcode(String barcode) {
        return productRepository.findByBarcode(barcode)
                .orElseThrow(() -> new IllegalStateException("Seed product not found for barcode=" + barcode));
    }

    private Supplier ensureSupplier(String name, String taxId, String email, String phone) {
        return supplierRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> {
                    Supplier supplier = new Supplier();
                    supplier.setName(name);
                    supplier.setTaxId(taxId);
                    supplier.setEmail(email);
                    supplier.setPhone(phone);
                    supplier.setActive(true);
                    return supplierRepository.save(supplier);
                });
    }

    private Map<String, Role> ensurePredefinedRoles() {
        return PredefinedRole.names().stream()
                .map(this::ensureRole)
                .collect(Collectors.toMap(Role::getName, Function.identity()));
    }

    private void migrateViewerRoleToClient() {
        boolean clientExists = roleRepository.existsByName(PredefinedRole.CLIENT.name());
        if (clientExists) {
            return;
        }

        roleRepository.findByName("VIEWER").ifPresent(role -> {
            role.setName(PredefinedRole.CLIENT.name());
            roleRepository.save(role);
            log.info("Migrated role VIEWER to CLIENT");
        });
    }

    private Role ensureRole(String roleName) {
        String normalized = RoleService.normalizeRoleName(roleName);
        return roleRepository.findByName(normalized)
                .orElseGet(() -> roleRepository.save(new Role(normalized)));
    }

    private void ensureSeedUser(String username, String password, Role role, String label) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            log.warn("{} user seeding skipped: set warehouse.seed.{}.username and warehouse.seed.{}.password", label, label, label);
            return;
        }

        if (role == null) {
            log.warn("{} user seeding skipped: role not found", label);
            return;
        }

        String normalizedUsername = username.trim();
        if (userRepository.existsByUsername(normalizedUsername)) {
            return;
        }

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setPassword(passwordEncoder.encode(password));
        user.setEnabled(true);
        user.setRoles(Set.of(role));
        userRepository.save(user);
    }

    private void ensureAdminUser(Role adminRole) {
        if (adminUsername == null || adminUsername.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.warn("Admin user seeding skipped: set warehouse.seed.admin.username and warehouse.seed.admin.password");
            return;
        }

        String normalizedUsername = adminUsername.trim();
        if (userRepository.existsByUsername(normalizedUsername)) {
            return;
        }

        User admin = new User();
        admin.setUsername(normalizedUsername);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setEnabled(true);
        admin.setRoles(Set.of(adminRole));
        userRepository.save(admin);
    }
}
