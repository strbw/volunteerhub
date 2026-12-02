package com.volunteerhub.util;

import java.util.regex.Pattern;

public final class ValidationUtil {
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^(0|\\+84)\\d{9}$");

    private ValidationUtil() { }

    public static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
    public static boolean isEmail(String email) {
        return email != null && email.length() <= 150 && EMAIL.matcher(email).matches();
    }
    /** 8-72 ký tự, có ít nhất 1 chữ và 1 số. */
    public static boolean isStrongPassword(String p) {
        if (p == null || p.length() < 8 || p.length() > 72) return false;
        boolean letter = false, digit = false;
        for (char ch : p.toCharArray()) {
            if (Character.isLetter(ch)) letter = true;
            if (Character.isDigit(ch)) digit = true;
        }
        return letter && digit;
    }
    /** Số điện thoại VN; để trống thì hợp lệ. */
    public static boolean isValidPhone(String phone) {
        return phone == null || phone.isEmpty() || PHONE.matcher(phone.replace(" ", "")).matches();
    }
    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
