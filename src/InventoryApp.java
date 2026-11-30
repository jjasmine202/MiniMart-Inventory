import java.util.ArrayList;
import java.util.Scanner;

public class InventoryApp {
    private static final Scanner scanner = new Scanner(System.in);
    private static final Inventory inventory = new Inventory();
    private static final Cart cart = new Cart();

    public static void main(String[] args) {
        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Choose an option: ");
            switch (choice) {
                case 1:
                    inventory.displayAllProducts();
                    break;
                case 2:
                    addProduct();
                    break;
                case 3:
                    updateCommonFields();
                    break;
                case 4:
                    updateCategoryDetails();
                    break;
                case 5:
                    deleteProduct();
                    break;
                case 6:
                    changeStock(true);
                    break;
                case 7:
                    changeStock(false);
                    break;
                case 8:
                    searchByName();
                    break;
                case 9:
                    sortProducts();
                    break;
                case 10:
                    System.out.println(inventory.generateReport());
                    break;
                case 11:
                    inventory.displayTransactionHistory();
                    break;
                case 12:
                    addToCart();
                    break;
                case 13:
                    removeFromCart();
                    break;
                case 14:
                    System.out.println(cart);
                    break;
                case 15:
                    checkout();
                    break;
                case 0:
                    running = false;
                    break;
                default:
                    System.out.println("Invalid option.");
                    break;
            }
        }
        scanner.close();
        System.out.println("Thank you for using Mini Mart.");
    }

    private static void printMenu() {
        System.out.println("\n========== MINI MART INVENTORY ==========");
        System.out.println(" 1. View all products");
        System.out.println(" 2. Add product");
        System.out.println(" 3. Update product details");
        System.out.println(" 4. Update category details");
        System.out.println(" 5. Delete product");
        System.out.println(" 6. Stock in");
        System.out.println(" 7. Stock out");
        System.out.println(" 8. Search by name");
        System.out.println(" 9. Sort products");
        System.out.println("10. Generate inventory report");
        System.out.println("11. View transaction history");
        System.out.println("12. Add item to cart");
        System.out.println("13. Remove item from cart");
        System.out.println("14. View cart");
        System.out.println("15. Checkout");
        System.out.println(" 0. Exit");
        System.out.println("=========================================");
    }

    private static void addProduct() {
        String category = readLine("Category (Food/Beverage/Toiletry): ").trim();
        String id = readLine("Product ID: ").trim();
        String name = readLine("Name: ").trim();
        double price = readDouble("Unit price: ");
        int quantity = readInt("Starting quantity: ");
        int reorderLevel = readInt("Reorder level: ");

        try {
            Product product;
            if (category.equalsIgnoreCase("Food")) {
                product = new FoodItem(id, name, price, quantity, reorderLevel,
                        readLine("Expiry date (YYYY-MM-DD): ").trim());
            } else if (category.equalsIgnoreCase("Beverage")) {
                product = new BeverageItem(id, name, price, quantity, reorderLevel,
                        readInt("Volume in ml: "));
            } else if (category.equalsIgnoreCase("Toiletry")) {
                product = new ToiletryItem(id, name, price, quantity, reorderLevel,
                        readLine("Brand: ").trim());
            } else {
                System.out.println("Unknown category.");
                return;
            }

            if (inventory.addProduct(product)) {
                System.out.println("Product added successfully.");
            } else {
                System.out.println("Could not add product. The ID may already exist.");
            }
        } catch (IllegalArgumentException exception) {
            System.out.println(exception.getMessage());
        }
    }

    private static void updateCommonFields() {
        String id = readLine("Product ID: ").trim();
        String name = readLine("New name: ").trim();
        double price = readDouble("New unit price: ");
        int reorderLevel = readInt("New reorder level: ");
        System.out.println(inventory.updateProduct(id, name, price, reorderLevel)
                ? "Product updated successfully."
                : "Could not update product.");
    }

    private static void updateCategoryDetails() {
        String id = readLine("Product ID: ").trim();
        Product existing = inventory.findProductById(id);
        if (existing == null) {
            System.out.println("Product not found.");
            return;
        }

        try {
            Product updated;
            if (existing instanceof FoodItem) {
                updated = new FoodItem(existing.getId(), existing.getName(),
                        existing.getUnitPrice(), existing.getQuantity(),
                        existing.getReorderLevel(),
                        readLine("New expiry date (YYYY-MM-DD): ").trim());
            } else if (existing instanceof BeverageItem) {
                updated = new BeverageItem(existing.getId(), existing.getName(),
                        existing.getUnitPrice(), existing.getQuantity(),
                        existing.getReorderLevel(), readInt("New volume in ml: "));
            } else if (existing instanceof ToiletryItem) {
                updated = new ToiletryItem(existing.getId(), existing.getName(),
                        existing.getUnitPrice(), existing.getQuantity(),
                        existing.getReorderLevel(), readLine("New brand: ").trim());
            } else {
                System.out.println("Unsupported category.");
                return;
            }
            System.out.println(inventory.replaceProduct(id, updated)
                    ? "Category details updated successfully."
                    : "Could not update category details.");
        } catch (IllegalArgumentException exception) {
            System.out.println(exception.getMessage());
        }
    }

    private static void deleteProduct() {
        String id = readLine("Product ID: ").trim();
        System.out.println(inventory.deleteProduct(id)
                ? "Product deleted successfully."
                : "Product not found.");
    }

    private static void changeStock(boolean stockIn) {
        String id = readLine("Product ID: ").trim();
        int amount = readInt("Amount: ");
        boolean success = stockIn
                ? inventory.stockIn(id, amount)
                : inventory.stockOut(id, amount);
        System.out.println(success
                ? (stockIn ? "Stock added successfully." : "Stock removed successfully.")
                : "Could not change stock. Check the ID and available quantity.");
    }

    private static void searchByName() {
        String name = readLine("Name or partial name: ").trim();
        ArrayList<Product> matches = inventory.findProductsByName(name);
        if (matches.isEmpty()) {
            System.out.println("No matching products.");
            return;
        }
        for (Product product : matches) {
            printProduct(product);
        }
    }

    private static void sortProducts() {
        String field = readLine("Sort by (name/price/quantity): ").trim();
        String direction = readLine("Ascending or descending: ").trim();
        boolean ascending = direction.equalsIgnoreCase("ascending")
                || direction.equalsIgnoreCase("asc");
        if (!inventory.sortProducts(field, ascending)) {
            System.out.println("Invalid sort field.");
            return;
        }
        inventory.displayAllProducts();
    }

    private static void printProduct(Product product) {
        System.out.printf("%s | %s | %s | PHP %.2f | Stock: %d | %s%n",
                product.getId(), product.getName(), product.getCategory(),
                product.getUnitPrice(), product.getQuantity(),
                product.getCategoryDetails());
    }

    private static void addToCart() {
        String id = readLine("Product ID: ").trim();
        Product product = inventory.findProductById(id);
        if (product == null) {
            System.out.println("Product not found.");
            return;
        }
        int quantity = readInt("Quantity: ");
        try {
            cart.addItem(product, quantity);
            System.out.println("Item added to cart.");
        } catch (IllegalArgumentException exception) {
            System.out.println(exception.getMessage());
        }
    }

    private static void removeFromCart() {
        int lineNumber = readInt("Cart line number: ");
        int quantity = readInt("Quantity to remove: ");
        try {
            cart.removeItem(lineNumber, quantity);
            System.out.println("Item removed from cart.");
        } catch (IllegalArgumentException exception) {
            System.out.println(exception.getMessage());
        }
    }

    private static void checkout() {
        if (cart.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }

        double subtotal = cart.getSubtotal();
        String member = readLine("Loyalty member? (yes/no): ").trim();
        double discount = member.equalsIgnoreCase("yes") ? subtotal * 0.05 : 0;
        double cash = readDouble("Cash received: ");

        try {
            ReceiptWriter writer = new ReceiptWriter();
            String receiptPath = writer.printAndSave(cart, discount, cash);

            for (Cart.CartLine line : cart.getLines()) {
                inventory.processSale(line.getProduct().getId(), line.getQuantity());
            }
            cart.clear();
            if (receiptPath == null) {
                System.out.println("Checkout complete, but the receipt could not be saved.");
            } else {
                System.out.println("Receipt saved to: " + receiptPath);
            }
        } catch (IllegalArgumentException exception) {
            System.out.println(exception.getMessage());
        }
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        if (scanner.hasNextLine()) {
            return scanner.nextLine();
        }
        return "";
    }

    private static int readInt(String prompt) {
        while (true) {
            String input = readLine(prompt).trim();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException exception) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    private static double readDouble(String prompt) {
        while (true) {
            String input = readLine(prompt).trim();
            try {
                double value = Double.parseDouble(input);
                if (Double.isFinite(value)) {
                    return value;
                }
            } catch (NumberFormatException exception) {
                // Re-prompt below.
            }
            System.out.println("Please enter a valid number.");
        }
    }
}