package com.relief.util;

import com.relief.model.Report4Criteria;
import com.relief.model.SearchCriteria;
import com.relief.service.ValidationException;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * All SQL text for John Paul Jacla lives here. Dynamic filters are built with ? placeholders only
 * (never string-pasted values), so there is no SQL injection and the same text can be tested
 * without MySQL.
 *
 * MySQL notes:
 *  - `release` is a reserved word, so it is always backtick-quoted.
 *  - Quantity columns are INT UNSIGNED. Subtracting them can raise "BIGINT UNSIGNED value is out of
 *    range", so every subtraction casts to SIGNED first.
 *  - Timestamps are passed as LocalDateTime and the date range is [first day 00:00, day after last 00:00).
 *
 * @author John Paul Jacla (Member 4)
 */
public final class Member4Queries {

    public static class Query {
        private final String sql;
        private final List<Object> params;

        public Query(String sql, List<Object> params) {
            this.sql = sql;
            this.params = params;
        }

        public String getSql() { return sql; }
        public List<Object> getParams() { return params; }
    }

    public static final Set<String> CATEGORIES =
            Set.of("FoodPack", "Hygiene", "Bedding", "Clothing", "Household");

    private Member4Queries() { }

    // ---- shared join chain: confirmation -> line -> dispatch -> site, and line -> lot -> item ----
    private static final String JOINS = """
            FROM confirmations c
            JOIN dispatchlines dl ON dl.disp_no = c.disp_no AND dl.line_no = c.line_no
            JOIN dispatches d     ON d.disp_no  = dl.disp_no
            JOIN sites s          ON s.site_no  = d.site_no
            JOIN receipts r       ON r.lot_no   = dl.lot_no
            JOIN items i          ON i.itemcode = r.itemcode
            """;

    /** Positive delivery lines still waiting for their one final acknowledgment. */
    public static final String ELIGIBLE_LINES = """
            SELECT dl.disp_no, dl.line_no, d.site_no, s.sitename, dl.lot_no,
                   i.itemcode, i.itemname, i.unit, i.packspec, dl.relqty, d.`release` AS released_at
            FROM dispatchlines dl
            JOIN dispatches d ON d.disp_no  = dl.disp_no
            JOIN sites s      ON s.site_no  = d.site_no
            JOIN receipts r   ON r.lot_no   = dl.lot_no
            JOIN items i      ON i.itemcode = r.itemcode
            LEFT JOIN confirmations c ON c.disp_no = dl.disp_no AND c.line_no = dl.line_no
            WHERE d.disptype = 'Delivery'
              AND d.dispstat = 'Released'
              AND dl.relqty  > 0
              AND c.disp_no IS NULL
            ORDER BY d.`release`, dl.disp_no, dl.line_no
            """;

    public static final String DETAIL = """
            SELECT c.disp_no, c.line_no, d.site_no, s.sitename, dl.lot_no,
                   i.itemcode, i.itemname, i.unit, i.packspec,
                   d.disptype, d.dispstat, d.`release` AS released_at, dl.relqty,
                   c.recvat, c.recordat, c.recvqty, c.dmgqty, c.received, c.ackref, c.remarks
            """ + JOINS + " WHERE c.disp_no = ? AND c.line_no = ?";

    /** Existing evidence reference already used by this dispatch (the seed data uses one per dispatch). */
    public static final String ACK_HINT =
            "SELECT ackref FROM confirmations WHERE disp_no = ? ORDER BY line_no LIMIT 1";

    // ---- row locks taken before any validation or write (dispatch FIRST, then line: fixed order) ----
    public static final String LOCK_DISPATCH =
            "SELECT disptype, dispstat, `release` AS released_at FROM dispatches WHERE disp_no = ? FOR UPDATE";
    public static final String LOCK_LINE =
            "SELECT relqty FROM dispatchlines WHERE disp_no = ? AND line_no = ? FOR UPDATE";

    public static final String EXISTS_ACK =
            "SELECT 1 FROM confirmations WHERE disp_no = ? AND line_no = ?";

