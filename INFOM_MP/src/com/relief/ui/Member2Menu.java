package com.relief.ui;

import com.relief.model.Report2Row;
import com.relief.model.Site;
import com.relief.service.Member2Service;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

public class Member2Menu {
    private final Member2Service service = new Member2Service();
    private final Scanner sc;

    public Member2Menu() {
        this(new Scanner(System.in));
    }

    public Member2Menu(Scanner sc) {
        this.sc = sc;
    }

    public void showMenu() {
        while (true) {
            System.out.println("\n=== RECEIVING SITES & REPORT 2 (MEMBER 2) ===");
            System.out.println("1 - Register New Receiving Site");
            System.out.println("2 - Search / View Receiving Sites");
            System.out.println("3 - Update Receiving Site / Status");
            System.out.println("4 - Delete Receiving Site");
            System.out.println("5 - Report 2: Dispatch Planning Activity by Site");
            System.out.println("0 - Back to Main Menu");
            System.out.print("Select option: ");

            String choice = sc.nextLine().trim();
            try {
                switch (choice) {
                    case "1": handleAddSite(); break;
                    case "2": handleSearchSites(); break;
                    case "3": handleUpdateSite(); break;
                    case "4": handleDeleteSite(); break;
                    case "5": handleReport2(); break;
                    case "0": return;
                    default: System.out.println("Invalid choice.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private void handleAddSite() throws SQLException {
        System.out.print("Site Reference (e.g., SITE-001): ");
        String ref = sc.nextLine().trim();
        System.out.print("Site Name: ");
        String name = sc.nextLine().trim();

        String type = promptSiteType();
        System.out.print("Barangay Code: ");
        String brgyCode = sc.nextLine().trim();
        System.out.print("Barangay Name: ");
        String brgyName = sc.nextLine().trim();
        System.out.print("City Code: ");
        String cityCode = sc.nextLine().trim();
        System.out.print("City Name: ");
        String cityName = sc.nextLine().trim();
        System.out.print("Street Address: ");
        String address = sc.nextLine().trim();
        System.out.print("Contact Person: ");
        String contact = sc.nextLine().trim();
        System.out.print("Phone Number: ");
        String phone = sc.nextLine().trim();

        Site site = new Site(0, ref, name, type, brgyCode, brgyName, cityCode, cityName, address, contact, phone, "Active");
        if (service.addSite(site)) {
            System.out.println("Receiving site registered successfully.");
        }
    }

    private void handleSearchSites() throws SQLException {
        System.out.print("Keyword (ref, name, brgy, city, address, contact — or Enter for all): ");
        String kw = sc.nextLine().trim();
        System.out.print("Filter by Type (EvacCenter/HealthPost/CommunityKitchen/StagingHub or Enter for all): ");
        String type = sc.nextLine().trim();
        System.out.print("Filter by Status (Active/TemporaryClosed/Inactive or Enter for all): ");
        String stat = sc.nextLine().trim();

        List<Site> sites = service.searchSites(kw, type, stat);
        System.out.printf("%-10s | %-22s | %-16s | %-18s | %-15s%n", "REF", "NAME", "TYPE", "CITY", "STATUS");
        System.out.println("-".repeat(90));
        for (Site s : sites) {
            System.out.printf("%-10s | %-22s | %-16s | %-18s | %-15s%n",
                s.getSiteRef(), s.getSiteName(), s.getSiteType(), s.getCityName(), s.getSiteStat());
        }
    }

    private void handleUpdateSite() throws SQLException {
        System.out.print("Enter Site Reference to update: ");
        String ref = sc.nextLine().trim();
        Site original = service.getSiteByRef(ref);
        if (original == null) {
            System.out.println("Site not found.");
            return;
        }

        Site updated = new Site(
            original.getSiteId(), original.getSiteRef(), original.getSiteName(), original.getSiteType(),
            original.getBrgyCode(), original.getBrgyName(), original.getCityCode(), original.getCityName(),
            original.getAddress(), original.getContact(), original.getPhone(), original.getSiteStat()
        );

        System.out.print("New Site Name [" + original.getSiteName() + "]: ");
        String name = sc.nextLine().trim();
        if (!name.isEmpty()) updated.setSiteName(name);

        System.out.print("New Contact [" + original.getContact() + "]: ");
        String contact = sc.nextLine().trim();
        if (!contact.isEmpty()) updated.setContact(contact);

        System.out.print("New Phone [" + original.getPhone() + "]: ");
        String phone = sc.nextLine().trim();
        if (!phone.isEmpty()) updated.setPhone(phone);

        updated.setSiteStat(promptSiteStatus(original.getSiteStat()));

        if (service.updateSite(original, updated)) {
            System.out.println("Site updated successfully.");
        }
    }

    private void handleDeleteSite() throws SQLException {
        System.out.print("Enter Site Reference to delete: ");
        String ref = sc.nextLine().trim();
        Site site = service.getSiteByRef(ref);
        if (site == null) {
            System.out.println("Site not found.");
            return;
        }
        if (service.deleteSite(site.getSiteId())) {
            System.out.println("Site deleted successfully.");
        }
    }

    private void handleReport2() throws SQLException {
        System.out.print("Start Date (YYYY-MM-DD): ");
        LocalDate start = LocalDate.parse(sc.nextLine().trim());
        System.out.print("End Date (YYYY-MM-DD): ");
        LocalDate end = LocalDate.parse(sc.nextLine().trim());
        System.out.print("Site Status filter (Active/TemporaryClosed/Inactive or Enter for ALL): ");
        String stat = sc.nextLine().trim();
        System.out.print("Minimum Dispatch Count (e.g., 0): ");
        int minCount = Integer.parseInt(sc.nextLine().trim());

        List<Report2Row> rows = service.getDispatchPlanningReport(start, end, stat, minCount);
        System.out.printf("%-10s | %-20s | %-15s | %-8s | %-20s | %-20s%n",
            "REF", "SITE NAME", "STATUS", "COUNT", "EARLIEST CREATED", "LATEST CREATED");
        System.out.println("-".repeat(105));
        for (Report2Row r : rows) {
            System.out.printf("%-10s | %-20s | %-15s | %-8d | %-20s | %-20s%n",
                r.getSiteRef(), r.getSiteName(), r.getSiteStat(), r.getDispatchCount(),
                r.getEarliestCreated(), r.getLatestCreated());
        }
    }

    private String promptSiteType() {
        System.out.println("Select Site Type:");
        System.out.println("  1 - EvacCenter (Evacuation Center)");
        System.out.println("  2 - HealthPost (Barangay Health Post)");
        System.out.println("  3 - CommunityKitchen (Community Kitchen)");
        System.out.println("  4 - StagingHub (Local Staging Hub)");
        System.out.print("Choice: ");
        switch (sc.nextLine().trim()) {
            case "2": return "HealthPost";
            case "3": return "CommunityKitchen";
            case "4": return "StagingHub";
            default: return "EvacCenter";
        }
    }

    private String promptSiteStatus(String current) {
        System.out.println("Select Site Status (Current: " + current + "):");
        System.out.println("  1 - Active (Ready to receive dispatches)");
        System.out.println("  2 - TemporaryClosed (Hold new dispatches)");
        System.out.println("  3 - Inactive (Permanently closed)");
        System.out.print("Choice (or Enter to keep current): ");
        switch (sc.nextLine().trim()) {
            case "1": return "Active";
            case "2": return "TemporaryClosed";
            case "3": return "Inactive";
            default: return current;
        }
    }
}