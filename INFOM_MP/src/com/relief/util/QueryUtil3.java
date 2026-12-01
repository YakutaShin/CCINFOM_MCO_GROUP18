package com.relief.util;

public class QueryUtil3 {

    // --- SITE & LOT LOOKUP HELPERS ---
    public static String selectSiteByNoQuery() {
        return "SELECT `site_no`, `sitename`, `sitetype`, `sitestat` FROM `sites` WHERE `site_no` = ?";
    }

    public static String listActiveSitesQuery() {
        return "SELECT `site_no`, `sitename`, `sitetype`, `cityname`, `sitestat` " +
               "FROM `sites` WHERE `sitestat` = 'Active' ORDER BY `cityname` ASC, `sitename` ASC";
    }

    public static String searchAvailableLotsQuery() {
        return "SELECT r.`lot_no`, r.`recvref`, r.`itemcode`, i.`itemname`, i.`unit`, i.`packspec`, " +
               "       r.`received`, r.`qty`, " +
               "       (r.`qty` - COALESCE((SELECT SUM(dl.`relqty`) FROM `dispatchlines` dl WHERE dl.`lot_no` = r.`lot_no`), 0)) AS available_qty " +
               "FROM `receipts` r " +
               "JOIN `items` i ON r.`itemcode` = i.`itemcode` " +
               "WHERE (? = '' OR r.`lot_no` LIKE ?) " +
               "  AND (? = '' OR r.`itemcode` LIKE ? OR i.`itemname` LIKE ?) " +
               "HAVING available_qty > 0 " +
               "ORDER BY r.`received` ASC, r.`lot_no` ASC";
    }

    // --- DISPATCH HEADER QUERIES ---
    public static String insertDispatchQuery() {
        return "INSERT INTO `dispatches` (`disp_no`, `site_no`, `disptype`, `created`, `planat`, `release`, `dispstat`, " +
               "                          `vehicle`, `carrier`, `pickupby`, `authref`, `remarks`) " +
               "VALUES (?, ?, ?, ?, ?, NULL, 'Planned', ?, ?, ?, ?, ?)";
    }

    public static String selectDispatchByNoQuery() {
        return "SELECT d.*, s.`sitename` " +
               "FROM `dispatches` d " +
               "JOIN `sites` s ON d.`site_no` = s.`site_no` " +
               "WHERE d.`disp_no` = ?";
    }

    public static String searchDispatchesQuery(String dateBasisColumn) {
        // dateBasisColumn is strictly validated in service to be `created`, `planat`, or `release`
        return "SELECT d.*, s.`sitename` " +
               "FROM `dispatches` d " +
               "JOIN `sites` s ON d.`site_no` = s.`site_no` " +
               "WHERE (? = '' OR d.`disp_no` LIKE ?) " +
               "  AND (? = '' OR d.`site_no` = ?) " +
               "  AND (? = '' OR d.`disptype` = ?) " +
               "  AND (? = '' OR d.`dispstat` = ?) " +
               "  AND (? IS NULL OR d.`" + dateBasisColumn + "` >= ?) " +
               "  AND (? IS NULL OR d.`" + dateBasisColumn + "` < ?) " +
               "ORDER BY d.`created` DESC, d.`disp_no` ASC";
    }

    public static String updateDispatchPlannedHeaderQuery() {
        return "UPDATE `dispatches` " +
               "SET `site_no` = ?, `disptype` = ?, `planat` = ?, " +
               "    `vehicle` = ?, `carrier` = ?, `pickupby` = ?, `authref` = ?, `remarks` = ? " +
               "WHERE `disp_no` = ? AND `dispstat` = 'Planned'";
    }

    public static String updateDispatchRemarksOnlyQuery() {
        return "UPDATE `dispatches` SET `remarks` = ? WHERE `disp_no` = ?";
    }

    public static String cancelPlannedDispatchQuery() {
        return "UPDATE `dispatches` SET `dispstat` = 'Cancelled', `remarks` = ? " +
               "WHERE `disp_no` = ? AND `dispstat` = 'Planned'";
    }

    public static String finalizeDispatchReleaseHeaderQuery() {
        return "UPDATE `dispatches` SET `release` = ?, `dispstat` = ?, `remarks` = ? " +
               "WHERE `disp_no` = ? AND `dispstat` = 'Planned'";
    }

