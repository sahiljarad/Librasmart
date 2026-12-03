package com.libra.dto;

public record StatsResponse(long totalBooks, long totalMembers, long activeBorrowings, long overdueBorrowings) {
}
