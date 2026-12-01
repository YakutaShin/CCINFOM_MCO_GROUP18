package com.relief.service;

import com.relief.model.Dispatch;
import com.relief.model.DispatchLine;
import com.relief.model.Report3Row;
import com.relief.util.DatabaseUtil;
import com.relief.util.QueryUtil3;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Member3Service {
    private final DatabaseUtil databaseUtil = new DatabaseUtil();

    // =========================================================
    // 1. LOOKUP HELPERS (SITES & AVAILABLE LOTS)
    // =========================================================

    public void printActiveSites() throws SQLException {
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil3.listActiveSitesQuery());
             ResultSet rs = ps.executeQuery()) {
            System.out.println("\n--- Active Receiving Sites ---");
            while (rs.next()) {
                System.out.printf("Site: %-8s | %-38s | %-16s | %s%n",
                        rs.getString("site_no"),
                        rs.getString("sitename"),
                        rs.getString("sitetype"),
                        rs.getString("cityname"));
            }
        }
    }

    public void searchAvailableLots(String lotFilter, String itemFilter) throws SQLException {
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil3.searchAvailableLotsQuery())) {
            ps.setString(1, lotFilter);
            ps.setString(2, "%" + lotFilter + "%");
            ps.setString(3, itemFilter);
            ps.setString(4, "%" + itemFilter + "%");
            ps.setString(5, "%" + itemFilter + "%");

            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("\n--- Accepted Lots with Available Balance ---");
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.printf("Lot: %-14s | Item: %-6s (%-26s) | Avail: %4d / %4d %-6s | Recv: %s%n",
                            rs.getString("lot_no"),
                            rs.getString("itemcode"),
                            rs.getString("itemname"),
                            rs.getInt("available_qty"),
                            rs.getInt("qty"),
                            rs.getString("unit"),
                            rs.getTimestamp("received").toLocalDateTime());
                }
                if (!found) {
                    System.out.println("No lots with positive available stock matched your filter.");
                }
            }
        }
    }

    // =========================================================
    // 2. DISPATCH HEADER CRUD & CONTROLLED RELEASE
    // =========================================================

    public boolean createDispatch(Dispatch d) throws SQLException {
        if (d.getDispNo().length() > 24) {
            System.out.println("Error: disp_no exceeds 24 characters.");
            return false;
        }
        if (getDispatchByNo(d.getDispNo()) != null) {
            System.out.println("Error: Dispatch reference '" + d.getDispNo() + "' already exists.");
            return false;
        }
        if (!validateSiteActive(d.getSiteNo())) {
            return false;
        }
        if (!validateMethodFields(d)) {
            return false;
        }

        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil3.insertDispatchQuery())) {

            ps.setString(1, d.getDispNo());
            ps.setString(2, d.getSiteNo());
            ps.setString(3, d.getDispType());
            ps.setTimestamp(4, Timestamp.valueOf(d.getCreated()));
            ps.setTimestamp(5, Timestamp.valueOf(d.getPlanAt()));
            setNullableString(ps, 6, d.getVehicle());
            setNullableString(ps, 7, d.getCarrier());
            setNullableString(ps, 8, d.getPickupBy());
            setNullableString(ps, 9, d.getAuthRef());
            setNullableString(ps, 10, d.getRemarks());

            if (ps.executeUpdate() > 0) {
                System.out.println("Planned dispatch '" + d.getDispNo() + "' created successfully.");
                return true;
            }
            return false;
        }
    }

    public Dispatch getDispatchByNo(String dispNo) throws SQLException {
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil3.selectDispatchByNoQuery())) {
            ps.setString(1, dispNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapDispatch(rs);
                }
            }
        }
        return null;
    }

    public List<Dispatch> searchDispatches(String dispFilter, String siteFilter, String methodFilter,
                                           String statFilter, String dateBasis,
                                           LocalDate startDate, LocalDate endDate) throws SQLException {
        String basisCol = resolveDateBasisColumn(dateBasis);
        if ((startDate != null || endDate != null) && basisCol == null) {
            throw new IllegalArgumentException("Explicit date basis required: Created, Planned, or Release.");
        }
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date cannot be after end date.");
        }
        if (basisCol == null) {
            basisCol = "created"; // Safe fallback when no date filter is supplied
        }

        List<Dispatch> list = new ArrayList<>();
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil3.searchDispatchesQuery(basisCol))) {

            ps.setString(1, dispFilter);
            ps.setString(2, "%" + dispFilter + "%");
            ps.setString(3, siteFilter);
            ps.setString(4, siteFilter);
            ps.setString(5, methodFilter);
            ps.setString(6, methodFilter);
            ps.setString(7, statFilter);
            ps.setString(8, statFilter);

            if (startDate != null) {
                Timestamp sTs = Timestamp.valueOf(startDate.atStartOfDay());
                ps.setTimestamp(9, sTs);
                ps.setTimestamp(10, sTs);
            } else {
                ps.setNull(9, Types.TIMESTAMP);
                ps.setNull(10, Types.TIMESTAMP);
            }

            if (endDate != null) {
                Timestamp eTs = Timestamp.valueOf(endDate.plusDays(1).atStartOfDay());
                ps.setTimestamp(11, eTs);
                ps.setTimestamp(12, eTs);
            } else {
                ps.setNull(11, Types.TIMESTAMP);
                ps.setNull(12, Types.TIMESTAMP);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapDispatch(rs));
                }
            }
        }
        return list;
    }

    public void viewDispatchWithLines(String dispNo) throws SQLException {
        Dispatch d = getDispatchByNo(dispNo);
        if (d == null) {
            System.out.println("Dispatch not found: " + dispNo);
            return;
        }
        printDispatch(d, true);
        List<DispatchLine> lines = getLinesForDispatch(dispNo);
        System.out.println("  Dispatch Lines (Ordered by Sequence):");
        if (lines.isEmpty()) {
            System.out.println("   (No lines added yet)");
            return;
        }
        for (DispatchLine l : lines) {
            System.out.printf("   #%d | Lot: %-14s | Item: %-6s (%-25s) | Plan: %4d | Rel: %4d %-6s | Remarks: %s%n",
                    l.getLineNo(), l.getLotNo(), l.getItemCode(), l.getItemName(),
                    l.getPlanQty(), l.getRelQty(), l.getItemUnit(),
                    l.getRemarks() == null ? "-" : l.getRemarks());
        }
    }

    public boolean updateDispatchControlled(Dispatch updated) throws SQLException {
        Dispatch existing = getDispatchByNo(updated.getDispNo());
        if (existing == null) {
            System.out.println("Dispatch not found: " + updated.getDispNo());
            return false;
        }

        // Once Released or Confirmed, preserve identity, site, method, and timestamps; only allow remarks update
        if (!"Planned".equals(existing.getDispStat())) {
            try (Connection conn = databaseUtil.getConnection();
                 PreparedStatement ps = conn.prepareStatement(QueryUtil3.updateDispatchRemarksOnlyQuery())) {
                setNullableString(ps, 1, updated.getRemarks());
                ps.setString(2, updated.getDispNo());
                if (ps.executeUpdate() > 0) {
                    System.out.println("Dispatch is '" + existing.getDispStat() +
                            "'. Site, method, and timestamps preserved; remarks updated.");
                    return true;
                }
            }
            return false;
        }

        if (!validateSiteActive(updated.getSiteNo()) || !validateMethodFields(updated)) {
            return false;
        }

        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil3.updateDispatchPlannedHeaderQuery())) {
            ps.setString(1, updated.getSiteNo());
            ps.setString(2, updated.getDispType());
            ps.setTimestamp(3, Timestamp.valueOf(updated.getPlanAt()));
            setNullableString(ps, 4, updated.getVehicle());
            setNullableString(ps, 5, updated.getCarrier());
            setNullableString(ps, 6, updated.getPickupBy());
            setNullableString(ps, 7, updated.getAuthRef());
            setNullableString(ps, 8, updated.getRemarks());
            ps.setString(9, updated.getDispNo());

            if (ps.executeUpdate() > 0) {
                System.out.println("Planned dispatch updated successfully.");
                return true;
            }
            return false;
        }
    }

    public boolean cancelPlannedDispatch(String dispNo, String reason) throws SQLException {
        Dispatch existing = getDispatchByNo(dispNo);
        if (existing == null) {
            System.out.println("Dispatch not found: " + dispNo);
            return false;
        }
        if (!"Planned".equals(existing.getDispStat())) {
            System.out.println("Blocked: Only 'Planned' dispatches can be cancelled (current state: " +
                    existing.getDispStat() + "). Released goods cannot be erased by cancellation.");
            return false;
        }
        if (reason == null || reason.isBlank()) {
            System.out.println("Error: Cancellation remarks are required.");
            return false;
        }
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil3.cancelPlannedDispatchQuery())) {
            ps.setString(1, reason);
            ps.setString(2, dispNo);
            if (ps.executeUpdate() > 0) {
                System.out.println("Unissued dispatch '" + dispNo + "' marked as Cancelled (relqty remains 0).");
                return true;
            }
            return false;
        }
    }

    /**
     * Separate controlled action to perform the actual warehouse release:
     * Atomically locks all affected lots, rechecks available balances, validates bounds
     * and short-release remarks, and updates header + lines together.
     */
    public boolean executeActualRelease(String dispNo, LocalDateTime releaseTime,
                                        Map<Integer, Integer> lineReleaseQtys,
                                        Map<Integer, String> lineRemarks,
                                        String headerRemarks) throws SQLException {
        Dispatch d = getDispatchByNo(dispNo);
        if (d == null) {
            System.out.println("Dispatch not found: " + dispNo);
            return false;
        }
        if (!"Planned".equals(d.getDispStat())) {
            System.out.println("Blocked: Dispatch '" + dispNo + "' is already in state '" + d.getDispStat() + "'.");
            return false;
        }
        if (releaseTime.isBefore(d.getCreated())) {
            System.out.println("Error: Actual release timestamp cannot be earlier than creation timestamp (" +
                    d.getCreated() + ").");
            return false;
        }

        List<DispatchLine> lines = getLinesForDispatch(dispNo);
        if (lines.isEmpty()) {
            System.out.println("Blocked: Cannot release a dispatch with zero lines.");
            return false;
        }

        try (Connection conn = databaseUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int positiveLineCount = 0;

                for (DispatchLine line : lines) {
                    int relQty = lineReleaseQtys.getOrDefault(line.getLineNo(), 0);
                    String remark = lineRemarks.getOrDefault(line.getLineNo(), line.getRemarks());

                    if (relQty < 0 || relQty > line.getPlanQty()) {
                        throw new IllegalArgumentException("Line #" + line.getLineNo() +
                                ": relqty (" + relQty + ") must be between 0 and planqty (" + line.getPlanQty() + ").");
                    }
                    if (relQty < line.getPlanQty() && (remark == null || remark.isBlank())) {
                        throw new IllegalArgumentException("Line #" + line.getLineNo() +
                                ": Short release (" + relQty + " < " + line.getPlanQty() + ") requires an explanatory remark.");
                    }
                    if (relQty > 0) {
                        positiveLineCount++;
                        // Lock lot row and recheck available balance
                        try (PreparedStatement lockPs = conn.prepareStatement(QueryUtil3.lockReceiptLotForUpdateQuery())) {
                            lockPs.setString(1, line.getLotNo());
                            try (ResultSet rs = lockPs.executeQuery()) {
                                if (!rs.next()) {
                                    throw new IllegalArgumentException("Lot not found: " + line.getLotNo());
                                }
                                int acceptedQty = rs.getInt("qty");
                                LocalDateTime lotRecvTime = rs.getTimestamp("received").toLocalDateTime();
                                if (releaseTime.isBefore(lotRecvTime)) {
                                    throw new IllegalArgumentException("Line #" + line.getLineNo() +
                                            ": Release time (" + releaseTime + ") cannot precede lot receipt time (" + lotRecvTime + ").");
                                }

                                int alreadyReleased = getSumReleasedForLot(conn, line.getLotNo());
                                int available = acceptedQty - alreadyReleased;
                                if (relQty > available) {
                                    throw new IllegalArgumentException("Line #" + line.getLineNo() +
                                            " (Lot " + line.getLotNo() + "): Requested release " + relQty +
                                            " exceeds available stock " + available + ".");
                                }
                            }
                        }
                    }

                    try (PreparedStatement updLine = conn.prepareStatement(QueryUtil3.updateReleasedLineQtyQuery())) {
                        updLine.setInt(1, relQty);
                        setNullableString(updLine, 2, remark);
                        updLine.setString(3, dispNo);
                        updLine.setInt(4, line.getLineNo());
                        updLine.executeUpdate();
                    }
                }

                if (positiveLineCount == 0) {
                    throw new IllegalArgumentException("A released dispatch must have at least one line with positive released quantity.");
                }

                // WarehousePickup becomes Confirmed on authorized handover; Delivery becomes Released awaiting Member 4
                String nextState = "WarehousePickup".equals(d.getDispType()) ? "Confirmed" : "Released";
                String finalHeaderRemark = (headerRemarks != null && !headerRemarks.isBlank())
                        ? headerRemarks
                        : ("Confirmed".equals(nextState)
                            ? "Authorized collector acknowledged the warehouse handover."
                            : "Released quantities recorded; one or more destination acknowledgments remain outstanding.");

                try (PreparedStatement updHdr = conn.prepareStatement(QueryUtil3.finalizeDispatchReleaseHeaderQuery())) {
                    updHdr.setTimestamp(1, Timestamp.valueOf(releaseTime));
                    updHdr.setString(2, nextState);
                    updHdr.setString(3, finalHeaderRemark);
                    updHdr.setString(4, dispNo);
                    updHdr.executeUpdate();
                }

                conn.commit();
                System.out.println("Actual release saved atomically. Dispatch '" + dispNo + "' is now '" + nextState + "'.");
                return true;
            } catch (Exception e) {
                conn.rollback();
                System.out.println("Release aborted (rolled back): " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean deletePlannedDispatch(String dispNo) throws SQLException {
        Dispatch d = getDispatchByNo(dispNo);
        if (d == null) {
            System.out.println("Dispatch not found: " + dispNo);
            return false;
        }
        if (!"Planned".equals(d.getDispStat()) || d.getRelease() != null) {
            System.out.println("Deletion blocked: Only unissued 'Planned' dispatches can be deleted (current state: " +
                    d.getDispStat() + ").");
            return false;
        }

        try (Connection conn = databaseUtil.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement chkConf = conn.prepareStatement(QueryUtil3.countConfirmationsByDispatchQuery())) {
                    chkConf.setString(1, dispNo);
                    try (ResultSet rs = chkConf.executeQuery()) {
                        if (rs.next() && rs.getInt(1) > 0) {
                            throw new IllegalStateException("Dependent confirmations exist; deletion aborted.");
                        }
                    }
                }
                try (PreparedStatement delLines = conn.prepareStatement(QueryUtil3.deleteAllLinesForDispatchQuery());
                     PreparedStatement delHdr = conn.prepareStatement(QueryUtil3.deletePlannedDispatchQuery())) {
                    delLines.setString(1, dispNo);
                    int removedLines = delLines.executeUpdate();

                    delHdr.setString(1, dispNo);
                    delHdr.executeUpdate();

                    conn.commit();
                    System.out.println("Erroneous unissued plan '" + dispNo + "' and " +
                            removedLines + " supporting line(s) deleted.");
                    return true;
                }
            } catch (Exception e) {
                conn.rollback();
                System.out.println("Deletion failed: " + e.getMessage());
                return false;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    // =========================================================
    // 3. SUPPORTING DISPATCH LINES CRUD (PLANNED DISPATCHES)
    // =========================================================

    public List<DispatchLine> getLinesForDispatch(String dispNo) throws SQLException {
        List<DispatchLine> list = new ArrayList<>();
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil3.selectLinesByDispatchQuery())) {
            ps.setString(1, dispNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DispatchLine l = new DispatchLine(
                            rs.getString("disp_no"),
                            rs.getInt("line_no"),
                            rs.getString("lot_no"),
                            rs.getInt("planqty"),
                            rs.getInt("relqty"),
                            rs.getString("remarks")
                    );
                    l.setItemCode(rs.getString("itemcode"));
                    l.setItemName(rs.getString("itemname"));
                    l.setItemUnit(rs.getString("item_unit"));
                    list.add(l);
                }
            }
        }
        return list;
    }

    public boolean addDispatchLine(String dispNo, String lotNo, int planQty, String remarks) throws SQLException {
        Dispatch d = getDispatchByNo(dispNo);
        if (d == null) {
            System.out.println("Dispatch not found: " + dispNo);
            return false;
        }
        if (!"Planned".equals(d.getDispStat())) {
            System.out.println("Blocked: Cannot add lines once dispatch is '" + d.getDispStat() + "'.");
            return false;
        }
        if (planQty <= 0) {
            System.out.println("Error: Planned quantity must be positive.");
            return false;
        }

        try (Connection conn = databaseUtil.getConnection()) {
            // Verify lot exists and has positive current availability
            int avail = getLotAvailableQty(conn, lotNo);
            if (avail < 0) {
                System.out.println("Error: Lot '" + lotNo + "' does not exist.");
                return false;
            }
            if (avail == 0) {
                System.out.println("Error: Lot '" + lotNo + "' has 0 available stock.");
                return false;
            }
            if (planQty > avail) {
                System.out.println("Warning: Planned quantity (" + planQty +
                        ") exceeds current available stock (" + avail + "). Planning does not reserve stock; short release may occur later.");
            }

            try (PreparedStatement dupPs = conn.prepareStatement(QueryUtil3.checkDuplicateLotInDispatchQuery())) {
                dupPs.setString(1, dispNo);
                dupPs.setString(2, lotNo);
                try (ResultSet rs = dupPs.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        System.out.println("Error: Lot '" + lotNo + "' is already on a line in this dispatch.");
                        return false;
                    }
                }
            }

            int nextLineNo = 1;
            try (PreparedStatement maxPs = conn.prepareStatement(QueryUtil3.selectNextLineNoQuery())) {
                maxPs.setString(1, dispNo);
                try (ResultSet rs = maxPs.executeQuery()) {
                    if (rs.next()) nextLineNo = rs.getInt(1);
                }
            }

            try (PreparedStatement insPs = conn.prepareStatement(QueryUtil3.insertDispatchLineQuery())) {
                insPs.setString(1, dispNo);
                insPs.setInt(2, nextLineNo);
                insPs.setString(3, lotNo);
                insPs.setInt(4, planQty);
                setNullableString(insPs, 5, remarks);
                if (insPs.executeUpdate() > 0) {
                    System.out.println("Added line #" + nextLineNo + " (" + lotNo + ", plan=" + planQty + ").");
                    return true;
                }
            }
        }
        return false;
    }

    public boolean updatePlannedLine(String dispNo, int lineNo, String newLotNo, int newPlanQty, String newRemarks) throws SQLException {
        Dispatch d = getDispatchByNo(dispNo);
        if (d == null || !"Planned".equals(d.getDispStat())) {
            System.out.println("Blocked: Lines can only be edited while dispatch is 'Planned'.");
            return false;
        }
        if (newPlanQty <= 0) {
            System.out.println("Error: Planned quantity must be positive.");
            return false;
        }
        try (Connection conn = databaseUtil.getConnection()) {
            if (getLotAvailableQty(conn, newLotNo) < 0) {
                System.out.println("Error: Lot '" + newLotNo + "' does not exist.");
                return false;
            }
            try (PreparedStatement ps = conn.prepareStatement(QueryUtil3.updatePlannedLineQuery())) {
                ps.setString(1, newLotNo);
                ps.setInt(2, newPlanQty);
                setNullableString(ps, 3, newRemarks);
                ps.setString(4, dispNo);
                ps.setInt(5, lineNo);
                if (ps.executeUpdate() > 0) {
                    System.out.println("Line #" + lineNo + " updated.");
                    return true;
                }
                System.out.println("Line #" + lineNo + " not found in " + dispNo + ".");
                return false;
            }
        }
    }

    public boolean deletePlannedLine(String dispNo, int lineNo) throws SQLException {
        Dispatch d = getDispatchByNo(dispNo);
        if (d == null || !"Planned".equals(d.getDispStat())) {
            System.out.println("Blocked: Lines can only be removed while dispatch is 'Planned'.");
            return false;
        }
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil3.deleteSingleDispatchLineQuery())) {
            ps.setString(1, dispNo);
            ps.setInt(2, lineNo);
            if (ps.executeUpdate() > 0) {
                System.out.println("Line #" + lineNo + " removed from " + dispNo + ".");
                return true;
            }
            System.out.println("Line #" + lineNo + " not found.");
            return false;
        }
    }

    // =========================================================
    // 4. REPORT 3: ACTUAL RELEASED QUANTITIES BY ITEM & METHOD
    // =========================================================

    public List<Report3Row> generateReport3(LocalDate startDate, LocalDate endDate,
                                            String itemCodeFilter, String categoryFilter,
                                            String methodFilter, String siteFilter,
                                            int minGroupQty) throws SQLException {
        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Invalid date range: start date must be on or before end date.");
        }
        if (minGroupQty < 0) {
            throw new IllegalArgumentException("Minimum group quantity must be nonnegative.");
        }

        List<Report3Row> rows = new ArrayList<>();
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil3.report3ReleasedByItemAndMethodQuery())) {

            Timestamp startInclusive = Timestamp.valueOf(startDate.atStartOfDay());
            Timestamp endExclusive = Timestamp.valueOf(endDate.plusDays(1).atStartOfDay());

            ps.setTimestamp(1, startInclusive);
            ps.setTimestamp(2, endExclusive);
            ps.setString(3, itemCodeFilter);
            ps.setString(4, itemCodeFilter);
            ps.setString(5, categoryFilter);
            ps.setString(6, categoryFilter);
            ps.setString(7, methodFilter);
            ps.setString(8, methodFilter);
            ps.setString(9, siteFilter);
            ps.setString(10, siteFilter);
            ps.setInt(11, minGroupQty);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Report3Row(
                            rs.getString("itemcode"),
                            rs.getString("itemname"),
                            rs.getString("unit"),
                            rs.getString("disptype"),
                            rs.getInt("positive_line_count"),
                            rs.getInt("distinct_dispatch_count"),
                            rs.getInt("distinct_lot_count"),
                            rs.getInt("total_released_qty")
                    ));
                }
            }
        }
        return rows;
    }

    // =========================================================
    // VALIDATION, MAPPING & CONSOLE PRINTERS
    // =========================================================

    private boolean validateSiteActive(String siteNo) throws SQLException {
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil3.selectSiteByNoQuery())) {
            ps.setString(1, siteNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    System.out.println("Error: Receiving site '" + siteNo + "' does not exist.");
                    return false;
                }
                String stat = rs.getString("sitestat");
                if (!"Active".equals(stat)) {
                    System.out.println("Error: Site '" + siteNo + "' is currently '" + stat + "' and cannot receive new dispatches.");
                    return false;
                }
                return true;
            }
        }
    }

    private boolean validateMethodFields(Dispatch d) {
        if ("Delivery".equals(d.getDispType())) {
            if (isBlank(d.getVehicle()) || isBlank(d.getCarrier())) {
                System.out.println("Error: Delivery requires both Vehicle and Carrier.");
                return false;
            }
            d.setPickupBy(null);
            d.setAuthRef(null);
            return true;
        } else if ("WarehousePickup".equals(d.getDispType())) {
            if (isBlank(d.getPickupBy()) || isBlank(d.getAuthRef())) {
                System.out.println("Error: WarehousePickup requires both Authorized Representative (pickupby) and Authorization Ref (authref).");
                return false;
            }
            d.setVehicle(null);
            d.setCarrier(null);
            return true;
        }
        System.out.println("Error: Invalid dispatch method: " + d.getDispType());
        return false;
    }

    private int getLotAvailableQty(Connection conn, String lotNo) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT `qty` FROM `receipts` WHERE `lot_no` = ?")) {
            ps.setString(1, lotNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return -1;
                int qty = rs.getInt("qty");
                return qty - getSumReleasedForLot(conn, lotNo);
            }
        }
    }

    private int getSumReleasedForLot(Connection conn, String lotNo) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(QueryUtil3.sumReleasedQtyForLotQuery())) {
            ps.setString(1, lotNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private String resolveDateBasisColumn(String basis) {
        if (basis == null || basis.isBlank()) return null;
        switch (basis.trim().toLowerCase()) {
            case "created": return "created";
            case "planned":
            case "planat": return "planat";
            case "release":
            case "released": return "release";
            default: return null;
        }
    }

    private Dispatch mapDispatch(ResultSet rs) throws SQLException {
        Timestamp relTs = rs.getTimestamp("release");
        Dispatch d = new Dispatch(
                rs.getString("disp_no"),
                rs.getString("site_no"),
                rs.getString("disptype"),
                rs.getTimestamp("created").toLocalDateTime(),
                rs.getTimestamp("planat").toLocalDateTime(),
                relTs == null ? null : relTs.toLocalDateTime(),
                rs.getString("dispstat"),
                rs.getString("vehicle"),
                rs.getString("carrier"),
                rs.getString("pickupby"),
                rs.getString("authref"),
                rs.getString("remarks")
        );
        d.setSiteName(rs.getString("sitename"));
        return d;
    }

    public void printDispatch(Dispatch d, boolean fullDetail) {
        System.out.printf("Disp: %-13s | Site: %-6s (%-28s) | Method: %-15s | Plan: %-16s | Rel: %-16s | State: %s%n",
                d.getDispNo(), d.getSiteNo(), d.getSiteName(), d.getDispType(),
                d.getPlanAt(), d.getRelease() == null ? "UNRELEASED" : d.getRelease().toString(), d.getDispStat());
        if (fullDetail) {
            if ("Delivery".equals(d.getDispType())) {
                System.out.printf("   -> Vehicle: %s | Carrier: %s | Created: %s | Remarks: %s%n",
                        d.getVehicle(), d.getCarrier(), d.getCreated(), d.getRemarks() == null ? "-" : d.getRemarks());
            } else {
                System.out.printf("   -> Pickup By: %s | Auth Ref: %s | Created: %s | Remarks: %s%n",
                        d.getPickupBy(), d.getAuthRef(), d.getCreated(), d.getRemarks() == null ? "-" : d.getRemarks());
            }
        }
    }

    private void setNullableString(PreparedStatement ps, int index, String val) throws SQLException {
        if (val == null || val.isBlank()) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, val);
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}