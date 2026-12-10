package com.volunteerhub.service;

import com.volunteerhub.dao.CampaignDAO;
import com.volunteerhub.dao.CategoryDAO;
import com.volunteerhub.model.Campaign;
import com.volunteerhub.model.Category;

import java.util.List;

/**
 * Tầng SERVICE = nơi đặt LOGIC NGHIỆP VỤ (ở máy trạm, không phải trong DB).
 * Ví dụ quy tắc: trang công khai chỉ hiển thị chiến dịch đã duyệt hoặc đang chạy.
 */
public class HomeService {

    private static final List<String> PUBLIC_STATUSES = List.of("APPROVED", "ONGOING");
    private static final int HOME_LIMIT = 6;

    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final CampaignDAO campaignDAO = new CampaignDAO();

    public List<Category> getCategories() {
        return categoryDAO.findAll();
    }

    public List<Campaign> getLatestPublicCampaigns() {
        return campaignDAO.findByStatuses(PUBLIC_STATUSES, HOME_LIMIT);
    }
}
