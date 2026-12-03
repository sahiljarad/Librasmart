package com.libra.controller;

import com.libra.dto.AnalyticsResponse;
import com.libra.dto.BorrowingResponse;
import com.libra.dto.StatsResponse;
import com.libra.service.BorrowService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@RestController
@RequestMapping("/api/borrow")
@Validated
public class BorrowController {

    private final BorrowService borrowService;

    public BorrowController(BorrowService borrowService) {
        this.borrowService = borrowService;
    }

    @PostMapping("/{bookId}")
    public ResponseEntity<BorrowingResponse> borrow(@PathVariable Long bookId, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(borrowService.borrow(bookId, auth.getName()));
    }

    @PostMapping("/{borrowingId}/return")
    public BorrowingResponse returnBook(@PathVariable Long borrowingId, Authentication auth) {
        return borrowService.returnBook(borrowingId, auth.getName());
    }

    @GetMapping("/my")
    public List<BorrowingResponse> my(Authentication auth) {
        return borrowService.myBorrowings(auth.getName());
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public List<BorrowingResponse> all() {
        return borrowService.allBorrowings();
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public StatsResponse stats() {
        return borrowService.stats();
    }

    @GetMapping("/analytics")
    @PreAuthorize("hasRole('ADMIN')")
    public AnalyticsResponse analytics(
            @RequestParam(defaultValue = "6") @Min(1) @Max(12) int months) {
        return borrowService.analytics(months);
    }
}
