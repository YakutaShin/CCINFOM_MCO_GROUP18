package com.relief.main;

import com.relief.model.*;
import com.relief.service.Member4Service;
import com.relief.service.StaleWriteException;
import com.relief.service.ValidationException;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;


public final class Member4Menu {

    private static final DateTimeFormatter SHOW = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter[] PARSE = {
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    };
    private static final String[] CATEGORIES = {"FoodPack", "Hygiene", "Bedding", "Clothing", "Household"};
    private static final int PAGE = 40;

    private final Scanner in;
    private final Member4Service service = new Member4Service();

    public Member4Menu(Scanner in) { this.in = in; }

    // =============================================================================== main loop

    public void run() {
        while (true) {
            System.out.println("\n=== Final Destination Acknowledgments (John Paul Jacla) ===");
            System.out.println("  1  Delivery lines awaiting acknowledgment   (received quantity = UNKNOWN)");
            System.out.println("  2  Record a new final acknowledgment");
            System.out.println("  3  Search / list acknowledgments");
            System.out.println("  4  Open, review and correct an acknowledgment");
            System.out.println("  5  Delete an erroneous acknowledgment");
            System.out.println("  6  Report 4: Acknowledged Delivery Quantities by Site and Item");
            System.out.println("  0  Back");
            String choice = ask("Choose: ");
            try {
                switch (choice) {
                    case "1" -> showAwaiting();
                    case "2" -> recordNew();
                    case "3" -> searchAndList();
                    case "4" -> openAndCorrect();
                    case "5" -> deleteOne();
                    case "6" -> runReport4();
                    case "0" -> { return; }
                    default -> System.out.println("Please type one of the numbers shown.");
                }
            } catch (StaleWriteException e) {
                System.out.println("\n! " + e.getMessage());
            } catch (ValidationException e) {
                System.out.println("\n! " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("\n! Database problem: " + e.getMessage());
            }
        }
    }

    // =============================================================================== 1. awaiting

    private void showAwaiting() throws SQLException {
        List<EligibleLine> lines = service.findEligibleLines();
        if (lines.isEmpty()) {
            System.out.println("\nNo delivery lines are waiting. Every positively released delivery line is acknowledged.");
            return;
        }
        printDispatchSummary(lines);
        System.out.println("\nThese lines have NO acknowledgment yet. Their received quantity is UNKNOWN (not zero).");
    }

    private void printDispatchSummary(List<EligibleLine> lines) {
        Map<String, List<EligibleLine>> byDispatch = groupByDispatch(lines);
        System.out.println();
        System.out.printf("%-15s %-34s %-17s %s%n", "DISPATCH", "SITE", "RELEASED AT", "LINES AWAITING");
        for (List<EligibleLine> g : byDispatch.values()) {
            EligibleLine f = g.get(0);
            System.out.printf("%-15s %-34s %-17s %d%n", f.getDispNo(), cut(f.getSiteNo() + " " + f.getSiteName(), 34),
                    SHOW.format(f.getRelease()), g.size());
        }
        System.out.println(byDispatch.size() + " delivery(ies), " + lines.size() + " line(s) awaiting acknowledgment.");
    }

    private Map<String, List<EligibleLine>> groupByDispatch(List<EligibleLine> lines) {
        Map<String, List<EligibleLine>> m = new LinkedHashMap<>();
        for (EligibleLine l : lines) m.computeIfAbsent(l.getDispNo(), k -> new ArrayList<>()).add(l);
        return m;
    }

    // =============================================================================== 2. create

    private void recordNew() throws SQLException, ValidationException {
        List<EligibleLine> all = service.findEligibleLines();
        if (all.isEmpty()) {
            System.out.println("\nThere is nothing to acknowledge: no Released delivery has a positively released "
                    + "line without an acknowledgment. (Warehouse pickups are never listed.)");
            return;
        }
        printDispatchSummary(all);
        Map<String, List<EligibleLine>> byDispatch = groupByDispatch(all);

        // choose the dispatch
        List<EligibleLine> lines;
        String dispNo;
        while (true) {
            dispNo = ask("\nDispatch number to acknowledge (blank = cancel): ");
            if (dispNo.isEmpty()) return;
            lines = findIgnoreCase(byDispatch, dispNo);
            if (lines != null) break;
            System.out.println("That dispatch is not in the list above.");
        }
        dispNo = lines.get(0).getDispNo();

        // choose the line
        System.out.println();
        System.out.printf("%-5s %-16s %-30s %-8s %8s  %s%n", "LINE", "LOT", "ITEM", "UNIT", "RELEASED", "SPECIFICATION");
        for (EligibleLine l : lines) {
            System.out.printf("%-5d %-16s %-30s %-8s %8d  %s%n", l.getLineNo(), l.getLotNo(),
                    cut(l.getItemName(), 30), l.getUnit(), l.getRelQty(), cut(l.getPackSpec(), 60));
        }
        EligibleLine target;
        while (true) {
            String s = ask("Line number (blank = cancel): ");
            if (s.isEmpty()) return;
            target = null;
            for (EligibleLine l : lines) if (String.valueOf(l.getLineNo()).equals(s)) target = l;
            if (target != null) break;
            System.out.println("Pick one of the line numbers shown.");
        }

        String hint = service.findAckRefHint(dispNo).orElse(null);

        // enter values; on a rule violation allow correcting instead of losing everything
        while (true) {
            System.out.println("\nAcknowledging " + target.getDispNo() + " line " + target.getLineNo() + ": "
                    + target.getRelQty() + " " + target.getUnit() + " of " + target.getItemName()
                    + " released " + SHOW.format(target.getRelease()) + " to " + target.getSiteName() + ".");
            LocalDateTime recvAt = askDateTime("Actual destination receipt date/time (yyyy-MM-dd HH:mm): ", null);
            LocalDateTime now = LocalDateTime.now().withNano(0);
            LocalDateTime recordAt = askDateTime("When is this being recorded? [Enter = now " + SHOW.format(now)
                    + "]: ", now);
            int recvQty = askInt("Quantity RECEIVED, including any damaged (0 to " + target.getRelQty()
                    + "; 0 means the destination counted none): ", null, 0, target.getRelQty());
            int dmgQty = askInt("Of those, how many were DAMAGED (0 to " + recvQty + "): ", null, 0, recvQty);
            String received = askRequired("Name of the person who received the goods: ");
            String ackRef = hint == null
                    ? askRequired("Acknowledgment reference (evidence): ")
                    : askWithDefault("Acknowledgment reference [Enter = " + hint + "]: ", hint);
            String remarks = ask("Remarks (optional, explain any shortage or damage; blank = none): ");

            System.out.println("\nSummary -> received " + recvQty + " " + target.getUnit() + " (" + dmgQty + " damaged, "
                    + (recvQty - dmgQty) + " received without damage); shortage = released - received = "
                    + (target.getRelQty() - recvQty) + ".");
            if (!yes("Save this FINAL acknowledgment? (y/N): ")) { System.out.println("Not saved."); return; }

            try {
                service.create(new Confirmation(target.getDispNo(), target.getLineNo(), recvAt, recordAt,
                        recvQty, dmgQty, received, ackRef, remarks));
                System.out.println("Saved. The dispatch state was updated automatically if this was its last open line.");
                return;
            } catch (StaleWriteException e) {
                throw e;
            } catch (ValidationException e) {
                System.out.println("\n! " + e.getMessage());
                if (!yes("Enter the values again? (y/N): ")) return;
            }
        }
    }

    private List<EligibleLine> findIgnoreCase(Map<String, List<EligibleLine>> m, String key) {
        for (Map.Entry<String, List<EligibleLine>> e : m.entrySet()) {
            if (e.getKey().equalsIgnoreCase(key)) return e.getValue();
        }
        return null;
    }

    // =============================================================================== 3. search

    private void searchAndList() throws SQLException, ValidationException {
        System.out.println("\nSearch acknowledgments. Press Enter to skip any filter.");
        String dispNo = ask("Dispatch number: ");
        Integer lineNo = dispNo.isEmpty() ? null : askOptionalInt("Line number (blank = any line): ");
        String siteNo = ask("Site number (e.g. ST-001): ");
        String lotNo = ask("Lot number: ");
        String itemCode = ask("Item code (e.g. IT-001): ");
        String ackRef = ask("Acknowledgment reference (part of it is fine): ");
        String receiver = ask("Receiving person (part of the name is fine): ");

        LocalDate from = askOptionalDate("First date (yyyy-MM-dd, blank = no start): ");
        LocalDate to = askOptionalDate("Last date  (yyyy-MM-dd, blank = no end): ");
        SearchCriteria.DateBasis basis = SearchCriteria.DateBasis.RECVAT;
        if (from != null || to != null) {
            System.out.println("Which date does the range apply to?");
            System.out.println("  1  Actual destination receipt time (RECVAT)");
            System.out.println("  2  Acknowledgment recording time (RECORDAT)");
            basis = askMenu("Choose [1]: ", 2, 1) == 2 ? SearchCriteria.DateBasis.RECORDAT : SearchCriteria.DateBasis.RECVAT;
        }

        List<ConfirmationRow> rows = service.search(new SearchCriteria(dispNo, lineNo, siteNo, lotNo, itemCode,
                ackRef, receiver, basis, from, to));
        if (rows.isEmpty()) {
            System.out.println("\nNo acknowledgments match. (A line with no acknowledgment is UNKNOWN, not zero. "
                    + "Option 1 lists those.)");
            return;
        }
        System.out.println("\n" + rows.size() + " acknowledgment(s), newest actual receipt first.");
        printRows(rows);
    }

    private void printRows(List<ConfirmationRow> rows) {
        String head = String.format("%-14s %-3s %-7s %-24s %-5s %6s %6s %5s %-16s %-16s %-18s %-14s",
                "DISPATCH", "LN", "SITE", "ITEM", "UNIT", "RELSD", "RECVD", "DMG", "RECEIVED AT", "RECORDED AT",
                "RECEIVER", "EVIDENCE");
        int shown = 0;
        while (shown < rows.size()) {
            System.out.println(head);
            int end = Math.min(rows.size(), shown + PAGE);
            for (ConfirmationRow r : rows.subList(shown, end)) {
                System.out.printf("%-14s %-3d %-7s %-24s %-5s %6d %6d %5d %-16s %-16s %-18s %-14s%n",
                        r.getDispNo(), r.getLineNo(), r.getSiteNo(), cut(r.getItemName(), 24), r.getUnit(),
                        r.getRelQty(), r.getRecvQty(), r.getDmgQty(), SHOW.format(r.getRecvAt()), SHOW.format(r.getRecordAt()),
                        cut(r.getReceived(), 18), cut(r.getAckRef(), 14));
            }
            shown = end;
            if (shown < rows.size()) {
                if (!yes("Showing " + shown + " of " + rows.size() + ". Show the next " + PAGE + "? (y/N): ")) return;
            }
        }
    }

    // =============================================================================== 4. open + correct

    private void openAndCorrect() throws SQLException, ValidationException {
        ConfirmationDetail d = askForDetail();
        if (d == null) return;
        printDetail(d);
        if (!yes("\nCorrect this acknowledgment? (y/N): ")) return;

        System.out.println("Press Enter to keep the value shown in [brackets]. Line identity cannot change.");
        LocalDateTime recvAt = askDateTime("Actual receipt date/time [" + SHOW.format(d.getRecvAt()) + "]: ", d.getRecvAt());
        LocalDateTime recordAt = askDateTime("Recording date/time [" + SHOW.format(d.getRecordAt()) + "]: ", d.getRecordAt());
        int recvQty = askInt("Quantity received incl. damaged [" + d.getRecvQty() + "] (0 to " + d.getRelQty() + "): ",
                d.getRecvQty(), 0, d.getRelQty());
        int dmgQty = askInt("Quantity damaged [" + d.getDmgQty() + "] (0 to " + recvQty + "): ",
                Math.min(d.getDmgQty(), recvQty), 0, recvQty);
        String received = askWithDefault("Receiving person [" + d.getReceived() + "]: ", d.getReceived());
        String ackRef = askWithDefault("Acknowledgment reference [" + d.getAckRef() + "]: ", d.getAckRef());
        String remarks = askWithDefault("Remarks [" + (d.getRemarks() == null ? "none" : d.getRemarks())
                + "] (type - to clear): ", d.getRemarks());
        if ("-".equals(remarks)) remarks = null;

        if (!yes("Save these corrections? (y/N): ")) { System.out.println("Not saved."); return; }
        service.update(d.toConfirmation(), new Confirmation(d.getDispNo(), d.getLineNo(), recvAt, recordAt,
                recvQty, dmgQty, received, ackRef, remarks));
        System.out.println("Corrections saved.");
    }

    private void printDetail(ConfirmationDetail d) {
        System.out.println("\n--- Acknowledgment " + d.getDispNo() + " line " + d.getLineNo() + " ---");
        System.out.println("Site            : " + d.getSiteNo() + "  " + d.getSiteName());
        System.out.println("Lot / item      : " + d.getLotNo() + "  /  " + d.getItemCode() + "  " + d.getItemName());
        System.out.println("Specification   : " + d.getPackSpec());
        System.out.println("Dispatch state  : " + d.getDispStat() + " (" + d.getDispType() + ")");
        System.out.println("Released        : " + d.getRelQty() + " " + d.getUnit() + " at " + SHOW.format(d.getRelease()));
        System.out.println("Received at     : " + SHOW.format(d.getRecvAt()) + "   (recorded " + SHOW.format(d.getRecordAt()) + ")");
        System.out.println("Received        : " + d.getRecvQty() + " " + d.getUnit() + " (includes damaged)  by " + d.getReceived());
        System.out.println("Damaged         : " + d.getDmgQty());
        System.out.println("Shortage        : " + d.getShortage() + "   (released - received)");
        System.out.println("Without damage  : " + d.getUndamaged() + "   (received - damaged)");
        System.out.println("Evidence ref    : " + d.getAckRef());
        System.out.println("Remarks         : " + (d.getRemarks() == null ? "(none)" : d.getRemarks()));
    }

    // =============================================================================== 5. delete

    private void deleteOne() throws SQLException, ValidationException {
        ConfirmationDetail d = askForDetail();
        if (d == null) return;
        printDetail(d);
        System.out.println("\nOnly delete an acknowledgment that was entered by mistake. Real discrepancy evidence "
                + "must be kept.\nDeleting does NOT restore warehouse stock or change the actual release. "
                + (d.getDispStat().equals("Confirmed")
                    ? "\nThis delivery is Confirmed; it will go back to Released (the line becomes UNKNOWN again)." : ""));
        String typed = ask("To confirm, type DELETE (anything else cancels): ");
        if (!typed.equals("DELETE")) { System.out.println("Cancelled. Nothing was deleted."); return; }
        service.delete(d.toConfirmation());
        System.out.println("Deleted. Dispatch state re-checked automatically.");
    }

    private ConfirmationDetail askForDetail() throws SQLException {
        String dispNo = ask("\nDispatch number (blank = cancel): ");
        if (dispNo.isEmpty()) return null;
        Integer line = askOptionalInt("Line number: ");
        if (line == null) return null;
        Optional<ConfirmationDetail> d = service.findDetail(dispNo, line);
        if (d.isEmpty()) {
            System.out.println("No acknowledgment exists for " + dispNo + " line " + line
                    + ". (No acknowledgment means the receipt is UNKNOWN, not zero.)");
            return null;
        }
        return d.get();
    }

    // =============================================================================== 6. report 4

    private void runReport4() throws SQLException, ValidationException {
        System.out.println("\nREPORT 4: Acknowledged Delivery Quantities by Site and Item");
        LocalDate from = askRequiredDate("First date (yyyy-MM-dd): ");
        LocalDate to = askRequiredDate("Last date  (yyyy-MM-dd): ");
        while (from.isAfter(to)) {
            System.out.println("The first date cannot be later than the last date. Enter the dates again.");
            from = askRequiredDate("First date (yyyy-MM-dd): ");
            to = askRequiredDate("Last date  (yyyy-MM-dd): ");
        }
        String site = ask("Site number (blank = all sites): ");
        while (!site.isEmpty() && !service.siteExists(site)) {
            site = ask("No such site. Site number (blank = all sites): ");
        }
        String item = ask("Item code (blank = all items): ");
        while (!item.isEmpty() && !service.itemExists(item)) {
            item = ask("No such item. Item code (blank = all items): ");
        }
        System.out.println("Category: 0 = all");
        for (int n = 0; n < CATEGORIES.length; n++) System.out.println("          " + (n + 1) + " = " + CATEGORIES[n]);
        int cat = askMenu("Choose [0]: ", CATEGORIES.length, 0);
        String category = cat == 0 ? "" : CATEGORIES[cat - 1];
        long min = askInt("Minimum received quantity per site+item group (whole number, 0 keeps everything) [0]: ",
                0, 0, Integer.MAX_VALUE);

        Report4Criteria crit = new Report4Criteria(from, to, site, item, category, min);
        List<Report4Row> rows = service.report4(crit);

        System.out.println("\n==================================================================================");
        System.out.println("Report 4: Acknowledged Delivery Quantities by Site and Item");
        System.out.println("Owner      : John Paul Jacla");
        System.out.println("Period     : " + from + " to " + to + " (inclusive)");
        System.out.println("Date basis : actual destination receipt time (RECVAT), not the recording time");
        System.out.println("Filters    : site=" + (site.isEmpty() ? "all" : site)
                + ", item=" + (item.isEmpty() ? "all" : item)
                + ", category=" + (category.isEmpty() ? "all" : category));
        System.out.println("Minimum    : " + min + " received per group");
        System.out.println("==================================================================================");
        if (rows.isEmpty()) {
            System.out.println("No acknowledged delivery lines match these choices. This is not a claim that nothing "
                    + "was released or received: lines with no acknowledgment are unknown, and warehouse pickups "
                    + "are not part of this report.");
            return;
        }
        System.out.printf("%-7s %-24s %-7s %-24s %-6s %5s %9s %9s %8s %9s %10s%n", "SITE", "SITE NAME", "ITEM",
                "ITEM NAME", "UNIT", "LINES", "RELEASED", "RECEIVED", "DAMAGED", "SHORTAGE", "UNDAMAGED");
        for (Report4Row r : rows) {
            System.out.printf("%-7s %-24s %-7s %-24s %-6s %5d %9d %9d %8d %9d %10d%n", r.getSiteNo(), cut(r.getSiteName(), 24),
                    r.getItemCode(), cut(r.getItemName(), 24), r.getUnit(), r.getAckLines(), r.getReleased(), r.getReceived(),
                    r.getDamaged(), r.getShortage(), r.getUndamaged());
        }
        System.out.println(rows.size() + " row(s).");
        System.out.println("Notes: RECEIVED includes damaged units. SHORTAGE = released - received. UNDAMAGED = received -"
                + " damaged.\n       RELEASED covers only the acknowledged lines in this report; it is not the total goods "
                + "released to the site.\n       Quantities are in each item's own unit and must not be added across different units.");
    }

    // =============================================================================== input helpers

    private String ask(String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine().trim() : "";
    }

    private String askRequired(String prompt) {
        while (true) {
            String s = ask(prompt);
            if (!s.isEmpty()) return s;
            System.out.println("This cannot be blank.");
        }
    }

    private String askWithDefault(String prompt, String def) {
        String s = ask(prompt);
        return s.isEmpty() ? def : s;
    }

    private boolean yes(String prompt) {
        String s = ask(prompt);
        return s.equalsIgnoreCase("y") || s.equalsIgnoreCase("yes");
    }

    /** Whole number between lo and hi. Enter returns def when def != null, otherwise it asks again. */
    private int askInt(String prompt, Integer def, int lo, int hi) {
        while (true) {
            String s = ask(prompt);
            if (s.isEmpty() && def != null) return def;
            try {
                int v = Integer.parseInt(s);
                if (v >= lo && v <= hi) return v;
            } catch (NumberFormatException ignored) { }
            System.out.println("Enter a whole number from " + lo + " to " + hi + ".");
        }
    }

    private Integer askOptionalInt(String prompt) {
        while (true) {
            String s = ask(prompt);
            if (s.isEmpty()) return null;
            try { return Integer.parseInt(s); } catch (NumberFormatException e) { System.out.println("Enter a whole number or leave blank."); }
        }
    }

    private int askMenu(String prompt, int max, int def) {
        while (true) {
            String s = ask(prompt);
            if (s.isEmpty()) return def;
            try {
                int v = Integer.parseInt(s);
                if (v >= (def == 0 ? 0 : 1) && v <= max) return v;
            } catch (NumberFormatException ignored) { }
            System.out.println("Choose one of the numbers shown.");
        }
    }

    private LocalDate askOptionalDate(String prompt) {
        while (true) {
            String s = ask(prompt);
            if (s.isEmpty()) return null;
            try { return LocalDate.parse(s); } catch (DateTimeParseException e) { System.out.println("Use the form yyyy-MM-dd, e.g. 2026-03-31."); }
        }
    }

    private LocalDate askRequiredDate(String prompt) {
        while (true) {
            LocalDate d = askOptionalDate(prompt);
            if (d != null) return d;
            System.out.println("A date is required.");
        }
    }

    private LocalDateTime askDateTime(String prompt, LocalDateTime def) {
        while (true) {
            String s = ask(prompt);
            if (s.isEmpty() && def != null) return def;
            for (DateTimeFormatter f : PARSE) {
                try { return LocalDateTime.parse(s, f); } catch (DateTimeParseException ignored) { }
            }
            System.out.println("Use the form yyyy-MM-dd HH:mm, e.g. 2026-03-31 14:30.");
        }
    }

    private static String cut(String s, int n) {
        if (s == null) return "";
        return s.length() <= n ? s : s.substring(0, n - 1) + "~";
    }
}
