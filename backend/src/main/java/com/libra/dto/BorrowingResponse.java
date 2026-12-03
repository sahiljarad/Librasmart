package com.libra.dto;

import java.time.LocalDate;

public record BorrowingResponse(Long id, Long bookId, String bookTitle, Long userId, String userName,
                                LocalDate borrowDate, LocalDate dueDate, LocalDate returnDate,
                                boolean overdue) {
}
