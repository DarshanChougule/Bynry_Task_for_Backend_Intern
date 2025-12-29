@RestController
@RequestMapping("/api/companies")
public class LowStockAlertController {

    private final InventoryRepository inventoryRepository;
    private final SalesRepository salesRepository;

    public LowStockAlertController(
            InventoryRepository inventoryRepository,
            SalesRepository salesRepository) {
        this.inventoryRepository = inventoryRepository;
        this.salesRepository = salesRepository;
    }

    @GetMapping("/{companyId}/alerts/low-stock")
    public ResponseEntity<?> getLowStockAlerts(
            @PathVariable Long companyId) {

        LocalDate last30Days = LocalDate.now().minusDays(30);
        List<Inventory> inventories =
                inventoryRepository.findByCompany(companyId);

        List<Map<String, Object>> alerts = new ArrayList<>();

        for (Inventory inventory : inventories) {

            Product product = inventory.getProduct();

            Integer totalSales =
                    salesRepository.totalSalesLast30Days(
                            product.getId(), last30Days);

            // Skip products with no recent sales
            if (totalSales == null || totalSales == 0) {
                continue;
            }

            int threshold = product.getLowStockThreshold();
            int currentStock = inventory.getQuantity();

            if (currentStock >= threshold) {
                continue;
            }

            int avgDailySales = Math.max(1, totalSales / 30);
            int daysUntilStockout = currentStock / avgDailySales;

            Supplier supplier = product.getSupplier();
            Warehouse warehouse = inventory.getWarehouse();

            Map<String, Object> alert = new HashMap<>();
            alert.put("product_id", product.getId());
            alert.put("product_name", product.getName());
            alert.put("sku", product.getSku());
            alert.put("warehouse_id", warehouse.getId());
            alert.put("warehouse_name", warehouse.getName());
            alert.put("current_stock", currentStock);
            alert.put("threshold", threshold);
            alert.put("days_until_stockout", daysUntilStockout);

            Map<String, Object> supplierInfo = new HashMap<>();
            supplierInfo.put("id", supplier.getId());
            supplierInfo.put("name", supplier.getName());
            supplierInfo.put("contact_email", supplier.getContactEmail());

            alert.put("supplier", supplierInfo);

            alerts.add(alert);
        }
        Map<String, Object> response = new HashMap<>();
        response.put("alerts", alerts);
        response.put("total_alerts", alerts.size());
        return ResponseEntity.ok(response);
    }
}
