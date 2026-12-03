package com.libra.dto;

import java.util.List;

public record AnalyticsResponse(
        List<MonthlyBorrowingResponse> monthlyBorrowings,
        List<PopularBookResponse> popularBooks,
        List<CategoryInventoryResponse> categoryInventory) {
}
