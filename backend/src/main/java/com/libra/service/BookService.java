package com.libra.service;

import com.libra.dto.BookRequest;
import com.libra.dto.BookResponse;
import com.libra.dto.PageResponse;
import com.libra.exception.BadRequestException;
import com.libra.exception.ResourceNotFoundException;
import com.libra.model.Book;
import com.libra.model.BookCover;
import com.libra.repository.BookCoverRepository;
import com.libra.repository.BookRepository;
import com.libra.repository.BorrowingRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;

@Service
public class BookService {

    private static final long MAX_COVER_SIZE = 5 * 1024 * 1024;
    private static final int MAX_COVER_DIMENSION = 4096;
    private static final long MAX_COVER_PIXELS = 16_000_000;

    private final BookRepository bookRepository;
    private final BorrowingRepository borrowingRepository;
    private final BookCoverRepository bookCoverRepository;

    public BookService(BookRepository bookRepository, BorrowingRepository borrowingRepository,
                       BookCoverRepository bookCoverRepository) {
        this.bookRepository = bookRepository;
        this.borrowingRepository = borrowingRepository;
        this.bookCoverRepository = bookCoverRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<BookResponse> getBooks(String search, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("title"));
        Page<Book> result = bookRepository.search(search == null ? "" : search.trim(), pageable);
        return new PageResponse<>(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public BookResponse getBook(Long id) {
        return toResponse(findBook(id));
    }

    @Transactional
    public BookResponse createBook(BookRequest req) {
        return createBook(req, null);
    }

    @Transactional
    public BookResponse createBook(BookRequest req, MultipartFile cover) {
        byte[] coverImage = processCover(cover);
        if (bookRepository.existsByIsbn(req.isbn().trim())) {
            throw new BadRequestException("A book with this ISBN already exists");
        }
        Book book = new Book();
        apply(book, req);
        book.setAvailableCopies(req.totalCopies());
        Book savedBook = bookRepository.save(book);
        if (coverImage != null) {
            saveCover(savedBook, coverImage);
        }
        return toResponse(savedBook);
    }

    @Transactional
    public BookResponse updateBook(Long id, BookRequest req) {
        return updateBook(id, req, null);
    }

    @Transactional
    public BookResponse updateBook(Long id, BookRequest req, MultipartFile cover) {
        byte[] coverImage = processCover(cover);
        Book book = findBook(id);
        if (!book.getIsbn().equals(req.isbn().trim()) && bookRepository.existsByIsbn(req.isbn().trim())) {
            throw new BadRequestException("Another book already uses this ISBN");
        }
        int borrowed = book.getTotalCopies() - book.getAvailableCopies();
        if (req.totalCopies() < borrowed) {
            throw new BadRequestException("Total copies cannot be less than the " + borrowed + " copies currently borrowed");
        }
        apply(book, req);
        book.setAvailableCopies(req.totalCopies() - borrowed);
        Book savedBook = bookRepository.save(book);
        if (coverImage != null) {
            saveCover(savedBook, coverImage);
        }
        return toResponse(savedBook);
    }

    @Transactional(readOnly = true)
    public byte[] getCover(Long bookId) {
        return bookCoverRepository.findByBook_Id(bookId)
                .map(BookCover::getImage)
                .orElseThrow(() -> new ResourceNotFoundException("Book cover not found"));
    }

    @Transactional
    public void deleteBook(Long id) {
        Book book = findBook(id);
        if (borrowingRepository.countByBookIdAndReturnDateIsNull(id) > 0) {
            throw new BadRequestException("Cannot delete a book that is currently borrowed");
        }
        // returned (old) borrowing records reference this book, so remove them first
        bookCoverRepository.deleteByBook_Id(id);
        borrowingRepository.deleteByBookId(id);
        bookRepository.delete(book);
    }

    private void saveCover(Book book, byte[] image) {
        BookCover cover = bookCoverRepository.findByBook_Id(book.getId()).orElseGet(BookCover::new);
        cover.setBook(book);
        cover.setImage(image);
        bookCoverRepository.save(cover);
    }

    private byte[] processCover(MultipartFile cover) {
        if (cover == null || cover.isEmpty()) {
            return null;
        }
        if (cover.getSize() > MAX_COVER_SIZE) {
            throw new BadRequestException("Cover image must be 5 MB or smaller");
        }
        String contentType = cover.getContentType();
        if (!"image/jpeg".equalsIgnoreCase(contentType)
                && !"image/png".equalsIgnoreCase(contentType)
                && !"image/gif".equalsIgnoreCase(contentType)) {
            throw new BadRequestException("Cover image must be a JPEG, PNG, or GIF");
        }

        try (InputStream fileInput = cover.getInputStream();
             ImageInputStream input = ImageIO.createImageInputStream(fileInput)) {
            if (input == null) {
                throw new BadRequestException("The uploaded file is not a valid image");
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new BadRequestException("The uploaded file is not a valid image");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width > MAX_COVER_DIMENSION || height > MAX_COVER_DIMENSION
                        || (long) width * height > MAX_COVER_PIXELS) {
                    throw new BadRequestException("Cover image dimensions must be 4096 by 4096 pixels or smaller");
                }
                BufferedImage image = reader.read(0);
                if (image == null) {
                    throw new BadRequestException("The uploaded file is not a valid image");
                }
                try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                    if (!ImageIO.write(image, "png", output)) {
                        throw new BadRequestException("The uploaded image format is not supported");
                    }
                    return output.toByteArray();
                }
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            throw new BadRequestException("Could not read the uploaded cover image");
        }
    }

    private Book findBook(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found with id " + id));
    }

    private void apply(Book book, BookRequest req) {
        book.setTitle(req.title().trim());
        book.setAuthor(req.author().trim());
        book.setIsbn(req.isbn().trim());
        book.setCategory(req.category() == null ? null : req.category().trim());
        book.setTotalCopies(req.totalCopies());
    }

    private BookResponse toResponse(Book b) {
        return new BookResponse(b.getId(), b.getTitle(), b.getAuthor(), b.getIsbn(), b.getCategory(),
                b.getTotalCopies(), b.getAvailableCopies());
    }
}
