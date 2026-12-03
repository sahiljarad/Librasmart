package com.libra.service;

import com.libra.dto.AnalyticsResponse;
import com.libra.dto.BorrowingResponse;
import com.libra.exception.BadRequestException;
import com.libra.model.Book;
import com.libra.model.Borrowing;
import com.libra.model.Role;
import com.libra.model.User;
import com.libra.repository.BookRepository;
import com.libra.repository.BorrowingRepository;
import com.libra.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.data.domain.PageRequest;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BorrowServiceTest {

    @Mock private BorrowingRepository borrowingRepository;
    @Mock private BookRepository bookRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private BorrowService borrowService;

    private User user;
    private Book book;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setName("Demo");
        user.setEmail("demo@libra.com");
        user.setRole(Role.MEMBER);

        book = new Book();
        book.setId(10L);
        book.setTitle("Effective Java");
        book.setTotalCopies(2);
        book.setAvailableCopies(2);
    }

    @Test
    void borrow_reducesAvailableCopiesAndSetsDueDate() {
        when(userRepository.findByEmail("demo@libra.com")).thenReturn(Optional.of(user));
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        when(borrowingRepository.save(any(Borrowing.class))).thenAnswer(inv -> inv.getArgument(0));

        BorrowingResponse response = borrowService.borrow(10L, "demo@libra.com");

        assertEquals(1, book.getAvailableCopies());
        assertEquals(LocalDate.now().plusDays(14), response.dueDate());
    }

    @Test
    void borrow_failsWhenNoCopiesAvailable() {
        book.setAvailableCopies(0);
        when(userRepository.findByEmail("demo@libra.com")).thenReturn(Optional.of(user));
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));

        assertThrows(BadRequestException.class, () -> borrowService.borrow(10L, "demo@libra.com"));
    }

    @Test
    void borrow_failsWhenUserAlreadyHasTheBook() {
        when(userRepository.findByEmail("demo@libra.com")).thenReturn(Optional.of(user));
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        when(borrowingRepository.existsByUserIdAndBookIdAndReturnDateIsNull(1L, 10L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> borrowService.borrow(10L, "demo@libra.com"));
    }

    @Test
    void analytics_returnsACompleteSeriesForTheRequestedPeriod() {
        when(borrowingRepository.countByBorrowDateBetween(any(LocalDate.class), any(LocalDate.class))).thenReturn(0L);
        when(borrowingRepository.findPopularBooks(any(LocalDate.class), any(LocalDate.class), any(PageRequest.class)))
                .thenReturn(List.of());
        when(bookRepository.findCategoryInventory()).thenReturn(List.of());

        AnalyticsResponse response = borrowService.analytics(3);

        assertEquals(3, response.monthlyBorrowings().size());
        assertEquals(List.of(), response.popularBooks());
        assertEquals(List.of(), response.categoryInventory());
        verify(borrowingRepository).findPopularBooks(
                eq(LocalDate.now().withDayOfMonth(1).minusMonths(2)),
                eq(LocalDate.now().withDayOfMonth(1).plusMonths(1).minusDays(1)),
                eq(PageRequest.of(0, 5)));
    }
}
