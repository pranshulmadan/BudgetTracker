import java.io.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class BudgetTracker {
    private static final DateTimeFormatter US_DATE_FORMAT = DateTimeFormatter.ofPattern("MM/dd/yyyy");

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        double budget = 0.0;
        File budgetFile = new File("budget.txt");


        if (budgetFile.exists()) {
            try (Scanner fileReader = new Scanner(budgetFile)) {
                if (fileReader.hasNextDouble()) {
                    budget = fileReader.nextDouble();
                    System.out.println("Loaded saved budget: $" + String.format("%.2f", budget));
                } else {
                    System.out.println("Budget file corrupted. Please enter a new budget.");
                    budget = promptForBudget(scanner);
                    saveBudget(budget);
                }
            } catch (Exception e) {
                System.out.println("Error reading budget: " + e.getMessage());
                budget = promptForBudget(scanner);
                saveBudget(budget);
            }
        } else {
            budget = promptForBudget(scanner);
            saveBudget(budget);
        }

        System.out.println("Now entering the main menu...");

        while (true) {
            System.out.println("\n--- Budget Menu ---");
            System.out.println("1. Add a purchase");
            System.out.println("2. View budget & purchase summary");
            System.out.println("3. Add money to budget");
            System.out.println("4. Reset budget and purchase history");
            System.out.println("5. Search purchases");
            System.out.println("6. Delete a purchase");
            System.out.println("7. Edit a purchase");
            System.out.println("8. Export summary to file");
            System.out.println("9. Export purchases as CSV");
            System.out.println("10. Exit");
            System.out.print("Choose an option: ");

            int choice;
            try {
                choice = Integer.parseInt(scanner.nextLine());
            } catch (Exception e) {
                System.out.println("Invalid input. Please enter a number.");
                continue;
            }

            switch (choice) {
                case 1:
                    budget = addPurchase(scanner, budget);
                    break;

                case 2:
                    displayPurchaseSummary();
                    break;

                case 3:
                    budget = addMoney(scanner, budget);
                    break;

                case 4:
                    budget = resetBudget(scanner);
                    break;

                case 5:
                    searchPurchases(scanner);
                    break;

                case 6:
                    deletePurchase(scanner);
                    break;

                case 7:
                    editPurchase(scanner);
                    break;

                case 8:
                    exportSummaryToFile();
                    break;

                case 9:
                    exportToCSV();
                    break;

                case 10:
                    System.out.println("Exiting. Budget saved.");
                    scanner.close();
                    return;

                default:
                    System.out.println("Invalid option. Try again.");
            }
        }
    }



    private static double addPurchase(Scanner scanner, double budget) {
        System.out.print("Enter purchase name: ");
        String name = scanner.nextLine().trim();

        double amount = promptForDouble(scanner, "Enter amount: $");

        if (amount <= budget) {
            LocalDate date;
            while (true) {
                System.out.print("Enter date (MM/dd/yyyy) or leave blank for today: ");
                String dateStr = scanner.nextLine().trim();
                if (dateStr.isEmpty()) {
                    date = LocalDate.now();
                    break;
                }
                try {
                    date = LocalDate.parse(dateStr, US_DATE_FORMAT);
                    break;
                } catch (Exception e) {
                    System.out.println("Invalid date format. Try again.");
                }
            }

            budget -= amount;
            saveBudget(budget);
            logPurchaseAppend(name, amount, date);
            backupFile("purchases.txt");
            System.out.println("Purchase recorded. Remaining budget: $" + String.format("%.2f", budget));
        } else {
            System.out.println("Not enough budget. You only have $" + String.format("%.2f", budget));
        }
        return budget;
    }

    private static double addMoney(Scanner scanner, double budget) {
        double addAmount = promptForDouble(scanner, "Enter amount to add: $");
        budget += addAmount;
        saveBudget(budget);
        System.out.println("Added! New budget: $" + String.format("%.2f", budget));
        return budget;
    }

    private static double resetBudget(Scanner scanner) {
        double budget = promptForBudget(scanner);
        saveBudget(budget);
        clearPurchaseHistory();
        System.out.println("Budget reset to $" + String.format("%.2f", budget));
        System.out.println("Purchase history cleared.");
        return budget;
    }

    private static void searchPurchases(Scanner scanner) {
        System.out.print("Enter keyword to search: ");
        String keyword = scanner.nextLine().trim().toLowerCase();
        List<Purchase> purchases = readPurchases();

        boolean found = false;
        for (Purchase p : purchases) {
            if (p.name.toLowerCase().contains(keyword)) {
                if (!found) {
                    System.out.println("\n--- Search Results ---");
                    found = true;
                }
                System.out.printf("%s | %s | $%.2f%n",
                        p.date.format(US_DATE_FORMAT), p.name, p.amount);
            }
        }
        if (!found) {
            System.out.println("No purchases found for keyword: " + keyword);
        }
    }

    private static void deletePurchase(Scanner scanner) {
        List<Purchase> purchases = readPurchases();
        if (purchases.isEmpty()) {
            System.out.println("No purchases to delete.");
            return;
        }
        System.out.println("\n--- Purchases ---");
        for (int i = 0; i < purchases.size(); i++) {
            Purchase p = purchases.get(i);
            System.out.printf("%d. %s | %s | $%.2f%n",
                    i + 1, p.date.format(US_DATE_FORMAT), p.name, p.amount);
        }
        System.out.print("Enter number to delete (or 0 to cancel): ");
        try {
            int index = Integer.parseInt(scanner.nextLine());
            if (index > 0 && index <= purchases.size()) {
                purchases.remove(index - 1);
                rewritePurchases(purchases);
                backupFile("purchases.txt");
                System.out.println("Purchase deleted.");
            } else {
                System.out.println("Cancelled.");
            }
        } catch (Exception e) {
            System.out.println("Invalid input.");
        }
    }

    private static void editPurchase(Scanner scanner) {
        List<Purchase> purchases = readPurchases();
        if (purchases.isEmpty()) {
            System.out.println("No purchases to edit.");
            return;
        }
        System.out.println("\n--- Purchases ---");
        for (int i = 0; i < purchases.size(); i++) {
            Purchase p = purchases.get(i);
            System.out.printf("%d. %s | %s | $%.2f%n",
                    i + 1, p.date.format(US_DATE_FORMAT), p.name, p.amount);
        }
        System.out.print("Enter number to edit (or 0 to cancel): ");
        try {
            int index = Integer.parseInt(scanner.nextLine());
            if (index > 0 && index <= purchases.size()) {
                Purchase p = purchases.get(index - 1);

                System.out.print("Enter new name (leave blank to keep \"" + p.name + "\"): ");
                String newName = scanner.nextLine().trim();
                if (!newName.isEmpty()) p.name = newName;

                System.out.print("Enter new amount (leave blank to keep $" + p.amount + "): ");
                String newAmt = scanner.nextLine().trim();
                if (!newAmt.isEmpty()) {
                    try {
                        p.amount = Double.parseDouble(newAmt);
                    } catch (Exception e) {
                        System.out.println("Invalid amount. Keeping old value.");
                    }
                }

                System.out.print("Enter new date (MM/dd/yyyy, leave blank to keep " +
                        p.date.format(US_DATE_FORMAT) + "): ");
                String newDate = scanner.nextLine().trim();
                if (!newDate.isEmpty()) {
                    try {
                        p.date = LocalDate.parse(newDate, US_DATE_FORMAT);
                    } catch (Exception e) {
                        System.out.println("Invalid date. Keeping old value.");
                    }
                }

                rewritePurchases(purchases);
                backupFile("purchases.txt");
                System.out.println("Purchase updated.");
            } else {
                System.out.println("Cancelled.");
            }
        } catch (Exception e) {
            System.out.println("Invalid input.");
        }
    }

    private static void exportSummaryToFile() {
        try (PrintWriter writer = new PrintWriter("summary.txt")) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PrintStream ps = new PrintStream(baos);
            PrintStream oldOut = System.out;
            System.setOut(ps);
            displayPurchaseSummary();
            System.out.flush();
            System.setOut(oldOut);
            writer.print(baos.toString());
            System.out.println("Summary exported to summary.txt");
        } catch (IOException e) {
            System.out.println("Failed to export summary: " + e.getMessage());
        }
    }

    private static void exportToCSV() {
        List<Purchase> purchases = readPurchases();
        try (PrintWriter writer = new PrintWriter("purchases.csv")) {
            writer.println("Date,Name,Amount");
            for (Purchase p : purchases) {
                writer.printf("%s,%s,%.2f%n",
                        p.date.format(US_DATE_FORMAT), p.name, p.amount);
            }
            System.out.println("Purchases exported to purchases.csv");
        } catch (IOException e) {
            System.out.println("Failed to export CSV: " + e.getMessage());
        }
    }


    private static double promptForBudget(Scanner scanner) {
        while (true) {
            System.out.print("Enter your new budget amount: $");
            try {
                double budget = Double.parseDouble(scanner.nextLine());
                if (budget < 0) {
                    System.out.println("Budget must be positive.");
                } else {
                    return budget;
                }
            } catch (Exception e) {
                System.out.println("Invalid input.");
            }
        }
    }

    private static double promptForDouble(Scanner scanner, String message) {
        while (true) {
            System.out.print(message);
            try {
                double value = Double.parseDouble(scanner.nextLine());
                if (value < 0) {
                    System.out.println("Value must be positive.");
                } else {
                    return value;
                }
            } catch (Exception e) {
                System.out.println("Invalid input.");
            }
        }
    }

    public static void saveBudget(double budget) {
        try (FileWriter writer = new FileWriter("budget.txt")) {
            writer.write(String.format("%.2f", budget));
        } catch (IOException e) {
            System.out.println("Failed to save budget: " + e.getMessage());
        }
    }

    public static void logPurchaseAppend(String name, double amount, LocalDate date) {
        try (FileWriter fw = new FileWriter("purchases.txt", true);
             PrintWriter writer = new PrintWriter(fw)) {
            writer.println(date.format(US_DATE_FORMAT) + " | " + name + " | $" + String.format("%.2f", amount));
        } catch (IOException e) {
            System.out.println("Failed to save purchase: " + e.getMessage());
        }
    }

    public static void displayPurchaseSummary() {
        List<Purchase> purchases = readPurchases();
        if (purchases.isEmpty()) {
            System.out.println("No purchases recorded yet.");
            return;
        }

        double grandTotal = 0.0;
        purchases.sort(Comparator.comparing(p -> p.date));

        YearMonth currentMonth = null;
        for (Purchase p : purchases) {
            YearMonth ym = YearMonth.from(p.date);
            if (!ym.equals(currentMonth)) {
                currentMonth = ym;
                System.out.println("\n" + ym.getMonth().name() + " " + ym.getYear());
                System.out.println("Date        | Item           | Amount Spent");
                System.out.println("-------------------------------------------");
            }
            System.out.printf("%-10s | %-14s | $%7.2f%n",
                    p.date.format(US_DATE_FORMAT), p.name, p.amount);
            grandTotal += p.amount;
        }

        System.out.println("\n---------------------------");
        System.out.println("Total amount spent: $" + String.format("%.2f", grandTotal));


        double remainingBudget = loadBudget();
        System.out.println("Remaining budget: $" + String.format("%.2f", remainingBudget));


        List<ItemTotal> itemTotals = new ArrayList<>();
        for (Purchase p : purchases) {
            boolean found = false;
            for (ItemTotal it : itemTotals) {
                if (it.name.equals(p.name)) {
                    it.total += p.amount;
                    found = true;
                    break;
                }
            }
            if (!found) {
                itemTotals.add(new ItemTotal(p.name, p.amount));
            }
        }

        System.out.println("\n--- Total Spent by Item ---");
        for (ItemTotal it : itemTotals) {
            System.out.println(it.name + " : $" + String.format("%.2f", it.total));
        }


        System.out.println("\n--- Total Spent by Month ---");
        YearMonth lastMonth = null;
        double monthTotal = 0;
        for (int i = 0; i < purchases.size(); i++) {
            Purchase p = purchases.get(i);
            YearMonth ym = YearMonth.from(p.date);
            if (lastMonth == null) lastMonth = ym;
            if (!ym.equals(lastMonth)) {
                System.out.println(lastMonth + " : $" + String.format("%.2f", monthTotal));
                monthTotal = 0;
                lastMonth = ym;
            }
            monthTotal += p.amount;
            if (i == purchases.size() - 1) {
                System.out.println(lastMonth + " : $" + String.format("%.2f", monthTotal));
            }
        }
    }

    private static double loadBudget() {
        File budgetFile = new File("budget.txt");
        if (budgetFile.exists()) {
            try (Scanner fileReader = new Scanner(budgetFile)) {
                if (fileReader.hasNextDouble()) {
                    return fileReader.nextDouble();
                }
            } catch (Exception e) {
                System.out.println("Error reading budget: " + e.getMessage());
            }
        }
        return 0.0;
    }

    public static void clearPurchaseHistory() {
        try (PrintWriter writer = new PrintWriter("purchases.txt")) {
            // overwrite with empty content
        } catch (IOException e) {
            System.out.println("Failed to clear purchase history: " + e.getMessage());
        }
    }



    static class Purchase {
        LocalDate date;
        String name;
        double amount;

        Purchase(LocalDate date, String name, double amount) {
            this.date = date;
            this.name = name;
            this.amount = amount;
        }
    }

    static class ItemTotal {
        String name;
        double total;

        ItemTotal(String name, double total) {
            this.name = name;
            this.total = total;
        }
    }

    private static List<Purchase> readPurchases() {
        File file = new File("purchases.txt");
        List<Purchase> purchases = new ArrayList<>();
        if (!file.exists() || file.length() == 0) return purchases;

        try (Scanner scanner = new Scanner(file)) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split("\\|");
                String dateStr;
                String name;
                String amountPart;

                if (parts.length == 3) {
                    dateStr = parts[0].trim();
                    name = parts[1].trim();
                    amountPart = parts[2].trim();
                } else if (parts.length == 2) {
                    dateStr = LocalDate.now().format(US_DATE_FORMAT);
                    name = parts[0].trim();
                    amountPart = parts[1].trim();
                } else continue;

                amountPart = amountPart.replace("$", "").replace(",", "").trim();
                try {
                    double value = Double.parseDouble(amountPart);
                    LocalDate date = LocalDate.parse(dateStr, US_DATE_FORMAT);
                    purchases.add(new Purchase(date, name, value));
                } catch (Exception ignored) {}
            }
        } catch (IOException e) {
            System.out.println("Could not read purchases: " + e.getMessage());
        }
        return purchases;
    }

    private static void rewritePurchases(List<Purchase> purchases) {
        try (PrintWriter writer = new PrintWriter("purchases.txt")) {
            for (Purchase p : purchases) {
                writer.println(p.date.format(US_DATE_FORMAT) + " | " +
                        p.name + " | $" + String.format("%.2f", p.amount));
            }
        } catch (IOException e) {
            System.out.println("Failed to rewrite purchases: " + e.getMessage());
        }
    }

    private static void backupFile(String filename) {
        File original = new File(filename);
        File backup = new File(filename.replace(".txt", "_backup.txt"));
        if (!original.exists()) return;
        try (InputStream in = new FileInputStream(original);
             OutputStream out = new FileOutputStream(backup)) {
            byte[] buffer = new byte[1024];
            int len;
            while ((len = in.read(buffer)) > 0) {
                out.write(buffer, 0, len);
            }
        } catch (IOException e) {
            System.out.println("Failed to backup " + filename + ": " + e.getMessage());
        }
    }
}
