package com.volunteerhub.util;

import java.util.Map;

/** Nhãn tiếng Việt cho các trạng thái, dùng chung cho JSP (servlet đặt vào request attribute). */
public final class Labels {
    private Labels() { }

    public static final Map<String, String> CAMPAIGN = Map.of(
            "DRAFT", "Nháp", "PENDING", "Chờ duyệt", "APPROVED", "Đã duyệt", "ONGOING", "Đang diễn ra",
            "COMPLETED", "Hoàn thành", "REJECTED", "Bị từ chối", "CANCELLED", "Đã hủy");

    public static final Map<String, String> REGISTRATION = Map.of(
            "PENDING", "Chờ duyệt", "APPROVED", "Đã duyệt", "REJECTED", "Bị từ chối", "CANCELLED", "Đã hủy");
}
