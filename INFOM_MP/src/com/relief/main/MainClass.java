package com.relief.main;

import com.relief.model.Item;
import com.relief.model.Receipt;
import com.relief.model.Report1Row;
import com.relief.service.Member1Service;
import com.relief.ui.Member2Menu;
import com.relief.ui.Member4Menu;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public class MainClass {
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            boolean isRunning = true;
            while (isRunning) {
                System.out.println("\nRelief Logistics Management System");
                System.out.println("1. Item management and Supporting Warehouse Receipts (Abad)");
                System.out.println("2. Site management and dispatch participation (Bacagan)");
                System.out.println("3. Dispatch management, lot lines, and release reporting (Crisologo)");
                System.out.println("4. Final acknowledgments and delivery discrepancy reporting (Jacla)");
                System.out.println("0. Exit");
                System.out.print("\nPlease choose an option: ");

                switch (scanner.nextLine().trim()) {
                    case "1":
                        showMember1Menu(scanner);
                        break;
                    case "2":
                        new Member2Menu(scanner).showMenu();
                        break;
                    case "3":
                        MainClass3.showMenu(scanner);
                        break;
                    case "4":
                        new Member4Menu(scanner).showMenu();
                        break;
                    case "0":
                        isRunning = false;
                        System.out.println("Goodbye.");
                        break;
                    default:
                        System.out.println("Invalid choice. Select 0, 1, 2, 3, or 4.");
                }
            }
        }
    }

    private static void showMember1Menu(Scanner scanner) {
        Member1Service service = new Member1Service();
        boolean isRunning = true;

        while (isRunning) {
            System.out.println("\n=======================================================");
            System.out.println("  ITEM MANAGEMENT & WAREHOUSE RECEIPTS (ABAD)");
            System.out.println("=======================================================");
            System.out.println("1. Create Item");
            System.out.println("2. Search / View Items");
            System.out.println("3. Update Item");
            System.out.println("4. Delete Erroneous Item");
            System.out.println("5. Create Accepted Lot (Receipt)");
            System.out.println("6. Search / View Accepted Lots");
            System.out.println("7. Controlled Update of Accepted Lot");
            System.out.println("8. Delete Erroneous Unreferenced Lot");
            System.out.println("9. Report 1: Accepted Receipt Activity by Item");
            System.out.println("0. Back to Main Menu");
            System.out.print("Enter choice: ");

            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1":
                        handleCreateItem(scanner, service);
                        break;
                    case "2":
                        handleSearchItems(scanner, service);
                        break;
                    case "3":
                        handleUpdateItem(scanner, service);
                        break;
                    case "4":
                        handleDeleteItem(scanner, service);
                        break;
                    case "5":
                        handleCreateReceipt(scanner, service);
                        break;
                    case "6":
                        handleSearchReceipts(scanner, service);
                        break;
                    case "7":
                        handleUpdateReceipt(scanner, service);
                        break;
                    case "8":
                        handleDeleteReceipt(scanner, service);
                        break;
                    case "9":
                        handleReport1(scanner, service);
                        break;
                    case "0":
                        isRunning = false;
                        break;
                    default:
                        System.out.println("Invalid choice. Please select 0-9.");
                }
            } catch (SQLException e) {
                System.out.println("Database Error: " + e.getMessage());
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date/time format. Use YYYY-MM-DD (or YYYY-MM-DD HH:mm).");
            } catch (IllegalArgumentException e) {
                System.out.println("Validation Error: " + e.getMessage());
            }
        }
    }

    // --- MENU HANDLERS ---

    private static void handleCreateItem(Scanner sc, Member1Service service) throws SQLException {
        String code = promptRequired(sc, "Item Code (e.g., IT-023): ");
        String name = promptRequired(sc, "Item Name: ");
        String category = selectCategory(sc, false);
        String unit = selectUnit(sc, false);
        String packSpec = promptRequired(sc, "Intact Pack Specification: ");
        String stat = selectItemState(sc, false);
        System.out.print("Registration Date (YYYY-MM-DD, leave blank for today): ");
        String regInput = sc.nextLine().trim();
        LocalDate regDate = regInput.isEmpty() ? LocalDate.now() : LocalDate.parse(regInput);

        service.createItem(new Item(code, name, category, unit, packSpec, stat, regDate));
    }

    private static void handleSearchItems(Scanner sc, Member1Service service) throws SQLException {
        System.out.println("--- Search Items (Leave blank to omit filter) ---");
        System.out.print("Code filter: ");
        String code = sc.nextLine().trim();
        System.out.print("Name/Description filter: ");
        String name = sc.nextLine().trim();
        String category = selectCategory(sc, true);
        String unit = selectUnit(sc, true);
        String stat = selectItemState(sc, true);

        List<Item> items = service.searchItems(code, name, category, unit, stat);
        if (items.isEmpty()) {
            System.out.println("No items matched your search criteria.");
            return;
        }
        System.out.println("\n--- Matching Items (Ordered by Category, Name, Code) ---");
        for (Item item : items) {
            service.printItem(item);
        }
        System.out.print("\nEnter an Item Code to inspect saved details & receipt references (or blank to skip): ");
        String inspectCode = sc.nextLine().trim();
        if (!inspectCode.isEmpty()) {
            service.viewItemDetailsWithReceipts(inspectCode);
        }
    }

    private static void handleUpdateItem(Scanner sc, Member1Service service) throws SQLException {
        String code = promptRequired(sc, "Enter Item Code to update: ");
        Item existing = service.getItemByCode(code);
        if (existing == null) {
            System.out.println("Item not found.");
            return;
        }
        service.printItem(existing);

        System.out.print("New Name [" + existing.getItemName() + "]: ");
        String name = sc.nextLine().trim();
        if (name.isEmpty()) name = existing.getItemName();

        System.out.println("Select Category (or 0 to keep '" + existing.getCategory() + "'):");
        String category = selectCategory(sc, true);
        if (category.isEmpty()) category = existing.getCategory();

        System.out.println("Select Unit (or 0 to keep '" + existing.getUnit() + "'):");
        String unit = selectUnit(sc, true);
        if (unit.isEmpty()) unit = existing.getUnit();

        System.out.print("New Pack Spec [" + existing.getPackSpec() + "]: ");
        String spec = sc.nextLine().trim();
        if (spec.isEmpty()) spec = existing.getPackSpec();

        System.out.println("Select State (or 0 to keep '" + existing.getItemStat() + "'):");
        String stat = selectItemState(sc, true);
        if (stat.isEmpty()) stat = existing.getItemStat();

        service.updateItem(new Item(code, name, category, unit, spec, stat, existing.getRegDate()));
    }

    private static void handleDeleteItem(Scanner sc, Member1Service service) throws SQLException {
        String code = promptRequired(sc, "Enter Item Code to delete: ");
        System.out.print("Confirm permanent deletion of '" + code + "'? (Y/N): ");
        if ("Y".equalsIgnoreCase(sc.nextLine().trim())) {
            service.deleteItem(code);
        } else {
            System.out.println("Deletion canceled.");
        }
    }

    private static void handleCreateReceipt(Scanner sc, Member1Service service) throws SQLException {
        String lotNo = promptRequired(sc, "Lot Reference (e.g., LT-2026-000786): ");
        String recvRef = promptRequired(sc, "Receipt Document Reference (e.g., WR-2026-00786): ");
        String itemCode = promptRequired(sc, "Item Code (e.g., IT-001): ");
        String source = promptRequired(sc, "Supplying Source: ");
        String srcType = selectSourceType(sc, false);
        System.out.print("Actual Receipt Timestamp (yyyy-MM-dd HH:mm): ");
        LocalDateTime received = LocalDateTime.parse(sc.nextLine().trim(), TS_FORMAT);
        System.out.print("Accepted Positive Quantity: ");
        int qty = Integer.parseInt(sc.nextLine().trim());
        String recvBy = promptRequired(sc, "Received By (Staff Name): ");
        System.out.print("Remarks (optional): ");
        String remarks = sc.nextLine().trim();

        service.createReceiptLot(new Receipt(lotNo, recvRef, itemCode, received, source, srcType, qty, recvBy, remarks));
    }

    private static void handleSearchReceipts(Scanner sc, Member1Service service) throws SQLException {
        System.out.println("--- Search Accepted Lots (Leave blank to omit filter) ---");
        System.out.print("Lot Reference filter: ");
        String lot = sc.nextLine().trim();
        System.out.print("Receipt Document filter: ");
        String doc = sc.nextLine().trim();
        System.out.print("Item Code filter: ");
        String item = sc.nextLine().trim();
        System.out.print("Supplying Source filter: ");
        String source = sc.nextLine().trim();
        String srcType = selectSourceType(sc, true);
        System.out.print("Receiving Staff filter: ");
        String recvBy = sc.nextLine().trim();
        System.out.print("Receipt Start Date (YYYY-MM-DD, optional): ");
        String sDate = sc.nextLine().trim();
        System.out.print("Receipt End Date (YYYY-MM-DD, optional): ");
        String eDate = sc.nextLine().trim();

        LocalDate start = sDate.isEmpty() ? null : LocalDate.parse(sDate);
        LocalDate end = eDate.isEmpty() ? null : LocalDate.parse(eDate);
        if (start != null && end != null && start.isAfter(end)) {
            throw new IllegalArgumentException("Start date cannot be after end date.");
        }

        List<Receipt> lots = service.searchReceipts(lot, doc, item, source, srcType, recvBy, start, end);
        if (lots.isEmpty()) {
            System.out.println("No accepted lots matched your filter.");
            return;
        }
        System.out.println("\n--- Matching Accepted Lots (Ordered by Newest Receipt, Lot) ---");
        for (Receipt r : lots) {
            service.printReceipt(r, false);
        }
        System.out.print("\nEnter Lot Reference to view current balance & remarks (or blank to skip): ");
        String inspectLot = sc.nextLine().trim();
        if (!inspectLot.isEmpty()) {
            Receipt detail = service.getReceiptByLot(inspectLot);
            if (detail != null) {
                service.printReceipt(detail, true);
            } else {
                System.out.println("Lot not found: " + inspectLot);
            }
        }
    }

    private static void handleUpdateReceipt(Scanner sc, Member1Service service) throws SQLException {
        String lotNo = promptRequired(sc, "Enter Lot Reference to update: ");
        Receipt existing = service.getReceiptByLot(lotNo);
        if (existing == null) {
            System.out.println("Lot not found.");
            return;
        }
        service.printReceipt(existing, true);

        System.out.print("New Accepted Qty [" + existing.getQty() + "]: ");
        String qtyStr = sc.nextLine().trim();
        int newQty = qtyStr.isEmpty() ? existing.getQty() : Integer.parseInt(qtyStr);

        System.out.print("New Receiving Staff [" + existing.getRecvBy() + "]: ");
        String recvBy = sc.nextLine().trim();
        if (recvBy.isEmpty()) recvBy = existing.getRecvBy();

        System.out.print("New Remarks [" + (existing.getRemarks() == null ? "" : existing.getRemarks()) + "]: ");
        String remarks = sc.nextLine().trim();
        if (remarks.isEmpty() && existing.getRemarks() != null) remarks = existing.getRemarks();

        System.out.println("Shared Document Facts for " + existing.getRecvRef() + " (updates all lots on this doc):");
        System.out.print("New Source [" + existing.getSource() + "]: ");
        String source = sc.nextLine().trim();
        if (source.isEmpty()) source = existing.getSource();

        System.out.println("Select Source Kind (or 0 to keep '" + existing.getSrcType() + "'):");
        String srcType = selectSourceType(sc, true);
        if (srcType.isEmpty()) srcType = existing.getSrcType();

        System.out.print("New Receipt Timestamp (yyyy-MM-dd HH:mm) [" + existing.getReceived().format(TS_FORMAT) + "]: ");
        String tsStr = sc.nextLine().trim();
        LocalDateTime received = tsStr.isEmpty() ? existing.getReceived() : LocalDateTime.parse(tsStr, TS_FORMAT);

        service.updateReceiptControlled(lotNo, newQty, recvBy, remarks, source, srcType, received);
    }

    private static void handleDeleteReceipt(Scanner sc, Member1Service service) throws SQLException {
        String lotNo = promptRequired(sc, "Enter Lot Reference to delete: ");
        System.out.print("Confirm permanent deletion of unreferenced lot '" + lotNo + "'? (Y/N): ");
        if ("Y".equalsIgnoreCase(sc.nextLine().trim())) {
            service.deleteReceiptLot(lotNo);
        } else {
            System.out.println("Deletion canceled.");
        }
    }

    private static void handleReport1(Scanner sc, Member1Service service) throws SQLException {
        System.out.println("\n--- Report 1: Accepted Receipt Activity by Item ---");
        System.out.print("Inclusive Start Date (YYYY-MM-DD): ");
        LocalDate start = LocalDate.parse(sc.nextLine().trim());
        System.out.print("Inclusive End Date (YYYY-MM-DD): ");
        LocalDate end = LocalDate.parse(sc.nextLine().trim());

        System.out.print("Optional Item Code filter (blank for all): ");
        String itemFilter = sc.nextLine().trim();
        String catFilter = selectCategory(sc, true);
        String srcFilter = selectSourceType(sc, true);

        System.out.print("Minimum Lot Count (>= 0, default 0): ");
        String minStr = sc.nextLine().trim();
        int minLots = minStr.isEmpty() ? 0 : Integer.parseInt(minStr);

        List<Report1Row> rows = service.generateReport1(start, end, itemFilter, catFilter, srcFilter, minLots);

        System.out.println("\n==========================================================================================================");
        System.out.println("REPORT 1: ACCEPTED RECEIPT ACTIVITY BY ITEM | Owner: Member 1");
        System.out.println("Period (Inclusive): " + start + " to " + end + " | Date Basis: Warehouse Receipt Timestamp (received)");
        System.out.println("Filters -> Item: " + (itemFilter.isEmpty() ? "ALL" : itemFilter) +
                " | Category: " + (catFilter.isEmpty() ? "ALL" : catFilter) +
                " | Source Kind: " + (srcFilter.isEmpty() ? "ALL" : srcFilter) +
                " | Min Lots: " + minLots);
        System.out.println("Note: Incoming acceptance activity only (not current on-hand stock).");
        System.out.println("==========================================================================================================");

        if (rows.isEmpty()) {
            System.out.println("No items matched the selected report criteria.");
            return;
        }

        System.out.printf("%-10s | %-30s | %-10s | %-7s | %-12s | %8s | %10s | %12s%n",
                "ITEMCODE", "ITEMNAME", "CATEGORY", "UNIT", "STATE", "LOTS", "DOCS", "ACCEPTED QTY");
        System.out.println("----------------------------------------------------------------------------------------------------------");
        for (Report1Row r : rows) {
            System.out.printf("%-10s | %-30s | %-10s | %-7s | %-12s | %8d | %10d | %12d%n",
                    r.getItemCode(), r.getItemName(), r.getCategory(), r.getUnit(),
                    r.getItemStat(), r.getLotCount(), r.getDistinctDocCount(), r.getAcceptedQty());
        }
    }

    // --- NUMBERED DOMAIN MENUS ---

    private static String selectCategory(Scanner sc, boolean allowBlank) {
        while (true) {
            System.out.println("Item Category: 1=FoodPack, 2=Hygiene, 3=Bedding, 4=Clothing, 5=Household" +
                    (allowBlank ? ", 0=All/Skip" : ""));
            System.out.print("Select Category: ");
            switch (sc.nextLine().trim()) {
                case "1": return "FoodPack";
                case "2": return "Hygiene";
                case "3": return "Bedding";
                case "4": return "Clothing";
                case "5": return "Household";
                case "0": if (allowBlank) return "";
                default: System.out.println("Invalid selection. Try again.");
            }
        }
    }

    private static String selectUnit(Scanner sc, boolean allowBlank) {
        while (true) {
            System.out.println("Counting Unit: 1=Pack, 2=Kit, 3=Piece, 4=Set, 5=Carton" +
                    (allowBlank ? ", 0=All/Skip" : ""));
            System.out.print("Select Unit: ");
            switch (sc.nextLine().trim()) {
                case "1": return "Pack";
                case "2": return "Kit";
                case "3": return "Piece";
                case "4": return "Set";
                case "5": return "Carton";
                case "0": if (allowBlank) return "";
                default: System.out.println("Invalid selection. Try again.");
            }
        }
    }

    private static String selectItemState(Scanner sc, boolean allowBlank) {
        while (true) {
            System.out.println("Item State: 1=Active, 2=Discontinued" + (allowBlank ? ", 0=All/Skip" : ""));
            System.out.print("Select State: ");
            switch (sc.nextLine().trim()) {
                case "1": return "Active";
                case "2": return "Discontinued";
                case "0": if (allowBlank) return "";
                default: System.out.println("Invalid selection. Try again.");
            }
        }
    }

    private static String selectSourceType(Scanner sc, boolean allowBlank) {
        while (true) {
            System.out.println("Source Kind: 1=Donation, 2=Purchased, 3=AgencyTransfer" +
                    (allowBlank ? ", 0=All/Skip" : ""));
            System.out.print("Select Source Kind: ");
            switch (sc.nextLine().trim()) {
                case "1": return "Donation";
                case "2": return "Purchased";
                case "3": return "AgencyTransfer";
                case "0": if (allowBlank) return "";
                default: System.out.println("Invalid selection. Try again.");
            }
        }
    }

    private static String promptRequired(Scanner sc, String label) {
        while (true) {
            System.out.print(label);
            String val = sc.nextLine().trim();
            if (!val.isEmpty()) return val;
            System.out.println("This field is required.");
        }
    }
}