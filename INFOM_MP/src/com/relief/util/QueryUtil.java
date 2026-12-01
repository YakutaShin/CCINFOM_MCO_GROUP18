package com.relief.util;

public class QueryUtil {

    // --- ITEM QUERIES ---
    public static String insertItemQuery() {
        return "INSERT INTO `items` (`itemcode`, `itemname`, `category`, `unit`, `packspec`, `itemstat`, `regdate`) " +
               "VALUES (?, ?, ?, ?, ?, ?, ?)";
    }

    public static String selectItemByCodeQuery() {
        return "SELECT * FROM `items` WHERE `itemcode` = ?";
    }

    public static String searchItemsQuery() {
        return "SELECT * FROM `items` " +
               "WHERE (? = '' OR `itemcode` LIKE ?) " +
               "  AND (? = '' OR `itemname` LIKE ?) " +
               "  AND (? = '' OR `category` = ?) " +
               "  AND (? = '' OR `unit` = ?) " +
               "  AND (? = '' OR `itemstat` = ?) " +
               "ORDER BY `category` ASC, `itemname` ASC, `itemcode` ASC";
    }

    public static String findSimilarItemsQuery() {
        return "SELECT `itemcode`, `itemname`, `packspec`, `itemstat` FROM `items` " +
               "WHERE `itemcode` <> ? AND LOWER(`itemname`) LIKE LOWER(?)";
    }

    public static String updateItemQuery() {
        return "UPDATE `items` SET `itemname` = ?, `category` = ?, `unit` = ?, `packspec` = ?, `itemstat` = ? " +
               "WHERE `itemcode` = ?";
    }

    public static String countReceiptsByItemQuery() {
        return "SELECT COUNT(*) FROM `receipts` WHERE `itemcode` = ?";
    }

    public static String deleteItemQuery() {
        return "DELETE FROM `items` WHERE `itemcode` = ?";
    }

    public static String selectReceiptRefsByItemQuery() {
        return "SELECT `lot_no`, `recvref`, `received`, `qty`, `srctype` FROM `receipts` " +
               "WHERE `itemcode` = ? ORDER BY `received` DESC, `lot_no` ASC";
    }

    // --- RECEIPT / LOT QUERIES ---
    public static String selectDocHeaderConsistencyQuery() {
        return "SELECT `source`, `srctype`, `received` FROM `receipts` WHERE `recvref` = ? LIMIT 1";
    }

    public static String insertReceiptQuery() {
        return "INSERT INTO `receipts` (`lot_no`, `recvref`, `itemcode`, `received`, `source`, `srctype`, `qty`, `recvby`, `remarks`) " +
               "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
    }

    public static String selectReceiptByLotQuery() {
        return "SELECT r.*, i.`unit` AS item_unit, " +
               "       COALESCE((SELECT SUM(d.`relqty`) FROM `dispatchlines` d WHERE d.`lot_no` = r.`lot_no`), 0) AS released_qty " +
               "FROM `receipts` r " +
               "JOIN `items` i ON r.`itemcode` = i.`itemcode` " +
               "WHERE r.`lot_no` = ?";
    }

    public static String searchReceiptsQuery() {
        return "SELECT r.*, i.`unit` AS item_unit, " +
               "       COALESCE((SELECT SUM(d.`relqty`) FROM `dispatchlines` d WHERE d.`lot_no` = r.`lot_no`), 0) AS released_qty " +
               "FROM `receipts` r " +
               "JOIN `items` i ON r.`itemcode` = i.`itemcode` " +
               "WHERE (? = '' OR r.`lot_no` LIKE ?) " +
               "  AND (? = '' OR r.`recvref` LIKE ?) " +
               "  AND (? = '' OR r.`itemcode` LIKE ?) " +
               "  AND (? = '' OR r.`source` LIKE ?) " +
               "  AND (? = '' OR r.`srctype` = ?) " +
               "  AND (? = '' OR r.`recvby` LIKE ?) " +
               "  AND (? IS NULL OR r.`received` >= ?) " +
               "  AND (? IS NULL OR r.`received` < ?) " +
               "ORDER BY r.`received` DESC, r.`lot_no` ASC";
    }

    public static String updateReceiptLotQuery() {
        return "UPDATE `receipts` SET `qty` = ?, `recvby` = ?, `remarks` = ? WHERE `lot_no` = ?";
    }

    public static String syncSharedReceiptDocFactsQuery() {
        return "UPDATE `receipts` SET `source` = ?, `srctype` = ?, `received` = ? WHERE `recvref` = ?";
    }

    public static String countDispatchLinesByLotQuery() {
        return "SELECT COUNT(*) FROM `dispatchlines` WHERE `lot_no` = ?";
    }

    public static String deleteReceiptQuery() {
        return "DELETE FROM `receipts` WHERE `lot_no` = ?";
    }

    // --- REPORT 1 QUERY ---
    public static String report1AcceptedActivityQuery() {
        return "SELECT i.`itemcode`, i.`itemname`, i.`category`, i.`unit`, i.`itemstat`, " +
               "       COUNT(r.`lot_no`) AS lot_count, " +
               "       COUNT(DISTINCT r.`recvref`) AS doc_count, " +
               "       COALESCE(SUM(r.`qty`), 0) AS accepted_qty " +
               "FROM `items` i " +
               "LEFT JOIN `receipts` r " +
               "       ON i.`itemcode` = r.`itemcode` " +
               "      AND r.`received` >= ? " +
               "      AND r.`received` < ? " +
               "      AND (? = '' OR r.`srctype` = ?) " +
               "WHERE i.`regdate` <= ? " +
               "  AND (? = '' OR i.`itemcode` = ?) " +
               "  AND (? = '' OR i.`category` = ?) " +
               "GROUP BY i.`itemcode`, i.`itemname`, i.`category`, i.`unit`, i.`itemstat` " +
               "HAVING COUNT(r.`lot_no`) >= ? " +
               "ORDER BY lot_count DESC, i.`itemcode` ASC";
    }
}