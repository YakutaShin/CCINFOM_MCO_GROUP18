package com.relief.service;

import com.relief.model.Item;
import com.relief.model.Receipt;
import com.relief.model.Report1Row;
import com.relief.util.DatabaseUtil;
import com.relief.util.QueryUtil;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Member1Service {
    private final DatabaseUtil databaseUtil = new DatabaseUtil();

    // =========================================================
    // 1. ITEM REGISTER OPERATIONS
    // =========================================================

    public boolean createItem(Item item) throws SQLException {
        if (item.getItemCode().length() > 16) {
            System.out.println("Error: itemcode exceeds 16 characters.");
            return false;
        }
        if (getItemByCode(item.getItemCode()) != null) {
            System.out.println("Error: Item code '" + item.getItemCode() + "' already exists.");
            return false;
        }
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil.insertItemQuery())) {

            ps.setString(1, item.getItemCode());
            ps.setString(2, item.getItemName());
            ps.setString(3, item.getCategory());
            ps.setString(4, item.getUnit());
            ps.setString(5, item.getPackSpec());
            ps.setString(6, item.getItemStat());
            ps.setDate(7, Date.valueOf(item.getRegDate()));

            if (ps.executeUpdate() > 0) {
                System.out.println("Item created successfully.");
                warnSimilarItems(conn, item.getItemCode(), item.getItemName());
                return true;
            }
            return false;
        }
    }

    public Item getItemByCode(String itemCode) throws SQLException {
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil.selectItemByCodeQuery())) {
            ps.setString(1, itemCode);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapItem(rs);
                }
            }
        }
        return null;
    }

    public List<Item> searchItems(String codeFilter, String nameFilter, String categoryFilter,
                                  String unitFilter, String statFilter) throws SQLException {
        List<Item> results = new ArrayList<>();
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil.searchItemsQuery())) {

            ps.setString(1, codeFilter);
            ps.setString(2, "%" + codeFilter + "%");
            ps.setString(3, nameFilter);
            ps.setString(4, "%" + nameFilter + "%");
            ps.setString(5, categoryFilter);
            ps.setString(6, categoryFilter);
            ps.setString(7, unitFilter);
            ps.setString(8, unitFilter);
            ps.setString(9, statFilter);
            ps.setString(10, statFilter);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapItem(rs));
                }
            }
        }
        return results;
    }

    public void viewItemDetailsWithReceipts(String itemCode) throws SQLException {
        Item item = getItemByCode(itemCode);
        if (item == null) {
            System.out.println("No item found for code: " + itemCode);
            return;
        }
        printItem(item);
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil.selectReceiptRefsByItemQuery())) {
            ps.setString(1, itemCode);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println("  Associated Accepted Lots:");
                boolean hasLots = false;
                while (rs.next()) {
                    hasLots = true;
                    System.out.printf("   - Lot: %s | Doc: %s | Received: %s | Qty: %d %s | Source Type: %s%n",
                            rs.getString("lot_no"),
                            rs.getString("recvref"),
                            rs.getTimestamp("received").toLocalDateTime(),
                            rs.getInt("qty"),
                            item.getUnit(),
                            rs.getString("srctype"));
                }
                if (!hasLots) {
                    System.out.println("   (None recorded yet)");
                }
            }
            warnSimilarItems(conn, item.getItemCode(), item.getItemName());
        }
    }

    public boolean updateItem(Item updated) throws SQLException {
        Item existing = getItemByCode(updated.getItemCode());
        if (existing == null) {
            System.out.println("Item not found: " + updated.getItemCode());
            return false;
        }
        int receiptCount = countReceiptsForItem(updated.getItemCode());
        if (receiptCount > 0 && !existing.getUnit().equalsIgnoreCase(updated.getUnit())) {
            System.out.println("Blocked: Cannot change counting unit because " + receiptCount +
                    " lot(s) already reference this item. Register a new item code instead.");
            return false;
        }
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil.updateItemQuery())) {

            ps.setString(1, updated.getItemName());
            ps.setString(2, updated.getCategory());
            ps.setString(3, updated.getUnit());
            ps.setString(4, updated.getPackSpec());
            ps.setString(5, updated.getItemStat());
            ps.setString(6, updated.getItemCode());

            if (ps.executeUpdate() > 0) {
                System.out.println("Item updated successfully (existing lot & release history preserved).");
                return true;
            }
            return false;
        }
    }

    public boolean deleteItem(String itemCode) throws SQLException {
        if (getItemByCode(itemCode) == null) {
            System.out.println("Item not found: " + itemCode);
            return false;
        }
        int receiptCount = countReceiptsForItem(itemCode);
        if (receiptCount > 0) {
            System.out.println("Deletion blocked: Item '" + itemCode + "' has " + receiptCount +
                    " recorded lot(s). Mark it as 'Discontinued' instead.");
            return false;
        }
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil.deleteItemQuery())) {
            ps.setString(1, itemCode);
            if (ps.executeUpdate() > 0) {
                System.out.println("Erroneous unreferenced item deleted.");
                return true;
            }
            return false;
        }
    }

    private int countReceiptsForItem(String itemCode) throws SQLException {
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil.countReceiptsByItemQuery())) {
            ps.setString(1, itemCode);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void warnSimilarItems(Connection conn, String code, String name) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(QueryUtil.findSimilarItemsQuery())) {
            ps.setString(1, code);
            ps.setString(2, "%" + name + "%");
            try (ResultSet rs = ps.executeQuery()) {
                boolean headerShown = false;
                while (rs.next()) {
                    if (!headerShown) {
                        System.out.println("  Note - Similar item descriptions exist (kept separate by pack spec):");
                        headerShown = true;
                    }
                    System.out.printf("   * %s | %s | Spec: %s | State: %s%n",
                            rs.getString("itemcode"),
                            rs.getString("itemname"),
                            rs.getString("packspec"),
                            rs.getString("itemstat"));
                }
            }
        }
    }

    // =========================================================
    // 2. SUPPORTING WAREHOUSE RECEIPT / LOT OPERATIONS
    // =========================================================

    public boolean createReceiptLot(Receipt receipt) throws SQLException {
        if (receipt.getQty() <= 0) {
            System.out.println("Error: Accepted quantity must be positive.");
            return false;
        }
        if (receipt.getLotNo().length() > 24 || receipt.getRecvRef().length() > 32) {
            System.out.println("Error: lot_no (max 24) or recvref (max 32) exceeds column length.");
            return false;
        }
        Item item = getItemByCode(receipt.getItemCode());
        if (item == null) {
            System.out.println("Error: Item code '" + receipt.getItemCode() + "' does not exist.");
            return false;
        }
        if ("Discontinued".equalsIgnoreCase(item.getItemStat())) {
            System.out.println("Error: Item '" + receipt.getItemCode() + "' is Discontinued and cannot accept new lots.");
            return false;
        }
        if (getReceiptByLot(receipt.getLotNo()) != null) {
            System.out.println("Error: Lot reference '" + receipt.getLotNo() + "' already exists.");
            return false;
        }

        try (Connection conn = databaseUtil.getConnection()) {
            try (PreparedStatement checkDoc = conn.prepareStatement(QueryUtil.selectDocHeaderConsistencyQuery())) {
                checkDoc.setString(1, receipt.getRecvRef());
                try (ResultSet rs = checkDoc.executeQuery()) {
                    if (rs.next()) {
                        String docSource = rs.getString("source");
                        String docSrcType = rs.getString("srctype");
                        LocalDateTime docReceived = rs.getTimestamp("received").toLocalDateTime();

                        if (!docSource.equals(receipt.getSource()) ||
                            !docSrcType.equals(receipt.getSrcType()) ||
                            !docReceived.equals(receipt.getReceived())) {
                            System.out.println("Error: Receipt document '" + receipt.getRecvRef() +
                                    "' already exists with source='" + docSource + "', srctype='" + docSrcType +
                                    "', received='" + docReceived + "'. All lots under one receipt must match.");
                            return false;
                        }
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement(QueryUtil.insertReceiptQuery())) {
                ps.setString(1, receipt.getLotNo());
                ps.setString(2, receipt.getRecvRef());
                ps.setString(3, receipt.getItemCode());
                ps.setTimestamp(4, Timestamp.valueOf(receipt.getReceived()));
                ps.setString(5, receipt.getSource());
                ps.setString(6, receipt.getSrcType());
                ps.setInt(7, receipt.getQty());
                ps.setString(8, receipt.getRecvBy());
                if (receipt.getRemarks() == null || receipt.getRemarks().isBlank()) {
                    ps.setNull(9, Types.VARCHAR);
                } else {
                    ps.setString(9, receipt.getRemarks());
                }

                if (ps.executeUpdate() > 0) {
                    System.out.println("Accepted lot recorded successfully.");
                    return true;
                }
            }
        }
        return false;
    }

    public Receipt getReceiptByLot(String lotNo) throws SQLException {
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil.selectReceiptByLotQuery())) {
            ps.setString(1, lotNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapReceipt(rs);
                }
            }
        }
        return null;
    }

    public List<Receipt> searchReceipts(String lotFilter, String docFilter, String itemFilter,
                                        String sourceFilter, String srcTypeFilter, String recvByFilter,
                                        LocalDate startDate, LocalDate endDate) throws SQLException {
        List<Receipt> list = new ArrayList<>();
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil.searchReceiptsQuery())) {

            ps.setString(1, lotFilter);
            ps.setString(2, "%" + lotFilter + "%");
            ps.setString(3, docFilter);
            ps.setString(4, "%" + docFilter + "%");
            ps.setString(5, itemFilter);
            ps.setString(6, "%" + itemFilter + "%");
            ps.setString(7, sourceFilter);
            ps.setString(8, "%" + sourceFilter + "%");
            ps.setString(9, srcTypeFilter);
            ps.setString(10, srcTypeFilter);
            ps.setString(11, recvByFilter);
            ps.setString(12, "%" + recvByFilter + "%");

            if (startDate != null) {
                Timestamp startTs = Timestamp.valueOf(startDate.atStartOfDay());
                ps.setTimestamp(13, startTs);
                ps.setTimestamp(14, startTs);
            } else {
                ps.setNull(13, Types.TIMESTAMP);
                ps.setNull(14, Types.TIMESTAMP);
            }

            if (endDate != null) {
                Timestamp endExclusiveTs = Timestamp.valueOf(endDate.plusDays(1).atStartOfDay());
                ps.setTimestamp(15, endExclusiveTs);
                ps.setTimestamp(16, endExclusiveTs);
            } else {
                ps.setNull(15, Types.TIMESTAMP);
                ps.setNull(16, Types.TIMESTAMP);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapReceipt(rs));
                }
            }
        }
        return list;
    }

    public boolean updateReceiptControlled(String lotNo, int newQty, String newRecvBy, String newRemarks,
                                           String newSource, String newSrcType, LocalDateTime newReceived) throws SQLException {
        Receipt existing = getReceiptByLot(lotNo);
        if (existing == null) {
            System.out.println("Lot not found: " + lotNo);
            return false;
        }
        if (newQty <= 0) {
            System.out.println("Error: Accepted quantity must be positive.");
            return false;
        }
        if (newQty < existing.getReleasedQty()) {
            System.out.println("Blocked: New accepted quantity (" + newQty +
                    ") cannot be less than already released quantity (" + existing.getReleasedQty() + ").");
            return false;
        }

        try (Connection conn = databaseUtil.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psLot = conn.prepareStatement(QueryUtil.updateReceiptLotQuery());
                 PreparedStatement psDoc = conn.prepareStatement(QueryUtil.syncSharedReceiptDocFactsQuery())) {

                psLot.setInt(1, newQty);
                psLot.setString(2, newRecvBy);
                if (newRemarks == null || newRemarks.isBlank()) {
                    psLot.setNull(3, Types.VARCHAR);
                } else {
                    psLot.setString(3, newRemarks);
                }
                psLot.setString(4, lotNo);
                psLot.executeUpdate();

                psDoc.setString(1, newSource);
                psDoc.setString(2, newSrcType);
                psDoc.setTimestamp(3, Timestamp.valueOf(newReceived));
                psDoc.setString(4, existing.getRecvRef());
                int syncedRows = psDoc.executeUpdate();

                conn.commit();
                System.out.println("Lot updated and shared receipt document facts synchronized across " +
                        syncedRows + " lot(s) under " + existing.getRecvRef() + ".");
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean deleteReceiptLot(String lotNo) throws SQLException {
        if (getReceiptByLot(lotNo) == null) {
            System.out.println("Lot not found: " + lotNo);
            return false;
        }
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement checkPs = conn.prepareStatement(QueryUtil.countDispatchLinesByLotQuery())) {
            checkPs.setString(1, lotNo);
            try (ResultSet rs = checkPs.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    System.out.println("Deletion blocked: Lot '" + lotNo +
                            "' is referenced by existing dispatch line(s).");
                    return false;
                }
            }
            try (PreparedStatement delPs = conn.prepareStatement(QueryUtil.deleteReceiptQuery())) {
                delPs.setString(1, lotNo);
                if (delPs.executeUpdate() > 0) {
                    System.out.println("Erroneous unreferenced lot deleted.");
                    return true;
                }
            }
        }
        return false;
    }

    // =========================================================
    // 3. REPORT 1: ACCEPTED RECEIPT ACTIVITY BY ITEM
    // =========================================================

    public List<Report1Row> generateReport1(LocalDate startDate, LocalDate endDate,
                                            String itemCodeFilter, String categoryFilter,
                                            String srcTypeFilter, int minLotCount) throws SQLException {
        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Invalid date range: start date must be on or before end date.");
        }
        if (minLotCount < 0) {
            throw new IllegalArgumentException("Minimum lot count must be nonnegative.");
        }

        List<Report1Row> rows = new ArrayList<>();
        try (Connection conn = databaseUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(QueryUtil.report1AcceptedActivityQuery())) {

            Timestamp startInclusive = Timestamp.valueOf(startDate.atStartOfDay());
            Timestamp endExclusive = Timestamp.valueOf(endDate.plusDays(1).atStartOfDay());

            ps.setTimestamp(1, startInclusive);
            ps.setTimestamp(2, endExclusive);
            ps.setString(3, srcTypeFilter);
            ps.setString(4, srcTypeFilter);
            ps.setDate(5, Date.valueOf(endDate));
            ps.setString(6, itemCodeFilter);
            ps.setString(7, itemCodeFilter);
            ps.setString(8, categoryFilter);
            ps.setString(9, categoryFilter);
            ps.setInt(10, minLotCount);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Report1Row(
                            rs.getString("itemcode"),
                            rs.getString("itemname"),
                            rs.getString("category"),
                            rs.getString("unit"),
                            rs.getString("itemstat"),
                            rs.getInt("lot_count"),
                            rs.getInt("doc_count"),
                            rs.getInt("accepted_qty")
                    ));
                }
            }
        }
        return rows;
    }

    // =========================================================
    // HELPER MAPPERS & CONSOLE PRINTERS
    // =========================================================

    private Item mapItem(ResultSet rs) throws SQLException {
        return new Item(
                rs.getString("itemcode"),
                rs.getString("itemname"),
                rs.getString("category"),
                rs.getString("unit"),
                rs.getString("packspec"),
                rs.getString("itemstat"),
                rs.getDate("regdate").toLocalDate()
        );
    }

    private Receipt mapReceipt(ResultSet rs) throws SQLException {
        Receipt r = new Receipt(
                rs.getString("lot_no"),
                rs.getString("recvref"),
                rs.getString("itemcode"),
                rs.getTimestamp("received").toLocalDateTime(),
                rs.getString("source"),
                rs.getString("srctype"),
                rs.getInt("qty"),
                rs.getString("recvby"),
                rs.getString("remarks")
        );
        r.setItemUnit(rs.getString("item_unit"));
        r.setReleasedQty(rs.getInt("released_qty"));
        return r;
    }

    public void printItem(Item item) {
        System.out.printf("Code: %-10s | Name: %-30s | Cat: %-10s | Unit: %-7s | State: %-12s | Reg: %s | Spec: %s%n",
                item.getItemCode(), item.getItemName(), item.getCategory(),
                item.getUnit(), item.getItemStat(), item.getRegDate(), item.getPackSpec());
    }

    public void printReceipt(Receipt r, boolean includeCurrentBalance) {
        System.out.printf("Lot: %-14s | Doc: %-13s | Item: %-7s | Received: %-19s | Qty: %d %s | Source: %s (%s) | By: %s%n",
                r.getLotNo(), r.getRecvRef(), r.getItemCode(), r.getReceived(),
                r.getQty(), r.getItemUnit(), r.getSource(), r.getSrcType(), r.getRecvBy());
        if (includeCurrentBalance) {
            int available = r.getQty() - r.getReleasedQty();
            System.out.printf("   -> Current Lot Balance (Accepted %d - Released %d): %d %s | Remarks: %s%n",
                    r.getQty(), r.getReleasedQty(), available, r.getItemUnit(),
                    r.getRemarks() == null ? "(None)" : r.getRemarks());
        }
    }
}