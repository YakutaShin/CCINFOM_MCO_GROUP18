package com.relief.service;

import com.relief.model.Confirmation;

import java.time.LocalDateTime;

/**
 * The save-time rules for a final destination acknowledgment.
 * Pure logic (no database) so it can be unit tested. The DAO calls it AFTER locking
 * the dispatch and line rows, so the facts in LineContext cannot change underneath us.
 */
public final class ConfirmationValidator {

    public static final int MAX_RECEIVED = 120;   // CONFIRMATIONS.RECEIVED  VARCHAR(120)
    public static final int MAX_ACKREF   = 60;    // CONFIRMATIONS.ACKREF    VARCHAR(60)
    public static final int MAX_REMARKS  = 500;   // CONFIRMATIONS.REMARKS   VARCHAR(500)

    /** Facts about the dispatch line being acknowledged (read while holding row locks). */
    public static class LineContext {
        private final String dispType;
        private final String dispStat;
        private final LocalDateTime release;
        private final int relQty;

        public LineContext(String dispType, String dispStat, LocalDateTime release, int relQty) {
            this.dispType = dispType;
            this.dispStat = dispStat;
            this.release = release;
            this.relQty = relQty;
        }

        public String getDispType() { return dispType; }
        public String getDispStat() { return dispStat; }
        public LocalDateTime getRelease() { return release; }
        public int getRelQty() { return relQty; }
    }

    private ConfirmationValidator() { }

    /** Trim text; a blank optional remark becomes null (never a fake placeholder). */
    public static Confirmation normalize(Confirmation c) {
        return new Confirmation(c.getDispNo() == null ? null : c.getDispNo().trim(), c.getLineNo(),
                c.getRecvAt(), c.getRecordAt(), c.getRecvQty(), c.getDmgQty(),
                trimOrNull(c.getReceived()), trimOrNull(c.getAckRef()), trimOrNull(c.getRemarks()));
    }

    /**
     * Is this line allowed to hold an acknowledgment at all?
     * creating=true  : dispatch must still be Released (Confirmed would mean every line is already done).
     * creating=false : correcting/deleting, so Released or Confirmed are both fine.
     */
    public static void checkLine(LineContext ctx, boolean creating) throws ValidationException {
        if (!"Delivery".equals(ctx.getDispType())) {
            throw new ValidationException("This dispatch is a warehouse pickup. Pickups are confirmed by "
                    + "handover at the warehouse and can never receive a destination acknowledgment.");
        }
        String st = ctx.getDispStat();
        if (creating) {
            if ("Confirmed".equals(st)) {
                throw new ValidationException("Every released line of this delivery is already acknowledged.");
            }
            if (!"Released".equals(st)) {
                throw new ValidationException("The dispatch is '" + st + "'. Only a Released delivery can "
                        + "be acknowledged (a plan, or a canceled plan, has nothing to acknowledge).");
            }
        } else if (!"Released".equals(st) && !"Confirmed".equals(st)) {
            throw new ValidationException("The dispatch is '" + st + "', so it cannot hold acknowledgments.");
        }
        if (ctx.getRelease() == null) {
            throw new ValidationException("The dispatch has no actual release time, so nothing has left the warehouse.");
        }
        if (ctx.getRelQty() <= 0) {
            throw new ValidationException("This line has a released quantity of 0. Zero-release lines do not "
                    + "need (and cannot receive) an acknowledgment.");
        }
    }

    /** Full check of one acknowledgment against its line. */
    public static void validate(Confirmation c, LineContext ctx, boolean creating, LocalDateTime now)
            throws ValidationException {
        checkLine(ctx, creating);

        requireText("Received-by name", c.getReceived(), MAX_RECEIVED);
        requireText("Acknowledgment reference", c.getAckRef(), MAX_ACKREF);
        if (c.getRemarks() != null && c.getRemarks().length() > MAX_REMARKS) {
            throw new ValidationException("Remarks are too long (max " + MAX_REMARKS + " characters).");
        }

        if (c.getRecvQty() < 0 || c.getDmgQty() < 0) {
            throw new ValidationException("Quantities cannot be negative.");
        }
        if (c.getDmgQty() > c.getRecvQty()) {
            throw new ValidationException("Damaged quantity (" + c.getDmgQty() + ") cannot exceed received quantity ("
                    + c.getRecvQty() + "). Damaged units are part of what was received.");
        }
        if (c.getRecvQty() > ctx.getRelQty()) {
            throw new ValidationException("Received quantity (" + c.getRecvQty() + ") cannot exceed the quantity "
                    + "released from the warehouse (" + ctx.getRelQty() + ").");
        }

        if (c.getRecvAt() == null || c.getRecordAt() == null) {
            throw new ValidationException("Both the actual receipt time and the recording time are required.");
        }
        if (c.getRecvAt().isBefore(ctx.getRelease())) {
            throw new ValidationException("Actual receipt time cannot be earlier than the warehouse release time ("
                    + ctx.getRelease() + ").");
        }
        if (c.getRecordAt().isBefore(c.getRecvAt())) {
            throw new ValidationException("The recording time cannot be earlier than the actual receipt time.");
        }
        if (c.getRecordAt().isAfter(now)) {
            throw new ValidationException("The recording time cannot be in the future.");
        }
    }

    private static void requireText(String label, String value, int max) throws ValidationException {
        if (value == null || value.isBlank()) {
            throw new ValidationException(label + " is required and cannot be blank.");
        }
        if (value.length() > max) {
            throw new ValidationException(label + " is too long (max " + max + " characters).");
        }
    }

    private static String trimOrNull(String s) {
        if (s == null) return null;
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
