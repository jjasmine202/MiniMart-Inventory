import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;
public class InventoryApp {

    private static final String STAFF_PIN = "12345";
    private static final int MAX_PIN_TRIES = 3;

    private final Inventory inventory = new Inventory();
    private final Cart cart = new Cart();
    private final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        new InventoryApp().run();
    }

    //HOME MENU (customer side)
    private void run() {
        System.out.println("Welcome to Mini Mart!");
        boolean running = true;
        while(running) {
            showHomeMenu();
            int choice = readInt("Enter choice: ", 1, 9);
            switch(choice) {
                case 1: browseCategory("Food"); 
                    break;
                case 2: browseCategory("Beverage"); 
                    break;
                case 3: browseCategory("Toiletries"); 
                    break;
                case 4: searchItem(); 
                    break;
                case 5: viewCart(); 
                    break;
                case 6: removeItem(); 
                    break;
                case 7: checkout(); 
                    break;
                case 8: staffLogin(); 
                    break;
                case 9: running = !exitProgram(); 
                    break;
            }
        }
    }

    private void showHomeMenu() {
        System.out.println();
        System.out.println("===== MINI MART =====");
        System.out.println("1. Food");
        System.out.println("2. Beverage");
        System.out.println("3. Toiletries");
        System.out.println("4. Search Item");
        System.out.println("5. View Cart");
        System.out.println("6. Remove Item");
        System.out.println("7. Checkout");
        System.out.println("8. Staff Login");
        System.out.println("9. Exit");
    }

    private boolean exitProgram() {
        if(!cart.isEmpty()) {
            boolean exitAnyway = readYesNo(
                    "You still have items in your cart. Exit anyway? (Y/N): ");
            if(!exitAnyway) {
                return false; //back to the menu, cart is kept
            }
        }

        System.out.println("Thank you for shopping at Mini Mart!");
        return true;
    }

    //CUSTOMER: shopping
    private void browseCategory(String category) {
        List<Product> items = new ArrayList<>();
        for(Product product : inventory.getAllProducts()) {
            if(product.getCategory().equalsIgnoreCase(category)) {
                items.add(product);
            }
        }
        if(items.isEmpty()) {
            System.out.println("No items available.");
            return;
        }

        System.out.println();
        System.out.println("===== " + category + " =====");
        shopFromList(items);
    }

    private void searchItem() {
        String keyword = readRequiredText("Enter item name to search: ");
        List<Product> matches = inventory.findProductsByName(keyword);
        if(matches.isEmpty()) {
            System.out.println("No items found.");
            return;
        }

        System.out.println();
        System.out.println("===== Search Results =====");
        shopFromList(matches);
    }

    //shows Item, Name, Price (never the stock) and asks "Item Quantity"
    private void shopFromList(List<Product> items) {
        System.out.printf("%-6s %-22s %10s%n", "Item", "Name", "Price");
        for(int i = 0; i < items.size(); i++) {
            Product product = items.get(i);
            System.out.printf("%-6d %-22s %10.2f%n", i + 1, product.getName(), product.getUnitPrice());
        }

        System.out.println("0      Back");

        while (true) {
            int[] choice = readItemAndQuantity(
                    "Enter Item and Quantity (e.g. 1 3): ", items.size());
            if(choice == null) {
                return; // Back
            }
            Product product = items.get(choice[0] - 1);
            try {
                cart.addItem(product, choice[1]);
                System.out.println(product.getName() + " x" + choice[1]);
                return;
            } catch(IllegalArgumentException e) {
                System.out.println(e.getMessage()); //e.g. Out of stock, not enough stock, etc.
            }
        }
    }

    //CUSTOMER: cart
    private void viewCart() {
        if(cart.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }

        System.out.println();
        System.out.println(cart);
    }

    private void removeItem() {
        if(cart.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }

        System.out.println();
        System.out.println(cart);
        System.out.println("Enter 0 to go back.");
        while (true) {
            int[] choice = readItemAndQuantity(
                    "Enter Item and Quantity to remove (e.g. 2 1): ",
                    cart.getLines().size());
            if(choice == null) {
                return;
            }
            try {
                cart.removeItem(choice[0], choice[1]);
                System.out.println("Item removed from your cart.");
                return;
            } catch(IllegalArgumentException e) {
                System.out.println(e.getMessage()); //e.g. You only have 3 in your cart.
            }
        }
    }

    //CUSTOMER: checkout
    private void checkout() {
        if(cart.isEmpty()) {
            System.out.println("Your cart is empty.");
            return;
        }

        //stock may have changed since the items were added to the cart
        for(Cart.CartLine line : cart.getLines()) {
            if(line.getQuantity() > line.getProduct().getQuantity()) {
                System.out.println("Not enough stock for "
                        + line.getProduct().getName() + ".");
                return;
            }
        }

        System.out.println();
        System.out.println(cart);
        if(!readYesNo("Confirm purchase? (Y/N): ")) {
            System.out.println("Purchase cancelled. Your cart is kept.");
            return;
        }

        double subtotal = cart.getSubtotal();
        double discount = askLoyaltyDiscount(subtotal);
        double total = roundMoney(subtotal - discount);
        System.out.printf("Total to pay: %.2f%n", total);
        double cash = readCash(total);

        ReceiptWriter writer = new ReceiptWriter();
        String receiptPath;
        try {
            receiptPath = writer.printAndSave(cart, discount, cash);
        } catch(IllegalArgumentException e) {
            System.out.println(e.getMessage());
            return;
        }

        //the receipt is printed and saved first then the stock is deducted
        for(Cart.CartLine line : cart.getLines()) {
            inventory.processSale(line.getProduct().getId(), line.getQuantity());
        }

        cart.clear();

        if(receiptPath != null) {
            System.out.println("Receipt saved to: " + receiptPath);
        } else {
            System.out.println("Checkout complete, but the receipt could not be saved.");
        }
    }

    private double askLoyaltyDiscount(double subtotal) {
        while(true) {
            String id = readLine("Loyalty ID (press Enter to skip): ");
            if(id.isEmpty()) {
                return 0;
            }
            if(LoyaltyProgram.isValid(id)) {
                System.out.println("Loyalty ID accepted. 5% discount applied.");
                return LoyaltyProgram.discountFor(subtotal);
            } System.out.println("Loyalty ID not found.");
        }
    }

    private double readCash(double total) {
        while(true) {
            String text = readLine("Enter cash: ");
            if(!text.matches("\\d+(\\.\\d{1,2})?")) {
                System.out.println("Invalid input.");
                continue;
            }
            
            double cash = Double.parseDouble(text);
            if(Math.round(cash * 100) < Math.round(total * 100)) {
                System.out.println("Not enough cash. Try again.");
                continue;
            } return cash;
        }
    }

    //STAFF: login and menu
    private void staffLogin() {
        for(int attempt = 1; attempt <= MAX_PIN_TRIES; attempt++) {
            String pin = readLine("Enter staff PIN: ");
            if(pin.equals(STAFF_PIN)) {
                System.out.println("Login successful.");
                staffMenu();
                return;
            } System.out.println("Incorrect PIN.");
        } System.out.println("Too many failed attempts. Returning to the home menu.");
    }

    private void staffMenu() {
        boolean loggedIn = true;
        while(loggedIn) {
            showStaffMenu();
            int choice = readInt("Enter choice: ", 1, 12);
            switch(choice) {
                case 1: addProduct(); break;
                case 2: inventory.displayAllProducts(); break;
                case 3: searchProduct(); break;
                case 4: updateProduct(); break;
                case 5: deleteProduct(); break;
                case 6: changeStock(true); break;
                case 7: changeStock(false); break;
                case 8: showLowStock(); break;
                case 9: sortProducts(); break;
                case 10: showSummaryReport(); break;
                case 11: inventory.displayTransactionHistory(); break;
                case 12:
                    loggedIn = false;
                    System.out.println("Logged out.");
                    break;
            }
        }
    }

    private void showStaffMenu() {
        System.out.println();
        System.out.println("===== STAFF MENU =====");
        System.out.println("1. Add New Product");
        System.out.println("2. View All Products");
        System.out.println("3. Search Product");
        System.out.println("4. Update Product");
        System.out.println("5. Delete Product");
        System.out.println("6. Stock In");
        System.out.println("7. Stock Out");
        System.out.println("8. Low-Stock Alerts");
        System.out.println("9. Sort Products");
        System.out.println("10. Summary Report");
        System.out.println("11. Transaction History");
        System.out.println("12. Logout");
    }

    //STAFF: features
    private void addProduct() {
        System.out.println("1. Food   2. Beverage   3. Toiletries");
        int category = readInt("Choose category: ", 1, 3);

        String id;
        while(true) {
            id = readRequiredText("Product ID: ");
            if(inventory.findProductById(id) == null) {
                break;
            } System.out.println("Product ID already exists. Try again.");
        }

        String name = readRequiredText("Name: ");
        double price = readPositiveDouble("Unit price: ");
        int quantity = readInt("Starting quantity: ", 0, Integer.MAX_VALUE);
        int reorderLevel = readInt("Reorder level: ", 0, Integer.MAX_VALUE);

        Product product = createProduct(category, id, name, price, quantity, reorderLevel);
        if(inventory.addProduct(product)) {
            System.out.println("Product added successfully.");
        } else {
            System.out.println("Product could not be added.");
        }
    }

    //builds the object the staff chose then asks for its own extra field
    private Product createProduct(int category, String id, String name, double price, int quantity, int reorderLevel) {
        while(true) {
            try {
                switch(category) {
                    case 1:
                        return new FoodItem(id, name, price, quantity, reorderLevel, readRequiredText("Expiry date (YYYY-MM-DD): "));
                    case 2:
                        return new BeverageItem(id, name, price, quantity, reorderLevel, readInt("Volume in ml: ", 1, Integer.MAX_VALUE));
                    default:
                        return new ToiletryItem(id, name, price, quantity, reorderLevel, readRequiredText("Brand: "));
                }
            } catch(IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private void searchProduct() {
        if(inventory.isEmpty()) {
            System.out.println("No products available.");
            return;
        }

        System.out.println("1. Search by ID   2. Search by name");
        int mode = readInt("Choose: ", 1, 2);

        List<Product> results = new ArrayList<>();
        if(mode == 1) {
            Product found = inventory.findProductById(readRequiredText("Product ID: "));
            if(found != null) {
                results.add(found);
            }
        } else {
            results = inventory.findProductsByName(readRequiredText("Name (partial is okay): "));
        }
        if(results.isEmpty()) {
            System.out.println("No products found.");
        } else {
            printProductTable(results);
        }
    }

    private void updateProduct() {
        if(inventory.isEmpty()) {
            System.out.println("No products available.");
            return;
        }

        Product existing = inventory.findProductById(readRequiredText("Product ID: "));
        if(existing == null) {
            System.out.println("Product not found.");
            return;
        }

        System.out.println("Current record:");
        printProductTable(Collections.singletonList(existing));
        System.out.println("Press Enter to keep the current value.");

        String newName = readLine("New name [" + existing.getName() + "]: ");
        if(newName.isEmpty()) {
            newName = existing.getName();
        }
        
        double newPrice = readOptionalPrice(existing.getUnitPrice());
        int newReorder = readOptionalInt("New reorder level [" + existing.getReorderLevel() + "]: ", existing.getReorderLevel());

        //the product itself says what to ask for (polymorphism no instanceof dapat)
        String prompt = existing.getCategoryDetailPrompt().replaceAll(":\\s*$", "");
        System.out.println("Current details: " + existing.getCategoryDetails());
        Product withNewDetail = null;
        while(true) {
            String value = readLine(prompt + " (Enter to keep): ");
            if(value.isEmpty()) {
                break;
            }
            try {
                withNewDetail = existing.withCategoryDetail(value);
                break;
            } catch(IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }

        boolean commonChanged = !newName.equals(existing.getName()) || Double.compare(newPrice, existing.getUnitPrice()) != 0 || newReorder != existing.getReorderLevel();

        if(withNewDetail == null && !commonChanged) {
            System.out.println("No changes made.");
            return;
        }
        if(withNewDetail != null) {
            inventory.replaceProduct(existing.getId(), withNewDetail);
        }
        if(commonChanged) {
            inventory.updateProduct(existing.getId(), newName, newPrice, newReorder);
        }

        System.out.println("Updated record:");
        printProductTable(Collections.singletonList(
                inventory.findProductById(existing.getId())));
    }

    private void deleteProduct() {
        if(inventory.isEmpty()) {
            System.out.println("No products available.");
            return;
        }
        
        Product product = inventory.findProductById(readRequiredText("Product ID: "));
        if(product == null) {
            System.out.println("Product not found.");
            return;
        }

        printProductTable(Collections.singletonList(product));
        if(readYesNo("Delete " + product.getName() + "? (Y/N): ")) {
            inventory.deleteProduct(product.getId());
            System.out.println("Product deleted successfully.");
        } else {
            System.out.println("Delete cancelled.");
        }
    }

    private void changeStock(boolean stockIn) {
        if(inventory.isEmpty()) {
            System.out.println("No products available.");
            return;
        }
        
        Product product = inventory.findProductById(readRequiredText("Product ID: "));
        if(product == null) {
            System.out.println("Product not found.");
            return;
        } System.out.println(product.getName() + " - current stock: " + product.getQuantity());
        
        int amount = readInt("Amount: ", 1, Integer.MAX_VALUE);

        if(stockIn) {
            if(inventory.stockIn(product.getId(), amount)) {
                System.out.println("Stock added. New stock: " + product.getQuantity());
            } else {
                System.out.println("Could not add stock.");
            } return;
        }

        if(amount > product.getQuantity()) {
            System.out.println("Stock out refused. Only " + product.getQuantity() + " available.");
            return;
        }
        if(inventory.stockOut(product.getId(), amount)) {
            System.out.println("Stock removed. New stock: " + product.getQuantity());
            inventory.showLowStockWarning(product.getId()); // prints only if low
        } else {
            System.out.println("Could not remove stock.");
        }
    }

    private void showLowStock() {
        if(inventory.isEmpty()) {
            System.out.println("No products available.");
            return;
        }
        
        List<Product> lowStock = inventory.getLowStockProducts();
        if (lowStock.isEmpty()) {
            System.out.println("No low-stock products.");
            return;
        }
        printProductTable(lowStock);
        for(Product product : lowStock) {
            System.out.println(product.getName() + ": " + product.getRestockAdvice());
        }
    }

    private void sortProducts() {
        if(inventory.isEmpty()) {
            System.out.println("No products available.");
            return;
        } System.out.println("Sort by: 1. Name   2. Price   3. Quantity");
        
        int field = readInt("Choose: ", 1, 3);
        System.out.println("1. Ascending   2. Descending");
        int direction = readInt("Choose: ", 1, 2);

        String[] fields = {"name", "price", "quantity"};
        inventory.sortProducts(fields[field - 1], direction == 1);
        inventory.displayAllProducts();
    }

    private void showSummaryReport() {
        if(inventory.isEmpty()) {
            System.out.println("No products available.");
            return;
        } System.out.println(inventory.generateReport());
    }

    private void printProductTable(List<Product> products) {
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

    //INPUT HELPERS (each one repeats until the input is valid)
    //reads one line. blank is allowed here (update and the loyalty ID)
    private String readLine(String prompt) {
        System.out.print(prompt);
        if(!scanner.hasNextLine()) {           //input ended: stop safely instead of crashing
            System.out.println();
            System.out.println("Input ended. Goodbye!");
            System.exit(0);
        } return scanner.nextLine().trim();
    }

    private String readRequiredText(String prompt) {
        while(true) {
            String text = readLine(prompt);
            if (!text.isEmpty()) {
                return text;
            } System.out.println("Invalid input. Try again.");
        }
    }

    private int readInt(String prompt, int min, int max) {
        while(true) {
            String text = readLine(prompt);
            try {
                int value = Integer.parseInt(text);
                if(value >= min && value <= max) {
                    return value;
                }
            } catch(NumberFormatException e) {
                            //letters, blank, or a decimal: fall through to the message
            } System.out.println("Invalid input. Try again.");
        }
    }

    private double readPositiveDouble(String prompt) {
        while(true) {
            String text = readLine(prompt);
            if(text.matches("\\d+(\\.\\d+)?") && Double.parseDouble(text) > 0) {
                return Double.parseDouble(text);
            } System.out.println("Invalid input. Try again.");
        }
    }

    private double readOptionalPrice(double current) {
        while(true) {
            String text = readLine(String.format("New price [%.2f]: ", current));
            if(text.isEmpty()) {
                return current;
            }
            if(text.matches("\\d+(\\.\\d+)?") && Double.parseDouble(text) > 0) {
                return Double.parseDouble(text);
            } System.out.println("Invalid input. Try again.");
        }
    }

    private int readOptionalInt(String prompt, int current) {
        while(true) {
            String text = readLine(prompt);
            if(text.isEmpty()) {
                return current;
            }
            try {
                int value = Integer.parseInt(text);
                if(value >= 0) {
                    return value;
                }
            } catch(NumberFormatException e) {
                            //fall through to the message
            } System.out.println("Invalid input. Try again.");
        }
    }

    //accepts only y, Y, n, N. returns true for yes
    private boolean readYesNo(String prompt) {
        while(true) {
            String text = readLine(prompt);
            if(text.equalsIgnoreCase("y")) {
                return true;
            }
            if(text.equalsIgnoreCase("n")) {
                return false;
            } System.out.println("Invalid input. Try again.");
        }
    }

    //reads "Item Quantity" such as "1 3". returns {item, quantity}, or null if the user typed 0 (Back)
    private int[] readItemAndQuantity(String prompt, int itemCount) {
        while(true) {
            String text = readLine(prompt);
            if(text.equals("0")) {
                return null;
            }

            String[] parts = text.split("\\s+");
            if(parts.length == 2 && isWholeNumber(parts[0]) && isWholeNumber(parts[1])) {
                try {
                    int item = Integer.parseInt(parts[0]);
                    int quantity = Integer.parseInt(parts[1]);
                    if(item >= 1 && item <= itemCount) {
                        if(quantity < 1) {
                            System.out.println("Quantity must be at least 1.");
                        } else {
                            return new int[] {item, quantity};
                        } continue;
                    }
                } catch(NumberFormatException e) {
                                //number too large: treated as invalid below
                }
            } System.out.println("Invalid input. Try again.");
        }
    }

    private boolean isWholeNumber(String text) {
        return text.matches("-?\\d+");
    }

    private double roundMoney(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}