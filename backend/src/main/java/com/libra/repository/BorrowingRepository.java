package com.libra.repository;

import com.libra.dto.PopularBookResponse;
import com.libra.model.Borrowing;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface BorrowingRepository extends JpaRepository<Borrowing, Long> {

    List<Borrowing> findByUserIdOrderByBorrowDateDesc(Long userId);

    List<Borrowing> findAllByOrderByBorrowDateDesc();

    boolean existsByUserIdAndBookIdAndReturnDateIsNull(Long userId, Long bookId);

    long countByUserIdAndReturnDateIsNull(Long userId);

    long countByBookIdAndReturnDateIsNull(Long bookId);

    void deleteByBookId(Long bookId);

    long countByReturnDateIsNull();

    long countByReturnDateIsNullAndDueDateBefore(LocalDate date);

    long countByBorrowDateBetween(LocalDate startDate, LocalDate endDate);

    @Query("SELECT new com.libra.dto.PopularBookResponse(b.book.title, count(b)) "
            + "FROM Borrowing b WHERE b.borrowDate BETWEEN :startDate AND :endDate "
            + "GROUP BY b.book.id, b.book.title ORDER BY count(b) DESC")
    List<PopularBookResponse> findPopularBooks(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            Pageable pageable);
}
