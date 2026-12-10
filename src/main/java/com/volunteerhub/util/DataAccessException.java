package com.volunteerhub.util;

/** Bọc SQLException thành RuntimeException để Service/Servlet không phải try-catch SQL. */
public class DataAccessException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
