package com.example.fresh.dto;

import java.util.List;

public class TagPageDto {
    private List<TagDto> tags;
    private int currentPage;
    private long totalItems;
    private int totalPages;
    private int pageSize;

    // Constructor
    public TagPageDto(List<TagDto> tags, int currentPage, long totalItems, int totalPages, int pageSize) {
        this.tags = tags;
        this.currentPage = currentPage;
        this.totalItems = totalItems;
        this.totalPages = totalPages;
        this.pageSize = pageSize;
    }

    // Getters and Setters
    public List<TagDto> getTags() {
        return tags;
    }

    public void setTags(List<TagDto> tags) {
        this.tags = tags;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public void setCurrentPage(int currentPage) {
        this.currentPage = currentPage;
    }

    public long getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(long totalItems) {
        this.totalItems = totalItems;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public int getPageSize() {
        return pageSize;
    }

    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }
}