package com.volunteerhub.util;

/** Lỗi nghiệp vụ có thông báo hiển thị được cho người dùng. */
public class BusinessException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public BusinessException(String message) { super(message); }
}
