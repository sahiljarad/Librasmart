package com.libra.service;

import com.libra.dto.BookRequest;
import com.libra.exception.BadRequestException;
import com.libra.model.Book;
import com.libra.model.BookCover;
import com.libra.repository.BookCoverRepository;
import com.libra.repository.BookRepository;
import com.libra.repository.BorrowingRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private BorrowingRepository borrowingRepository;

    @Mock
    private BookCoverRepository bookCoverRepository;

    @InjectMocks
    private BookService bookService;

    @Test
    void createBookStoresAllFields() {
        BookRequest request = new BookRequest(" Clean Code ", " Robert C. Martin ", "9780132350884", " Programming ", 2);
        when(bookRepository.existsByIsbn("9780132350884")).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = bookService.createBook(request);

        assertEquals("Clean Code", response.title());
        assertEquals("Robert C. Martin", response.author());
        assertEquals("9780132350884", response.isbn());
        assertEquals("Programming", response.category());
        assertEquals(2, response.totalCopies());
        assertEquals(2, response.availableCopies());
    }

    @Test
    void createBookStoresUploadedCover() throws IOException {
        BookRequest request = new BookRequest("Clean Code", "Robert C. Martin", "9780132350884", "Programming", 2);
        MockMultipartFile cover = new MockMultipartFile("cover", "cover.png", "image/png", pngImage());
        when(bookRepository.existsByIsbn(request.isbn())).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> {
            Book book = invocation.getArgument(0);
            book.setId(10L);
            return book;
        });
        when(bookCoverRepository.findByBook_Id(10L)).thenReturn(Optional.empty());

        bookService.createBook(request, cover);

        org.mockito.ArgumentCaptor<BookCover> savedCover = org.mockito.ArgumentCaptor.forClass(BookCover.class);
        verify(bookCoverRepository).save(savedCover.capture());
        assertEquals(10L, savedCover.getValue().getBook().getId());
        assertTrue(ImageIO.read(new java.io.ByteArrayInputStream(savedCover.getValue().getImage())) != null);
    }

    @Test
    void createBookRejectsUnsupportedCoverType() {
        BookRequest request = new BookRequest("Clean Code", "Robert C. Martin", "9780132350884", "Programming", 2);
        MockMultipartFile cover = new MockMultipartFile("cover", "cover.svg", "image/svg+xml", "<svg/>".getBytes());

        assertThrows(BadRequestException.class, () -> bookService.createBook(request, cover));
    }

    @Test
    void createBookRejectsOversizedCover() {
        BookRequest request = new BookRequest("Clean Code", "Robert C. Martin", "9780132350884", "Programming", 2);
        MockMultipartFile cover = new MockMultipartFile(
                "cover", "cover.png", "image/png", new byte[5 * 1024 * 1024 + 1]);

        assertThrows(BadRequestException.class, () -> bookService.createBook(request, cover));
    }

    @Test
    void updateBookRejectsFewerCopiesThanBorrowedCopies() {
        Book book = new Book();
        book.setTitle("Old title");
        book.setAuthor("Old author");
        book.setIsbn("9780134685991");
        book.setCategory("Programming");
        book.setTotalCopies(3);
        book.setAvailableCopies(1);

        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        BookRequest request = new BookRequest("Effective Java", "Joshua Bloch", "9780134685991", "Programming", 1);

        assertThrows(BadRequestException.class, () -> bookService.updateBook(10L, request));
    }

    @Test
    void deleteBookRemovesBorrowingHistoryAndBook() {
        Book book = new Book();
        book.setId(10L);

        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        when(borrowingRepository.countByBookIdAndReturnDateIsNull(10L)).thenReturn(0L);

        bookService.deleteBook(10L);

        verify(bookCoverRepository).deleteByBook_Id(10L);
        verify(borrowingRepository).deleteByBookId(10L);
        verify(bookRepository).delete(book);
    }

    private byte[] pngImage() throws IOException {
        BufferedImage image = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
