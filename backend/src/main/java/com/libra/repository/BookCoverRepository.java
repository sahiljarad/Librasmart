package com.libra.repository;

import com.libra.model.BookCover;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BookCoverRepository extends JpaRepository<BookCover, Long> {
    Optional<BookCover> findByBook_Id(Long bookId);
    void deleteByBook_Id(Long bookId);
}