    /** How many positive lines does the dispatch have, and how many of them lack an acknowledgment? */
    public static final String ACK_PROGRESS = """
            SELECT COUNT(*) AS positive_lines,
                   COALESCE(SUM(CASE WHEN c.disp_no IS NULL THEN 1 ELSE 0 END), 0) AS missing_lines
            FROM dispatchlines dl
            LEFT JOIN confirmations c ON c.disp_no = dl.disp_no AND c.line_no = dl.line_no
            WHERE dl.disp_no = ? AND dl.relqty > 0
            """;

    public static final String SET_DISPATCH_STATE = """
            UPDATE dispatches SET dispstat = ?
            WHERE disp_no = ? AND disptype = 'Delivery'
              AND dispstat IN ('Released', 'Confirmed') AND dispstat <> ?
            """;

    public static final String INSERT_ACK = """
            INSERT INTO confirmations
                (disp_no, line_no, recvat, recordat, recvqty, dmgqty, received, ackref, remarks)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    /**
     * Stale-write protection WITHOUT inventing a revision column: the UPDATE/DELETE only matches if the
     * row still holds exactly the values the user originally loaded. Zero rows affected = someone else
     * changed it. (REMARKS is nullable, hence the IS NULL branch.)
     */
    private static final String SAME_AS_LOADED = """
             WHERE disp_no = ? AND line_no = ?
               AND recvat = ? AND recordat = ? AND recvqty = ? AND dmgqty = ?
               AND received = ? AND ackref = ?
               AND (remarks = ? OR (remarks IS NULL AND ? IS NULL))
            """;

    public static final String UPDATE_ACK = """
            UPDATE confirmations
               SET recvat = ?, recordat = ?, recvqty = ?, dmgqty = ?, received = ?, ackref = ?, remarks = ?
            """ + SAME_AS_LOADED;

    public static final String DELETE_ACK = "DELETE FROM confirmations" + SAME_AS_LOADED;

    public static final String SITE_EXISTS = "SELECT 1 FROM sites WHERE site_no = ?";
    public static final String ITEM_EXISTS = "SELECT 1 FROM items WHERE itemcode = ?";

    // ------------------------------------------------------------------------------------------
    // Search listing
    // ------------------------------------------------------------------------------------------
    public static Query search(SearchCriteria k) throws ValidationException {
        StringBuilder sql = new StringBuilder("""
                SELECT c.disp_no, c.line_no, s.site_no, s.sitename, i.itemcode, i.itemname, i.unit,
                       dl.relqty, c.recvqty, c.dmgqty, c.recvat, c.recordat, c.received, c.ackref
                """).append(JOINS).append(" WHERE 1 = 1");
        List<Object> p = new ArrayList<>();

        if (has(k.getDispNo()))   { sql.append(" AND c.disp_no = ?");    p.add(k.getDispNo().trim()); }
        if (k.getLineNo() != null){ sql.append(" AND c.line_no = ?");    p.add(k.getLineNo()); }
        if (has(k.getSiteNo()))   { sql.append(" AND s.site_no = ?");    p.add(k.getSiteNo().trim()); }
        if (has(k.getLotNo()))    { sql.append(" AND dl.lot_no = ?");    p.add(k.getLotNo().trim()); }
        if (has(k.getItemCode())) { sql.append(" AND i.itemcode = ?");   p.add(k.getItemCode().trim()); }
        if (has(k.getAckRef()))   { sql.append(" AND c.ackref LIKE ? ESCAPE '!'");   p.add("%" + like(k.getAckRef()) + "%"); }
        if (has(k.getReceiver())) { sql.append(" AND c.received LIKE ? ESCAPE '!'"); p.add("%" + like(k.getReceiver()) + "%"); }

        if (k.getFrom() != null && k.getTo() != null && k.getFrom().isAfter(k.getTo())) {
            throw new ValidationException("The first date cannot be later than the last date.");
        }
        SearchCriteria.DateBasis basis = k.getBasis() == null ? SearchCriteria.DateBasis.RECVAT : k.getBasis();
        if (k.getFrom() != null) { sql.append(" AND ").append(basis.column).append(" >= ?"); p.add(k.getFrom().atStartOfDay()); }
        if (k.getTo() != null)   { sql.append(" AND ").append(basis.column).append(" < ?");  p.add(k.getTo().plusDays(1).atStartOfDay()); }

        sql.append(" ORDER BY c.recvat DESC, c.disp_no, c.line_no");
        return new Query(sql.toString(), p);
    }

    // ------------------------------------------------------------------------------------------
    // Report 4: Acknowledged Delivery Quantities by Site and Item
    // ------------------------------------------------------------------------------------------
    public static Query report4(Report4Criteria k) throws ValidationException {
        validate(k);
        StringBuilder sql = new StringBuilder("""
                SELECT s.site_no, s.sitename, i.itemcode, i.itemname, i.unit,
                       COUNT(*) AS ack_lines,
                       SUM(dl.relqty)  AS released_qty,
                       SUM(c.recvqty)  AS received_qty,
                       SUM(c.dmgqty)   AS damaged_qty,
                       SUM(CAST(dl.relqty AS SIGNED) - CAST(c.recvqty AS SIGNED)) AS shortage_qty,
                       SUM(CAST(c.recvqty AS SIGNED) - CAST(c.dmgqty AS SIGNED))  AS undamaged_qty
                FROM confirmations c
                JOIN dispatchlines dl ON dl.disp_no = c.disp_no AND dl.line_no = c.line_no
                JOIN dispatches d     ON d.disp_no  = dl.disp_no AND d.disptype = 'Delivery'
                JOIN sites s          ON s.site_no  = d.site_no
                JOIN receipts r       ON r.lot_no   = dl.lot_no
                JOIN items i          ON i.itemcode = r.itemcode
                WHERE c.recvat >= ? AND c.recvat < ?
                """);
        List<Object> p = new ArrayList<>();
        p.add(k.getFrom().atStartOfDay());
        p.add(k.getTo().plusDays(1).atStartOfDay());     // exclusive midnight after the last day

        if (has(k.getSiteNo()))   { sql.append(" AND s.site_no = ?");    p.add(k.getSiteNo().trim()); }
        if (has(k.getItemCode())) { sql.append(" AND i.itemcode = ?");   p.add(k.getItemCode().trim()); }
        if (has(k.getCategory())) { sql.append(" AND i.category = ?");   p.add(k.getCategory().trim()); }

        sql.append("""

