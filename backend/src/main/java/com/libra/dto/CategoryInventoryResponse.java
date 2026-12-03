package com.libra.dto;

public record CategoryInventoryResponse(String category, long titles, long totalCopies, long availableCopies) {
}
