package com.volunteerhub.dto;

import java.util.Collections;
import java.util.List;

/** Kết quả phân trang dùng chung giữa Service, Servlet và JSP. */
public class PageResult<T> {
    private final List<T> items;
    private final int page;
    private final int pageSize;
    private final long totalItems;
    private final int totalPages;

    public PageResult(List<T> items, int page, int pageSize, long totalItems) {
        this.items = items == null ? Collections.emptyList() : items;
        this.page = page;
        this.pageSize = pageSize;
        this.totalItems = totalItems;
        this.totalPages = totalItems <= 0 ? 1 : (int) ((totalItems + pageSize - 1) / pageSize);
    }

    public List<T> getItems() { return items; }
    public int getPage() { return page; }
    public int getPageSize() { return pageSize; }
    public long getTotalItems() { return totalItems; }
    public int getTotalPages() { return totalPages; }
    public boolean isHasPrevious() { return page > 1; }
    public boolean isHasNext() { return page < totalPages; }
}