                GROUP BY s.site_no, s.sitename, i.itemcode, i.itemname, i.unit
                HAVING SUM(c.recvqty) >= ?
                ORDER BY received_qty DESC, s.site_no, i.itemcode
                """);
        p.add(k.getMinReceived());
        return new Query(sql.toString(), p);
    }

    public static void validate(Report4Criteria k) throws ValidationException {
        if (k.getFrom() == null || k.getTo() == null) {
            throw new ValidationException("Both the first and last date are required.");
        }
        if (k.getFrom().isAfter(k.getTo())) {
            throw new ValidationException("The first date cannot be later than the last date.");
        }
        if (k.getMinReceived() < 0) {
            throw new ValidationException("The minimum received quantity must be a whole number, 0 or more.");
        }
        if (has(k.getCategory()) && !CATEGORIES.contains(k.getCategory().trim())) {
            throw new ValidationException("Unknown category '" + k.getCategory() + "'. Choose one of: "
                    + String.join(", ", new java.util.TreeSet<>(CATEGORIES)) + ".");
        }
    }

    // ------------------------------------------------------------------------------------------
    /** Bind parameters in order. LocalDateTime goes straight through (no time-zone shifting). */
    public static void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int n = 0; n < params.size(); n++) {
            Object o = params.get(n);
            int idx = n + 1;
            if (o instanceof LocalDateTime)      ps.setObject(idx, (LocalDateTime) o);
            else if (o instanceof LocalDate)     ps.setObject(idx, (LocalDate) o);
            else if (o instanceof Integer)       ps.setInt(idx, (Integer) o);
            else if (o instanceof Long)          ps.setLong(idx, (Long) o);
            else                                 ps.setString(idx, String.valueOf(o));
        }
    }

    private static boolean has(String s) { return s != null && !s.isBlank(); }

    /** Escape LIKE wildcards so a typed % or _ is searched literally. */
    private static String like(String s) {
        return s.trim().replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
