package com.libra.config;

import com.libra.model.Book;
import com.libra.model.Role;
import com.libra.model.User;
import com.libra.repository.BookRepository;
import com.libra.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Optionally provisions an initial admin and seeds sample books. */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final PasswordEncoder passwordEncoder;
    private final String bootstrapAdminEmail;
    private final String bootstrapAdminPassword;

    public DataSeeder(UserRepository userRepository, BookRepository bookRepository,
                      PasswordEncoder passwordEncoder,
                      @Value("${app.bootstrap-admin.email:}") String bootstrapAdminEmail,
                      @Value("${app.bootstrap-admin.password:}") String bootstrapAdminPassword) {
        this.userRepository = userRepository;
        this.bookRepository = bookRepository;
        this.passwordEncoder = passwordEncoder;
        this.bootstrapAdminEmail = bootstrapAdminEmail;
        this.bootstrapAdminPassword = bootstrapAdminPassword;
    }

    @Override
    public void run(String... args) {
        if (bootstrapAdminEmail.isBlank() != bootstrapAdminPassword.isBlank()) {
            throw new IllegalStateException(
                    "Set both BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD to provision an admin account");
        }
        if (!bootstrapAdminEmail.isBlank()) {
            if (bootstrapAdminPassword.length() < 12) {
                throw new IllegalStateException("BOOTSTRAP_ADMIN_PASSWORD must contain at least 12 characters");
            }
            userRepository.findByEmail(bootstrapAdminEmail).ifPresentOrElse(existing -> {
                if (existing.getRole() != Role.ADMIN) {
                    throw new IllegalStateException(
                            "The configured bootstrap admin email already belongs to a non-admin account");
                }
            }, () -> userRepository.save(newUser(
                    "Admin", bootstrapAdminEmail, bootstrapAdminPassword, Role.ADMIN)));
        } else {
            logger.warn("No bootstrap admin configured. Set BOOTSTRAP_ADMIN_EMAIL and "
                    + "BOOTSTRAP_ADMIN_PASSWORD before first startup to create an admin account.");
        }
        if (bookRepository.count() == 0) {
            bookRepository.save(newBook("Effective Java", "Joshua Bloch", "9780134685991", "Programming", 3));
            bookRepository.save(newBook("Clean Code", "Robert C. Martin", "9780132350884", "Programming", 2));
            bookRepository.save(newBook("Head First Java", "Kathy Sierra", "9781491910771", "Programming", 4));
            bookRepository.save(newBook("Spring in Action", "Craig Walls", "9781617297571", "Programming", 2));
            bookRepository.save(newBook("The Pragmatic Programmer", "Andrew Hunt", "9780135957059", "Programming", 2));
            bookRepository.save(newBook("Atomic Habits", "James Clear", "9780735211292", "Self-help", 5));
            bookRepository.save(newBook("Wings of Fire", "A. P. J. Abdul Kalam", "9788173711466", "Biography", 3));
            bookRepository.save(newBook("The Alchemist", "Paulo Coelho", "9780062315007", "Fiction", 3));
        }
    }

    private User newUser(String name, String email, String rawPassword, Role role) {
        User u = new User();
        u.setName(name);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        return u;
    }

    private Book newBook(String title, String author, String isbn, String category, int copies) {
        Book b = new Book();
        b.setTitle(title);
        b.setAuthor(author);
        b.setIsbn(isbn);
        b.setCategory(category);
        b.setTotalCopies(copies);
        b.setAvailableCopies(copies);
        return b;
    }
}
