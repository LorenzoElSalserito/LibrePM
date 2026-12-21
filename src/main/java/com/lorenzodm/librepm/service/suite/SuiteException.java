package com.lorenzodm.librepm.service.suite;

/** An error of the suite contract: an HTTP status and a stable code, answered as {@code {code, message}}. */
public class SuiteException extends RuntimeException {

    private final int status;
    private final String code;

    public SuiteException(int status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public int status() { return status; }
    public String code() { return code; }
}
