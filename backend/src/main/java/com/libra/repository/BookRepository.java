package com.libra.repository;

import com.libra.dto.CategoryInventoryResponse;
import com.libra.model.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    boolean existsByIsbn(String isbn);

    @Query("SELECT b FROM Book b WHERE LOWER(b.title) LIKE LOWER(CONCAT('%', :q, '%')) "
            + "OR LOWER(b.author) LIKE LOWER(CONCAT('%', :q, '%')) "
            + "OR LOWER(b.category) LIKE LOWER(CONCAT('%', :q, '%'))")
    Page<Book> search(@Param("q") String q, Pageable pageable);

    @Query("SELECT new com.libra.dto.CategoryInventoryResponse("
            + "coalesce(nullif(trim(b.category), ''), 'Uncategorized'), count(b), "
            + "sum(b.totalCopies), sum(b.availableCopies)) "
            + "FROM Book b GROUP BY coalesce(nullif(trim(b.category), ''), 'Uncategorized') "
            + "ORDER BY count(b) DESC")
    List<CategoryInventoryResponse> findCategoryInventory();
}
