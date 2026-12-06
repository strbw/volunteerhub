package com.volunteerhub.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;

/** Quy tắc nhập tiền VND và ngày chi dùng chung cho M3. */
public final class FinanceValidation {
    private FinanceValidation() { }
    public static long id(String input) {
        try {
            long id = Long.parseLong(input);
            if (id > 0) return id;
        } catch (NumberFormatException ignored) { }
        throw new BusinessException("Mã phải là số nguyên dương.");
    }
    public static BigDecimal amount(String input) {
        String value = input == null ? "" : input.trim();
        // DECIMAL(15,0): không nhận số âm, số lẻ, ký hiệu khoa học hoặc dấu phân cách.
        if (!value.matches("[0-9]{1,15}") || new BigDecimal(value).signum() <= 0)
            throw new BusinessException("Số tiền phải là số nguyên từ 1 đến 999999999999999 đồng, không có dấu phân cách.");
        return new BigDecimal(value);
    }
    public static String text(String value, int max, boolean required) {
        String result = value == null ? "" : value.trim();
        if ((required && result.isEmpty()) || result.length() > max)
            throw new BusinessException("Nội dung " + (required ? "không được để trống và " : "") + "không quá " + max + " ký tự.");
        return result;
    }
    public static LocalDate spentDate(String value) {
        try {
            LocalDate date = LocalDate.parse(value == null ? "" : value);
            if (date.getYear() >= 1000 && !date.isAfter(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")))) return date;
        } catch (DateTimeParseException ignored) { }
        throw new BusinessException("Ngày chi không hợp lệ hoặc nằm trong tương lai.");
    }
}
