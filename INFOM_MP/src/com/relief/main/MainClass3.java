package com.relief.main;

import com.relief.model.Dispatch;
import com.relief.model.DispatchLine;
import com.relief.model.Report3Row;
import com.relief.service.Member3Service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class MainClass3 {
    private static final DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            showMenu(scanner);
        }
    }

    public static void showMenu(Scanner scanner) {
        Member3Service service = new Member3Service();
        boolean isRunning = true;

        while (isRunning) {
            System.out.println("\n==============================================================");
            System.out.println("  RELIEF LOGISTICS - MEMBER 3 (DISPATCHES, LINES & REPORT 3)");
            System.out.println("==============================================================");
            System.out.println("1. Create Planned Dispatch");
            System.out.println("2. Search / Inspect Dispatches & Lines");
            System.out.println("3. Update Dispatch Header (Controlled)");
            System.out.println("4. Manage Planned Dispatch Lines (Add / Edit / Remove)");
            System.out.println("5. Execute Actual Warehouse Release (Atomic Stock Lock)");
            System.out.println("6. Cancel Unissued Planned Dispatch");
            System.out.println("7. Delete Erroneous Unissued Dispatch");
            System.out.println("8. Search Available Accepted Lots");
            System.out.println("9. Report 3: Actual Released Quantities by Item & Method");
            System.out.println("0. Back to Main Menu");
            System.out.print("Enter choice: ");

            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1":
                        handleCreateDispatch(scanner, service);
                        break;
                    case "2":
                        handleSearchDispatches(scanner, service);
                        break;
                    case "3":
                        handleUpdateDispatch(scanner, service);
                        break;
                    case "4":
                        handleManageLines(scanner, service);
                        break;
                    case "5":
                        handleActualRelease(scanner, service);
                        break;
                    case "6":
                        handleCancelDispatch(scanner, service);
                        break;
                    case "7":
                        handleDeleteDispatch(scanner, service);
                        break;
                    case "8":
                        handleSearchLots(scanner, service);
                        break;
                    case "9":
                        handleReport3(scanner, service);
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

    private static void handleCreateDispatch(Scanner sc, Member3Service service) throws SQLException {
        service.printActiveSites();
        String dispNo = promptRequired(sc, "\nDispatch Reference (e.g., DS-2026-00419): ");
        String siteNo = promptRequired(sc, "Receiving Site Reference (e.g., ST-001): ");
        String method = selectDispatchMethod(sc, false);

        System.out.print("Creation Timestamp (yyyy-MM-dd HH:mm, blank for now): ");
        String cStr = sc.nextLine().trim();
        LocalDateTime created = cStr.isEmpty() ? LocalDateTime.now().withSecond(0).withNano(0) : LocalDateTime.parse(cStr, TS_FORMAT);

        System.out.print("Planned Activity Timestamp (yyyy-MM-dd HH:mm): ");
        LocalDateTime planAt = LocalDateTime.parse(sc.nextLine().trim(), TS_FORMAT);

        String vehicle = null, carrier = null, pickupBy = null, authRef = null;
        if ("Delivery".equals(method)) {
            vehicle = promptRequired(sc, "Vehicle Description / Plate: ");
            carrier = promptRequired(sc, "Carrier / Transport Team: ");
        } else {
            pickupBy = promptRequired(sc, "Authorized Receiving Representative: ");
            authRef = promptRequired(sc, "Authorization Reference (e.g., AU-2026-00419): ");
        }

        System.out.print("Remarks (optional): ");
        String remarks = sc.nextLine().trim();

        Dispatch d = new Dispatch(dispNo, siteNo, method, created, planAt, null, "Planned",
                vehicle, carrier, pickupBy, authRef, remarks);
        if (service.createDispatch(d)) {
            System.out.print("Add planned lot lines now? (Y/N): ");
            if ("Y".equalsIgnoreCase(sc.nextLine().trim())) {
                addLinesLoop(sc, service, dispNo);
            }
        }
    }

    private static void handleSearchDispatches(Scanner sc, Member3Service service) throws SQLException {
        System.out.println("--- Search Dispatches (Leave blank to omit filter) ---");
        System.out.print("Dispatch Reference filter: ");
        String disp = sc.nextLine().trim();
        System.out.print("Site Reference filter (exact, e.g., ST-001): ");
        String site = sc.nextLine().trim();
        String method = selectDispatchMethod(sc, true);
        String state = selectDispatchState(sc, true);

        System.out.print("Start Date (YYYY-MM-DD, optional): ");
        String sStr = sc.nextLine().trim();
        System.out.print("End Date (YYYY-MM-DD, optional): ");
        String eStr = sc.nextLine().trim();

        LocalDate start = sStr.isEmpty() ? null : LocalDate.parse(sStr);
        LocalDate end = eStr.isEmpty() ? null : LocalDate.parse(eStr);
        String basis = "";
        if (start != null || end != null) {
            basis = selectDateBasis(sc);
        }

        List<Dispatch> results = service.searchDispatches(disp, site, method, state, basis, start, end);
        if (results.isEmpty()) {
            System.out.println("No dispatches matched your criteria.");
            return;
        }
        System.out.println("\n--- Matching Dispatches (Ordered by Newest Creation, Reference) ---");
        for (Dispatch d : results) {
            service.printDispatch(d, false);
        }
        System.out.print("\nEnter Dispatch Reference to inspect header & lines (or blank to skip): ");
        String inspect = sc.nextLine().trim();
        if (!inspect.isEmpty()) {
            service.viewDispatchWithLines(inspect);
        }
    }

    private static void handleUpdateDispatch(Scanner sc, Member3Service service) throws SQLException {
        String dispNo = promptRequired(sc, "Enter Dispatch Reference to update: ");
        Dispatch existing = service.getDispatchByNo(dispNo);
        if (existing == null) {
            System.out.println("Dispatch not found.");
            return;
        }
        service.printDispatch(existing, true);

        if (!"Planned".equals(existing.getDispStat())) {
            System.out.print("New Remarks [" + (existing.getRemarks() == null ? "" : existing.getRemarks()) + "]: ");
            existing.setRemarks(sc.nextLine().trim());
            service.updateDispatchControlled(existing);
            return;
        }

        System.out.print("New Site No [" + existing.getSiteNo() + "]: ");
        String site = sc.nextLine().trim();
        if (!site.isEmpty()) existing.setSiteNo(site);

        System.out.println("Select Method (or 0 to keep '" + existing.getDispType() + "'):");
        String method = selectDispatchMethod(sc, true);
        if (!method.isEmpty()) existing.setDispType(method);

        System.out.print("New Planned Time (yyyy-MM-dd HH:mm) [" + existing.getPlanAt().format(TS_FORMAT) + "]: ");
        String pStr = sc.nextLine().trim();
        if (!pStr.isEmpty()) existing.setPlanAt(LocalDateTime.parse(pStr, TS_FORMAT));

        if ("Delivery".equals(existing.getDispType())) {
            System.out.print("Vehicle [" + (existing.getVehicle() == null ? "" : existing.getVehicle()) + "]: ");
            String v = sc.nextLine().trim();
            if (!v.isEmpty()) existing.setVehicle(v);

            System.out.print("Carrier [" + (existing.getCarrier() == null ? "" : existing.getCarrier()) + "]: ");
            String c = sc.nextLine().trim();
            if (!c.isEmpty()) existing.setCarrier(c);
        } else {
            System.out.print("Pickup By [" + (existing.getPickupBy() == null ? "" : existing.getPickupBy()) + "]: ");
            String pb = sc.nextLine().trim();
            if (!pb.isEmpty()) existing.setPickupBy(pb);

            System.out.print("Auth Ref [" + (existing.getAuthRef() == null ? "" : existing.getAuthRef()) + "]: ");
            String ar = sc.nextLine().trim();
            if (!ar.isEmpty()) existing.setAuthRef(ar);
        }

        System.out.print("Remarks [" + (existing.getRemarks() == null ? "" : existing.getRemarks()) + "]: ");
        String rem = sc.nextLine().trim();
        if (!rem.isEmpty()) existing.setRemarks(rem);

        service.updateDispatchControlled(existing);
    }

    private static void handleManageLines(Scanner sc, Member3Service service) throws SQLException {
        String dispNo = promptRequired(sc, "Enter Planned Dispatch Reference: ");
        service.viewDispatchWithLines(dispNo);
        Dispatch d = service.getDispatchByNo(dispNo);
        if (d == null || !"Planned".equals(d.getDispStat())) {
            System.out.println("Only 'Planned' dispatches can have lines modified.");
            return;
        }

        System.out.println("Line Action: 1=Add Line, 2=Edit Line, 3=Remove Line, 0=Back");
        System.out.print("Select action: ");
        switch (sc.nextLine().trim()) {
            case "1":
                addLinesLoop(sc, service, dispNo);
                break;
            case "2":
                System.out.print("Line Sequence # to edit: ");
                int editLine = Integer.parseInt(sc.nextLine().trim());
                String newLot = promptRequired(sc, "Lot Reference: ");
                System.out.print("New Planned Qty (> 0): ");
                int newPlan = Integer.parseInt(sc.nextLine().trim());
                System.out.print("Remarks (optional): ");
                String rem = sc.nextLine().trim();
                service.updatePlannedLine(dispNo, editLine, newLot, newPlan, rem);
                break;
            case "3":
                System.out.print("Line Sequence # to remove: ");
                int delLine = Integer.parseInt(sc.nextLine().trim());
                service.deletePlannedLine(dispNo, delLine);
                break;
            default:
                break;
        }
    }

    private static void addLinesLoop(Scanner sc, Member3Service service, String dispNo) throws SQLException {
        while (true) {
            System.out.print("Search available lots first? (Y/N): ");
            if ("Y".equalsIgnoreCase(sc.nextLine().trim())) {
                System.out.print("Item code or name filter (blank for all): ");
                service.searchAvailableLots("", sc.nextLine().trim());
            }
            String lotNo = promptRequired(sc, "Lot Reference to include: ");
            System.out.print("Planned Quantity (> 0): ");
            int planQty = Integer.parseInt(sc.nextLine().trim());
            System.out.print("Line Remarks (optional): ");
            String remarks = sc.nextLine().trim();

            service.addDispatchLine(dispNo, lotNo, planQty, remarks);

            System.out.print("Add another line to " + dispNo + "? (Y/N): ");
            if (!"Y".equalsIgnoreCase(sc.nextLine().trim())) break;
        }
    }

    private static void handleActualRelease(Scanner sc, Member3Service service) throws SQLException {
        String dispNo = promptRequired(sc, "Enter Planned Dispatch Reference to release: ");
        service.viewDispatchWithLines(dispNo);
        Dispatch d = service.getDispatchByNo(dispNo);
        if (d == null || !"Planned".equals(d.getDispStat())) {
            System.out.println("Only 'Planned' dispatches can be released.");
            return;
        }

        List<DispatchLine> lines = service.getLinesForDispatch(dispNo);
        if (lines.isEmpty()) {
            System.out.println("Cannot release a dispatch with no lines.");
            return;
        }

        System.out.print("\nActual Release Timestamp (yyyy-MM-dd HH:mm, blank for now): ");
        String rStr = sc.nextLine().trim();
        LocalDateTime releaseTime = rStr.isEmpty()
                ? LocalDateTime.now().withSecond(0).withNano(0)
                : LocalDateTime.parse(rStr, TS_FORMAT);

        Map<Integer, Integer> relQtys = new HashMap<>();
        Map<Integer, String> relRemarks = new HashMap<>();

        for (DispatchLine l : lines) {
            System.out.printf("Line #%d | Lot: %s | Item: %s | Planned: %d %s%n",
                    l.getLineNo(), l.getLotNo(), l.getItemName(), l.getPlanQty(), l.getItemUnit());
            System.out.print("  Actual Released Qty (0 to " + l.getPlanQty() + ", blank=" + l.getPlanQty() + "): ");
            String qStr = sc.nextLine().trim();
            int actual = qStr.isEmpty() ? l.getPlanQty() : Integer.parseInt(qStr);
            relQtys.put(l.getLineNo(), actual);

            if (actual < l.getPlanQty()) {
                String reason = promptRequired(sc, "  Short release explanation (REQUIRED): ");
                relRemarks.put(l.getLineNo(), reason);
            } else {
                System.out.print("  Line remarks (optional): ");
                relRemarks.put(l.getLineNo(), sc.nextLine().trim());
            }
        }

        System.out.print("Header Release Remarks (optional): ");
        String hdrRem = sc.nextLine().trim();

        service.executeActualRelease(dispNo, releaseTime, relQtys, relRemarks, hdrRem);
    }

    private static void handleCancelDispatch(Scanner sc, Member3Service service) throws SQLException {
        String dispNo = promptRequired(sc, "Enter Planned Dispatch Reference to cancel: ");
        String reason = promptRequired(sc, "Cancellation reason: ");
        service.cancelPlannedDispatch(dispNo, reason);
    }

    private static void handleDeleteDispatch(Scanner sc, Member3Service service) throws SQLException {
        String dispNo = promptRequired(sc, "Enter Erroneous Unissued Dispatch Reference to delete: ");
        service.viewDispatchWithLines(dispNo);
        System.out.print("Confirm permanent deletion of this unissued plan and its lines? (Y/N): ");
        if ("Y".equalsIgnoreCase(sc.nextLine().trim())) {
            service.deletePlannedDispatch(dispNo);
        } else {
            System.out.println("Deletion canceled.");
        }
    }

    private static void handleSearchLots(Scanner sc, Member3Service service) throws SQLException {
        System.out.print("Lot Reference filter (blank for all): ");
        String lot = sc.nextLine().trim();
        System.out.print("Item Code or Name filter (blank for all): ");
        String item = sc.nextLine().trim();
        service.searchAvailableLots(lot, item);
    }

    private static void handleReport3(Scanner sc, Member3Service service) throws SQLException {
        System.out.println("\n--- Report 3: Actual Released Quantities by Item and Dispatch Method ---");
        System.out.print("Inclusive Start Release Date (YYYY-MM-DD): ");
        LocalDate start = LocalDate.parse(sc.nextLine().trim());
        System.out.print("Inclusive End Release Date (YYYY-MM-DD): ");
        LocalDate end = LocalDate.parse(sc.nextLine().trim());

        System.out.print("Optional Item Code filter (blank for all): ");
        String itemFilter = sc.nextLine().trim();
        String catFilter = selectCategory(sc, true);
        String methodFilter = selectDispatchMethod(sc, true);
        System.out.print("Optional Site Reference filter (blank for all): ");
        String siteFilter = sc.nextLine().trim();

        System.out.print("Minimum Group Released Quantity (>= 0, default 0): ");
        String minStr = sc.nextLine().trim();
        int minQty = minStr.isEmpty() ? 0 : Integer.parseInt(minStr);

        List<Report3Row> rows = service.generateReport3(start, end, itemFilter, catFilter, methodFilter, siteFilter, minQty);

        System.out.println("\n=====================================================================================================================");
        System.out.println("REPORT 3: ACTUAL RELEASED QUANTITIES BY ITEM AND DISPATCH METHOD | Owner: Member 3");
        System.out.println("Period (Inclusive): " + start + " to " + end + " | Date Basis: Actual Warehouse Release Timestamp (`release`)");
        System.out.println("Filters -> Item: " + (itemFilter.isEmpty() ? "ALL" : itemFilter) +
                " | Category: " + (catFilter.isEmpty() ? "ALL" : catFilter) +
                " | Method: " + (methodFilter.isEmpty() ? "ALL" : methodFilter) +
                " | Site: " + (siteFilter.isEmpty() ? "ALL" : siteFilter) +
                " | Min Qty: " + minQty);
        System.out.println("Note: Actual warehouse releases only (excludes Planned/Cancelled; not destination receipt).");
        System.out.println("=====================================================================================================================");

        if (rows.isEmpty()) {
            System.out.println("No positive actual releases matched the selected report criteria.");
            return;
        }

        System.out.printf("%-8s | %-30s | %-7s | %-15s | %8s | %10s | %8s | %12s%n",
                "ITEMCODE", "ITEMNAME", "UNIT", "METHOD", "LINES", "DISPATCHES", "LOTS", "RELEASED QTY");
        System.out.println("---------------------------------------------------------------------------------------------------------------------");
        for (Report3Row r : rows) {
            System.out.printf("%-8s | %-30s | %-7s | %-15s | %8d | %10d | %8d | %12d%n",
                    r.getItemCode(), r.getItemName(), r.getUnit(), r.getDispType(),
                    r.getPositiveLineCount(), r.getDistinctDispatchCount(),
                    r.getDistinctLotCount(), r.getTotalReleasedQty());
        }
    }

    // --- NUMBERED DOMAIN MENUS ---

    private static String selectDispatchMethod(Scanner sc, boolean allowBlank) {
        while (true) {
            System.out.println("Dispatch Method: 1=Delivery, 2=WarehousePickup" + (allowBlank ? ", 0=All/Skip" : ""));
            System.out.print("Select Method: ");
            switch (sc.nextLine().trim()) {
                case "1": return "Delivery";
                case "2": return "WarehousePickup";
                case "0": if (allowBlank) return "";
                default: System.out.println("Invalid selection. Try again.");
            }
        }
    }

    private static String selectDispatchState(Scanner sc, boolean allowBlank) {
        while (true) {
            System.out.println("Dispatch State: 1=Planned, 2=Released, 3=Confirmed, 4=Cancelled" +
                    (allowBlank ? ", 0=All/Skip" : ""));
            System.out.print("Select State: ");
            switch (sc.nextLine().trim()) {
                case "1": return "Planned";
                case "2": return "Released";
                case "3": return "Confirmed";
                case "4": return "Cancelled";
                case "0": if (allowBlank) return "";
                default: System.out.println("Invalid selection. Try again.");
            }
        }
    }

    private static String selectDateBasis(Scanner sc) {
        while (true) {
            System.out.println("Date Range Basis: 1=Created (`created`), 2=Planned (`planat`), 3=Actual Release (`release`)");
            System.out.print("Select Date Basis: ");
            switch (sc.nextLine().trim()) {
                case "1": return "created";
                case "2": return "planat";
                case "3": return "release";
                default: System.out.println("Invalid selection. Try again.");
            }
        }
    }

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

    private static String promptRequired(Scanner sc, String label) {
        while (true) {
            System.out.print(label);
            String val = sc.nextLine().trim();
            if (!val.isEmpty()) return val;
            System.out.println("This field is required.");
        }
    }
}