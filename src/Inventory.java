import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles inventory operations for the Mini Mart.
 * Product categories are handled through Product's polymorphic methods.
 */
public class Inventory {
    private final ArrayList<Product> products;
    private final ArrayList<StockTransaction> transactions;

    public Inventory() {
        this(true);
    }

    /**
     * @param loadSamples true to start with sample products; false for an empty inventory
     */
    public Inventory(boolean loadSamples) {
        products = new ArrayList<>();
        transactions = new ArrayList<>();
        if (loadSamples) {
            loadSampleProducts();
        }
    }

    // ADD
    public boolean addProduct(Product product) {
        if (product == null || findProductById(product.getId()) != null) {
            return false;
        }
        products.add(product);
        recordTransaction("ADD", product.getId(), product.getQuantity());
        return true;
    }

    // FIND: exact ID
    public Product findProductById(String id) {
        if (id == null || id.trim().isEmpty()) return null;

        for (Product product : products) {
            if (product.getId().equalsIgnoreCase(id.trim())) {
                return product;
            }
        }
        return null;
    }

    // FIND: case-insensitive partial name
    public ArrayList<Product> findProductsByName(String name) {
        ArrayList<Product> results = new ArrayList<>();
        if (name == null || name.trim().isEmpty()) return results;

        String keyword = name.trim().toLowerCase();
        for (Product product : products) {
            if (product.getName().toLowerCase().contains(keyword)) {
                results.add(product);
            }
        }
        return results;
    }

    // UPDATE common fields
    public boolean updateProduct(String id, String newName,
                                 double newPrice, int newReorderLevel) {
        Product product = findProductById(id);
        if (product == null || newName == null || newName.trim().isEmpty()
                || newPrice <= 0 || newReorderLevel < 0) {
            return false;
        }

        try {
            product.setName(newName);
            product.setUnitPrice(newPrice);
            product.setReorderLevel(newReorderLevel);
        } catch (IllegalArgumentException exception) {
            return false;
        }

        recordTransaction("UPDATE", product.getId(), 0);
        return true;
    }

