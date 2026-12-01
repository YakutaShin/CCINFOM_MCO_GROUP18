package com.relief.service;

import com.relief.model.*;
import com.relief.service.ConfirmationValidator.LineContext;
import com.relief.util.DatabaseUtil;
import com.relief.util.Member4Queries;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Service for John Paul Jacla: CONFIRMATIONS module + Report 4.
 *
 * Every write follows the same recipe, inside ONE transaction:
 *   1. lock the dispatch row, then the line row (FOR UPDATE)  -> two staff cannot race
 *   2. validate against the locked facts (ConfirmationValidator)
 *   3. write the acknowledgment
 *   4. re-derive the dispatch state (Released <-> Confirmed) from the acknowledgments that now exist
 *   5. commit; any failure rolls back, so the previous valid state is preserved
 *
 * Locking the dispatch row first also serializes two people acknowledging DIFFERENT lines of the same
 * delivery, so the "last line acknowledged -> Confirmed" decision can never be made on stale counts.
 *
 * @author John Paul Jacla (Member 4)
 */
public final class Member4Service {

    private final DatabaseUtil db = new DatabaseUtil();   // the group's shared connection helper

    // ----------------------------------------------------------------------------- reads

    public List<EligibleLine> findEligibleLines() throws SQLException {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(Member4Queries.ELIGIBLE_LINES);
             ResultSet rs = ps.executeQuery()) {
            List<EligibleLine> out = new ArrayList<>();
            while (rs.next()) {
                out.add(new EligibleLine(
                        rs.getString("disp_no"), rs.getInt("line_no"),
                        rs.getString("site_no"), rs.getString("sitename"),
                        rs.getString("lot_no"), rs.getString("itemcode"), rs.getString("itemname"),
                        rs.getString("unit"), rs.getString("packspec"),
                        rs.getInt("relqty"), rs.getObject("released_at", LocalDateTime.class)));
            }
            return out;
        }
    }

    public List<ConfirmationRow> search(SearchCriteria criteria) throws SQLException, ValidationException {
        Member4Queries.Query q = Member4Queries.search(criteria);
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(q.getSql())) {
            Member4Queries.bind(ps, q.getParams());
            try (ResultSet rs = ps.executeQuery()) {
                List<ConfirmationRow> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(new ConfirmationRow(
                            rs.getString("disp_no"), rs.getInt("line_no"),
                            rs.getString("site_no"), rs.getString("sitename"),
                            rs.getString("itemcode"), rs.getString("itemname"), rs.getString("unit"),
                            rs.getInt("relqty"), rs.getInt("recvqty"), rs.getInt("dmgqty"),
                            rs.getObject("recvat", LocalDateTime.class),
                            rs.getObject("recordat", LocalDateTime.class),
                            rs.getString("received"), rs.getString("ackref")));
                }
                return out;
            }
        }
    }

    public Optional<ConfirmationDetail> findDetail(String dispNo, int lineNo) throws SQLException {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(Member4Queries.DETAIL)) {
            ps.setString(1, dispNo.trim());
            ps.setInt(2, lineNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                return Optional.of(new ConfirmationDetail(
                        rs.getString("disp_no"), rs.getInt("line_no"),
                        rs.getString("site_no"), rs.getString("sitename"), rs.getString("lot_no"),
                        rs.getString("itemcode"), rs.getString("itemname"), rs.getString("unit"),
                        rs.getString("packspec"), rs.getString("disptype"), rs.getString("dispstat"),
                        rs.getObject("released_at", LocalDateTime.class), rs.getInt("relqty"),
                        rs.getObject("recvat", LocalDateTime.class),
                        rs.getObject("recordat", LocalDateTime.class),
                        rs.getInt("recvqty"), rs.getInt("dmgqty"),
                        rs.getString("received"), rs.getString("ackref"), rs.getString("remarks")));
            }
        }
    }

    /** An evidence reference already used for this dispatch, offered as a convenience (never auto-saved). */
    public Optional<String> findAckRefHint(String dispNo) throws SQLException {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(Member4Queries.ACK_HINT)) {
            ps.setString(1, dispNo.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.ofNullable(rs.getString(1)) : Optional.empty();
            }
        }
    }

    // ----------------------------------------------------------------------------- writes

    public void create(Confirmation input) throws SQLException, ValidationException {
        Confirmation c = ConfirmationValidator.normalize(input);
        try (Connection con = db.getConnection()) {
            con.setAutoCommit(false);
            try {
                LineContext ctx = lockLine(con, c.getDispNo(), c.getLineNo());
                ConfirmationValidator.validate(c, ctx, true, LocalDateTime.now());

                if (exists(con, c.getDispNo(), c.getLineNo())) {
                    throw new ValidationException("This line already has its final acknowledgment. "
                            + "A line can have at most one (no split receipts). Use 'correct' instead.");
                }
                try (PreparedStatement ps = con.prepareStatement(Member4Queries.INSERT_ACK)) {
                    ps.setString(1, c.getDispNo());
                    ps.setInt(2, c.getLineNo());
                    ps.setObject(3, c.getRecvAt());
                    ps.setObject(4, c.getRecordAt());
                    ps.setInt(5, c.getRecvQty());
                    ps.setInt(6, c.getDmgQty());
                    ps.setString(7, c.getReceived());
                    ps.setString(8, c.getAckRef());
                    setNullableString(ps, 9, c.getRemarks());
                    ps.executeUpdate();
                } catch (SQLIntegrityConstraintViolationException dup) {
                    throw new ValidationException("This line already has its final acknowledgment.");
                }
                syncDispatchState(con, c.getDispNo());
                con.commit();
            } catch (SQLException | ValidationException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * Correct an existing acknowledgment. The line identity (DISP_NO, LINE_NO) never changes.
     * {@code original} is exactly what the user loaded; it is used for stale-write protection.
     */
    public void update(Confirmation original, Confirmation changed) throws SQLException, ValidationException {
        Confirmation c = ConfirmationValidator.normalize(new Confirmation(
                original.getDispNo(), original.getLineNo(), changed.getRecvAt(), changed.getRecordAt(),
                changed.getRecvQty(), changed.getDmgQty(), changed.getReceived(), changed.getAckRef(), changed.getRemarks()));
        try (Connection con = db.getConnection()) {
            con.setAutoCommit(false);
            try {
                LineContext ctx = lockLine(con, c.getDispNo(), c.getLineNo());
                ConfirmationValidator.validate(c, ctx, false, LocalDateTime.now());

                try (PreparedStatement ps = con.prepareStatement(Member4Queries.UPDATE_ACK)) {
                    ps.setObject(1, c.getRecvAt());
                    ps.setObject(2, c.getRecordAt());
                    ps.setInt(3, c.getRecvQty());
                    ps.setInt(4, c.getDmgQty());
                    ps.setString(5, c.getReceived());
                    ps.setString(6, c.getAckRef());
                    setNullableString(ps, 7, c.getRemarks());
                    bindLoaded(ps, 8, original);
                    if (ps.executeUpdate() == 0) throw new StaleWriteException();
                }
                syncDispatchState(con, c.getDispNo());
                con.commit();
            } catch (SQLException | ValidationException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * Delete a VERIFIED ERRONEOUS acknowledgment (the menu asks for explicit confirmation).
     * If this was what made the delivery Confirmed, the dispatch goes back to Released in the SAME
     * transaction, so a delivery is never left Confirmed without all its acknowledgments.
     * This does not restore warehouse stock and does not touch actual releases.
     */
    public void delete(Confirmation original) throws SQLException, ValidationException {
        try (Connection con = db.getConnection()) {
            con.setAutoCommit(false);
            try {
                LineContext ctx = lockLine(con, original.getDispNo(), original.getLineNo());
                ConfirmationValidator.checkLine(ctx, false);

                try (PreparedStatement ps = con.prepareStatement(Member4Queries.DELETE_ACK)) {
                    bindLoaded(ps, 1, original);
                    if (ps.executeUpdate() == 0) throw new StaleWriteException();
                }
                syncDispatchState(con, original.getDispNo());
                con.commit();
            } catch (SQLException | ValidationException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    // ----------------------------------------------------------------------------- helpers

    /** Lock dispatch header, then the line, and return the facts needed for validation. */
    private LineContext lockLine(Connection con, String dispNo, int lineNo)
            throws SQLException, ValidationException {
        String type;
        String stat;
        LocalDateTime release;
        try (PreparedStatement ps = con.prepareStatement(Member4Queries.LOCK_DISPATCH)) {
            ps.setString(1, dispNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new ValidationException("Dispatch '" + dispNo + "' does not exist.");
                type = rs.getString("disptype");
                stat = rs.getString("dispstat");
                release = rs.getObject("released_at", LocalDateTime.class);
            }
        }
        int relQty;
        try (PreparedStatement ps = con.prepareStatement(Member4Queries.LOCK_LINE)) {
            ps.setString(1, dispNo);
            ps.setInt(2, lineNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ValidationException("Dispatch '" + dispNo + "' has no line " + lineNo + ".");
                }
                relQty = rs.getInt("relqty");
            }
        }
        return new LineContext(type, stat, release, relQty);
    }

    private boolean exists(Connection con, String dispNo, int lineNo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(Member4Queries.EXISTS_ACK)) {
            ps.setString(1, dispNo);
            ps.setInt(2, lineNo);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    /**
     * Rule from the case: a delivery is Confirmed when EVERY positively released line has its final
     * acknowledgment. Derive the state from the acknowledgments that actually exist, so it is correct
     * after a create, a correction, or a delete. Only Released <-> Confirmed ever changes here.
     */
    private void syncDispatchState(Connection con, String dispNo) throws SQLException {
        int positive;
        int missing;
        try (PreparedStatement ps = con.prepareStatement(Member4Queries.ACK_PROGRESS)) {
            ps.setString(1, dispNo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                positive = rs.getInt("positive_lines");
                missing = rs.getInt("missing_lines");
            }
        }
        String target = (positive > 0 && missing == 0) ? "Confirmed" : "Released";
        try (PreparedStatement ps = con.prepareStatement(Member4Queries.SET_DISPATCH_STATE)) {
            ps.setString(1, target);
            ps.setString(2, dispNo);
            ps.setString(3, target);
            ps.executeUpdate();
        }
    }

    /** Bind the "values as loaded" used by the stale-write WHERE clause, starting at index {@code from}. */
    private void bindLoaded(PreparedStatement ps, int from, Confirmation o) throws SQLException {
        int n = from;
        ps.setString(n++, o.getDispNo());
        ps.setInt(n++, o.getLineNo());
        ps.setObject(n++, o.getRecvAt());
        ps.setObject(n++, o.getRecordAt());
        ps.setInt(n++, o.getRecvQty());
        ps.setInt(n++, o.getDmgQty());
        ps.setString(n++, o.getReceived());
        ps.setString(n++, o.getAckRef());
        setNullableString(ps, n++, o.getRemarks());   // remarks = ?
        setNullableString(ps, n, o.getRemarks());     // ? IS NULL
    }

    private static void setNullableString(PreparedStatement ps, int idx, String v) throws SQLException {
        if (v == null) ps.setNull(idx, Types.VARCHAR); else ps.setString(idx, v);
    }

    // ----------------------------------------------------------------------------- Report 4

    public List<Report4Row> report4(Report4Criteria criteria) throws SQLException, ValidationException {
        Member4Queries.Query q = Member4Queries.report4(criteria);       // validates dates, minimum and category
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(q.getSql())) {
            Member4Queries.bind(ps, q.getParams());
            try (ResultSet rs = ps.executeQuery()) {
                List<Report4Row> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(new Report4Row(
                            rs.getString("site_no"), rs.getString("sitename"),
                            rs.getString("itemcode"), rs.getString("itemname"), rs.getString("unit"),
                            rs.getLong("ack_lines"), rs.getLong("released_qty"), rs.getLong("received_qty"),
                            rs.getLong("damaged_qty"), rs.getLong("shortage_qty"), rs.getLong("undamaged_qty")));
                }
                return out;
            }
        }
    }

    public boolean siteExists(String siteNo) throws SQLException { return exists(Member4Queries.SITE_EXISTS, siteNo); }

    public boolean itemExists(String itemCode) throws SQLException { return exists(Member4Queries.ITEM_EXISTS, itemCode); }

    private boolean exists(String sql, String value) throws SQLException {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, value.trim());
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }
}
