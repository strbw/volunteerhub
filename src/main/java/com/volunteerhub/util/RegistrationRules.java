package com.volunteerhub.util;

import java.util.List;

/** Các luật thuần (không đụng DB) của đăng ký tham gia và vòng đời chiến dịch, để dễ viết unit test. */
public final class RegistrationRules {
    private static final List<String> OPEN = List.of("APPROVED", "ONGOING");
    private RegistrationRules() { }

    /** Chiến dịch còn nhận đăng ký / xử lý đăng ký. */
    public static boolean isOpen(String campaignStatus) {
        return campaignStatus != null && OPEN.contains(campaignStatus);
    }

    /** Quyết định khi tình nguyện viên bấm đăng ký, dựa vào đăng ký cũ (null nếu chưa có). */
    public static String registerAction(String existingStatus) {
        if (existingStatus == null) return "INSERT";
        switch (existingStatus) {
            case "CANCELLED": return "REACTIVATE";   // đã hủy thì được đăng ký lại (bảng có UNIQUE nên cập nhật lại dòng cũ)
            case "REJECTED": return "REJECTED";      // bị từ chối thì không đăng ký lại
            default: return "DUPLICATE";             // PENDING / APPROVED
        }
    }

    public static boolean isFull(int approved, int quota) { return approved >= quota; }

    public static boolean canCancel(String regStatus, String campaignStatus, boolean attended) {
        return ("PENDING".equals(regStatus) || "APPROVED".equals(regStatus)) && isOpen(campaignStatus) && !attended;
    }

    public static boolean canMarkAttendance(String regStatus, String campaignStatus) {
        return "APPROVED".equals(regStatus) && "ONGOING".equals(campaignStatus);
    }

    public static boolean canStart(String campaignStatus) { return "APPROVED".equals(campaignStatus); }
    public static boolean canComplete(String campaignStatus) { return "ONGOING".equals(campaignStatus); }
}