    /**
     * Replaces a record with a newly constructed instance of the same ID.
     * Use this when updating a category-specific field such as expiry date,
     * beverage volume, or toiletry brand. No instanceof/category checks needed.
     */
    public boolean replaceProduct(String id, Product updatedProduct) {
        if (id == null || updatedProduct == null
                || !id.equalsIgnoreCase(updatedProduct.getId())) {
            return false;
        }

        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getId().equalsIgnoreCase(id.trim())) {
                products.set(i, updatedProduct);
                recordTransaction("UPDATE", updatedProduct.getId(), 0);
                return true;
            }
        }
        return false;
    }

    // DELETE
    public boolean deleteProduct(String id) {
        Product product = findProductById(id);
        if (product == null) return false;

        products.remove(product); // ArrayList automatically closes the gap
        recordTransaction("DELETE", product.getId(), product.getQuantity());
        return true;
    }

    // STOCK IN
    public boolean stockIn(String id, int amount) {
        Product product = findProductById(id);
        if (product == null || amount < 1) return false;

        try {
            product.addStock(amount);
        } catch (IllegalArgumentException exception) {
            return false;
        }

        recordTransaction("STOCK_IN", product.getId(), amount);
        return true;
    }

    // STOCK OUT
    public boolean stockOut(String id, int amount) {
        Product product = findProductById(id);
        if (product == null || amount < 1 || amount > product.getQuantity()) {
            return false;
        }

        try {
            product.removeStock(amount);
        } catch (IllegalArgumentException exception) {
            return false;
        }

        recordTransaction("STOCK_OUT", product.getId(), amount);
        return true;
    }

    // CUSTOMER CHECKOUT: records sale separately from staff stock-out
    public boolean processSale(String id, int amount) {
        Product product = findProductById(id);
        if (product == null || amount < 1 || amount > product.getQuantity()) {
            return false;
        }

        product.removeStock(amount);
        recordTransaction("SALE", product.getId(), amount);
        return true;
    }

    // LOW STOCK
    public ArrayList<Product> getLowStockProducts() {
        ArrayList<Product> lowStock = new ArrayList<>();
        for (Product product : products) {
            if (product.isLowStock()) {
                lowStock.add(product);
            }
        }
        return lowStock;
    }

    public boolean isLowStock(String id) {
        Product product = findProductById(id);
        return product != null && product.isLowStock();
    }

    public void showLowStockWarning(String id) {
        Product product = findProductById(id);
        if (product != null && product.isLowStock()) {
            System.out.println("LOW STOCK WARNING: " + product.getName());
            System.out.println("Current stock: " + product.getQuantity());
            System.out.println("Reorder advice: " + product.getRestockAdvice());
        }
    }

    // SORT: field = name, price, quantity
    public boolean sortProducts(String field, boolean ascending) {
        if (field == null) return false;

        Comparator<Product> comparator;
        switch (field.trim().toLowerCase()) {
            case "name":
                comparator = Comparator.comparing(
                        product -> product.getName().toLowerCase());
                break;
            case "price":
                comparator = Comparator.comparingDouble(Product::getUnitPrice);
                break;
            case "quantity":
                comparator = Comparator.comparingInt(Product::getQuantity);
                break;
            default:
                return false;
        }

        if (!ascending) comparator = comparator.reversed();
        products.sort(comparator);
        return true;
    }

    // REPORT
    public int getTotalProducts() {
        return products.size();
    }

    public int getTotalUnits() {
        return getTotalUnitsRecursive(0);
    }

    /**
     * Recursive report helper: adds the quantity of each product.
     * Base case: the index has reached the end of the product list.
     */
    private int getTotalUnitsRecursive(int index) {
        if (index >= products.size()) return 0;
        return products.get(index).getQuantity()
                + getTotalUnitsRecursive(index + 1);
    }

    public double getTotalInventoryValue() {
        double total = 0;
        for (Product product : products) {
            total += product.getTotalValue();
        }
        return total;
    }

    public String generateReport() {
        StringBuilder report = new StringBuilder();
        report.append("\n========== MINI MART INVENTORY REPORT ==========\n");
        report.append("Total products: ").append(getTotalProducts()).append('\n');
        report.append("Total units: ").append(getTotalUnits()).append('\n');
        report.append(String.format("Total inventory value: PHP %.2f%n",
                getTotalInventoryValue()));

        // Uses the category method defined by each Product subclass.
        Map<String, int[]> categorySummary = new LinkedHashMap<>();
        Map<String, Double> categoryValues = new LinkedHashMap<>();

        for (Product product : products) {
            String category = product.getCategory();
            int[] counts = categorySummary.computeIfAbsent(
                    category, key -> new int[2]);
            counts[0]++;
            counts[1] += product.getQuantity();
            categoryValues.put(category,
                    categoryValues.getOrDefault(category, 0.0)
                            + product.getTotalValue());
        }

        report.append("\nCATEGORY SUMMARY\n");
        for (Map.Entry<String, int[]> entry : categorySummary.entrySet()) {
            String category = entry.getKey();
            int[] counts = entry.getValue();
            report.append(String.format(
                    "%-14s Products: %d | Units: %d | Value: PHP %.2f%n",
                    category, counts[0], counts[1], categoryValues.get(category)));
        }

        report.append("\nLOW-STOCK PRODUCTS\n");
        ArrayList<Product> lowStock = getLowStockProducts();
        if (lowStock.isEmpty()) {
            report.append("No low-stock products.\n");
        } else {
            for (Product product : lowStock) {
                report.append(String.format(
                        "%s - %s | Stock: %d | Reorder level: %d%n",
                        product.getId(), product.getName(),
                        product.getQuantity(), product.getReorderLevel()));
            }
        }
        report.append("================================================\n");
        return report.toString();
    }

    // TRANSACTION HISTORY
    private void recordTransaction(String type, String productId, int quantity) {
        transactions.add(new StockTransaction(
                type, productId, quantity, LocalDateTime.now()));
    }

    public List<StockTransaction> getTransactionHistory() {
        return Collections.unmodifiableList(transactions);
    }

    public void displayTransactionHistory() {
        if (transactions.isEmpty()) {
            System.out.println("No transactions recorded.");
            return;
        }

        System.out.println("\n================ TRANSACTION HISTORY ================");
        for (StockTransaction transaction : transactions) {
            System.out.println(transaction);
        }
        System.out.println("=====================================================");
    }

    // VIEW ALL
    public List<Product> getAllProducts() {
        return Collections.unmodifiableList(products);
    }

    public boolean isEmpty() {
        return products.isEmpty();
    }

    public void displayAllProducts() {
        if (products.isEmpty()) {
            System.out.println("No products available.");
            return;
        }

        System.out.printf("%-9s %-21s %-12s %10s %8s %8s  %s%n",
                "ID", "NAME", "CATEGORY", "PRICE", "STOCK", "REORDER", "DETAILS");
        System.out.println("-----------------------------------------------------------------------------------------------");

        for (Product product : products) {
            System.out.printf("%-9s %-21s %-12s %10.2f %8d %8d  %s%n",
                    product.getId(), product.getName(), product.getCategory(),
                    product.getUnitPrice(), product.getQuantity(),
                    product.getReorderLevel(), product.getCategoryDetails());
        }
    }

    // SAMPLE DATA: 8 products across the three required categories
    private void loadSampleProducts() {
        addProduct(new FoodItem("F001", "Magic Chips", 15.00, 30, 8, "2027-06-30"));
        addProduct(new FoodItem("F002", "Chocolate Bar", 25.00, 20, 5, "2027-08-15"));
        addProduct(new FoodItem("F003", "Instant Noodles", 18.00, 40, 10, "2027-04-20"));

        addProduct(new BeverageItem("B001", "Bottled Water", 20.00, 35, 10, 500));
        addProduct(new BeverageItem("B002", "Orange Juice", 35.00, 18, 6, 250));
        addProduct(new BeverageItem("B003", "Cola", 25.00, 24, 8, 330));

        addProduct(new ToiletryItem("T001", "Bath Soap", 32.00, 15, 5, "Fresh"));
        addProduct(new ToiletryItem("T002", "Shampoo Sachet", 8.00, 50, 12, "CleanCare"));
    }
}
