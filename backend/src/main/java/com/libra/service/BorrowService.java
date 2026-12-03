package com.libra.service;

import com.libra.dto.AnalyticsResponse;
import com.libra.dto.BorrowingResponse;
import com.libra.dto.MonthlyBorrowingResponse;
import com.libra.dto.StatsResponse;
import com.libra.exception.BadRequestException;
import com.libra.exception.ResourceNotFoundException;
import com.libra.model.Book;
import com.libra.model.Borrowing;
import com.libra.model.Role;
import com.libra.model.User;
import com.libra.repository.BookRepository;
import com.libra.repository.BorrowingRepository;
import com.libra.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

@Service
public class BorrowService {

    static final int LOAN_DAYS = 14;
    static final int MAX_ACTIVE_LOANS = 3;

    private final BorrowingRepository borrowingRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    public BorrowService(BorrowingRepository borrowingRepository, BookRepository bookRepository,
                         UserRepository userRepository) {
        this.borrowingRepository = borrowingRepository;
        this.bookRepository = bookRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public BorrowingResponse borrow(Long bookId, String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id " + bookId));

        if (book.getAvailableCopies() <= 0) {
            throw new BadRequestException("No copies of this book are available right now");
        }
        if (borrowingRepository.existsByUserIdAndBookIdAndReturnDateIsNull(user.getId(), bookId)) {
            throw new BadRequestException("You have already borrowed this book");
        }
        if (borrowingRepository.countByUserIdAndReturnDateIsNull(user.getId()) >= MAX_ACTIVE_LOANS) {
            throw new BadRequestException("You can borrow at most " + MAX_ACTIVE_LOANS + " books at a time");
        }

        book.setAvailableCopies(book.getAvailableCopies() - 1);

        Borrowing borrowing = new Borrowing();
        borrowing.setBook(book);
        borrowing.setUser(user);
        borrowing.setBorrowDate(LocalDate.now());
        borrowing.setDueDate(LocalDate.now().plusDays(LOAN_DAYS));
        return toResponse(borrowingRepository.save(borrowing));
    }

    @Transactional
    public BorrowingResponse returnBook(Long borrowingId, String email) {
        Borrowing borrowing = borrowingRepository.findById(borrowingId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrowing not found with id " + borrowingId));
        User caller = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        boolean isOwner = borrowing.getUser().getId().equals(caller.getId());
        if (!isOwner && caller.getRole() != Role.ADMIN) {
            throw new AccessDeniedException("Not your borrowing");
        }
        if (borrowing.getReturnDate() != null) {
            throw new BadRequestException("This book was already returned");
        }

        borrowing.setReturnDate(LocalDate.now());
        Book book = borrowing.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        return toResponse(borrowingRepository.save(borrowing));
    }

    @Transactional(readOnly = true)
    public List<BorrowingResponse> myBorrowings(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return borrowingRepository.findByUserIdOrderByBorrowDateDesc(user.getId())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<BorrowingResponse> allBorrowings() {
        return borrowingRepository.findAllByOrderByBorrowDateDesc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        return new StatsResponse(
                bookRepository.count(),
                userRepository.countByRole(Role.MEMBER),
                borrowingRepository.countByReturnDateIsNull(),
                borrowingRepository.countByReturnDateIsNullAndDueDateBefore(LocalDate.now()));
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse analytics(int months) {
        YearMonth currentMonth = YearMonth.now();
        YearMonth firstMonth = currentMonth.minusMonths(months - 1L);
        LocalDate startDate = firstMonth.atDay(1);
        LocalDate endDate = currentMonth.atEndOfMonth();

        List<MonthlyBorrowingResponse> monthlyBorrowings = new java.util.ArrayList<>();
        for (YearMonth month = firstMonth; !month.isAfter(currentMonth); month = month.plusMonths(1)) {
            monthlyBorrowings.add(new MonthlyBorrowingResponse(
                    month.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + month.getYear(),
                    borrowingRepository.countByBorrowDateBetween(month.atDay(1), month.atEndOfMonth())));
        }

        return new AnalyticsResponse(
                monthlyBorrowings,
                borrowingRepository.findPopularBooks(startDate, endDate, PageRequest.of(0, 5)),
                bookRepository.findCategoryInventory());
    }

    private BorrowingResponse toResponse(Borrowing b) {
        boolean overdue = b.getReturnDate() == null && b.getDueDate().isBefore(LocalDate.now());
        return new BorrowingResponse(b.getId(), b.getBook().getId(), b.getBook().getTitle(),
                b.getUser().getId(), b.getUser().getName(),
                b.getBorrowDate(), b.getDueDate(), b.getReturnDate(), overdue);
    }
}