    public static String deletePlannedDispatchQuery() {
        return "DELETE FROM `dispatches` WHERE `disp_no` = ? AND `dispstat` = 'Planned'";
    }

    // --- DISPATCH LINE QUERIES ---
    public static String selectLinesByDispatchQuery() {
        return "SELECT dl.*, r.`itemcode`, i.`itemname`, i.`unit` AS item_unit " +
               "FROM `dispatchlines` dl " +
               "JOIN `receipts` r ON dl.`lot_no` = r.`lot_no` " +
               "JOIN `items` i ON r.`itemcode` = i.`itemcode` " +
               "WHERE dl.`disp_no` = ? " +
               "ORDER BY dl.`line_no` ASC";
    }

    public static String selectNextLineNoQuery() {
        return "SELECT COALESCE(MAX(`line_no`), 0) + 1 FROM `dispatchlines` WHERE `disp_no` = ?";
    }

    public static String checkDuplicateLotInDispatchQuery() {
        return "SELECT COUNT(*) FROM `dispatchlines` WHERE `disp_no` = ? AND `lot_no` = ?";
    }

    public static String insertDispatchLineQuery() {
        return "INSERT INTO `dispatchlines` (`disp_no`, `line_no`, `lot_no`, `planqty`, `relqty`, `remarks`) " +
               "VALUES (?, ?, ?, ?, 0, ?)";
    }

    public static String updatePlannedLineQuery() {
        return "UPDATE `dispatchlines` SET `lot_no` = ?, `planqty` = ?, `remarks` = ? " +
               "WHERE `disp_no` = ? AND `line_no` = ?";
    }

    public static String updateReleasedLineQtyQuery() {
        return "UPDATE `dispatchlines` SET `relqty` = ?, `remarks` = ? " +
               "WHERE `disp_no` = ? AND `line_no` = ?";
    }

    public static String deleteSingleDispatchLineQuery() {
        return "DELETE FROM `dispatchlines` WHERE `disp_no` = ? AND `line_no` = ?";
    }

    public static String deleteAllLinesForDispatchQuery() {
        return "DELETE FROM `dispatchlines` WHERE `disp_no` = ?";
    }

    public static String countConfirmationsByDispatchQuery() {
        return "SELECT COUNT(*) FROM `confirmations` WHERE `disp_no` = ?";
    }

    // --- ATOMIC STOCK LOCK & BALANCE CHECK ---
    public static String lockReceiptLotForUpdateQuery() {
        return "SELECT `lot_no`, `qty`, `received` FROM `receipts` WHERE `lot_no` = ? FOR UPDATE";
    }

    public static String sumReleasedQtyForLotQuery() {
        return "SELECT COALESCE(SUM(`relqty`), 0) FROM `dispatchlines` WHERE `lot_no` = ?";
    }

    // --- REPORT 3 QUERY ---
    public static String report3ReleasedByItemAndMethodQuery() {
        return "SELECT i.`itemcode`, i.`itemname`, i.`unit`, d.`disptype`, " +
               "       COUNT(*) AS positive_line_count, " +
               "       COUNT(DISTINCT d.`disp_no`) AS distinct_dispatch_count, " +
               "       COUNT(DISTINCT dl.`lot_no`) AS distinct_lot_count, " +
               "       SUM(dl.`relqty`) AS total_released_qty " +
               "FROM `dispatchlines` dl " +
               "JOIN `dispatches` d ON dl.`disp_no` = d.`disp_no` " +
               "JOIN `receipts` r ON dl.`lot_no` = r.`lot_no` " +
               "JOIN `items` i ON r.`itemcode` = i.`itemcode` " +
               "WHERE d.`release` IS NOT NULL " +
               "  AND d.`release` >= ? " +
               "  AND d.`release` < ? " +
               "  AND d.`dispstat` IN ('Released', 'Confirmed') " +
               "  AND dl.`relqty` > 0 " +
               "  AND (? = '' OR i.`itemcode` = ?) " +
               "  AND (? = '' OR i.`category` = ?) " +
               "  AND (? = '' OR d.`disptype` = ?) " +
               "  AND (? = '' OR d.`site_no` = ?) " +
               "GROUP BY i.`itemcode`, i.`itemname`, i.`unit`, d.`disptype` " +
               "HAVING SUM(dl.`relqty`) >= ? " +
               "ORDER BY total_released_qty DESC, i.`itemcode` ASC, d.`disptype` ASC";
    }
}