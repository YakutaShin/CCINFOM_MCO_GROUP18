package com.relief.service;

/** The row changed (or vanished) after the user loaded it. Reload and try again. */
public class StaleWriteException extends ValidationException {
    private static final long serialVersionUID = 1L;
    public StaleWriteException() {
        super("This acknowledgment was changed or deleted by someone else after you opened it. "
            + "Nothing was saved. Please reload it and try again.");
    }
}
