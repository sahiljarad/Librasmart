package com.libra.config;

import com.libra.model.Role;
import com.libra.model.User;
import com.libra.repository.BookRepository;
import com.libra.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DataSeederTest {

    @Mock private UserRepository userRepository;
    @Mock private BookRepository bookRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @Test
    void run_doesNotCreateAnAdminWhenBootstrapCredentialsAreUnset() {
        when(bookRepository.count()).thenReturn(1L);

        new DataSeeder(userRepository, bookRepository, passwordEncoder, "", "").run();

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void runCreatesConfiguredAdminWithEncodedPassword() {
        when(bookRepository.count()).thenReturn(1L);
        when(userRepository.findByEmail("librarian@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("a-unique-password-with-12+chars")).thenReturn("encoded-password");

        new DataSeeder(userRepository, bookRepository, passwordEncoder,
                "librarian@example.com", "a-unique-password-with-12+chars").run();

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("librarian@example.com", userCaptor.getValue().getEmail());
        assertEquals(Role.ADMIN, userCaptor.getValue().getRole());
        assertEquals("encoded-password", userCaptor.getValue().getPassword());
    }

    @Test
    void runRejectsBootstrapPasswordsShorterThanTwelveCharacters() {
        DataSeeder seeder = new DataSeeder(userRepository, bookRepository, passwordEncoder,
                "librarian@example.com", "short");

        assertThrows(IllegalStateException.class, seeder::run);
        verify(userRepository, never()).save(any(User.class));
    }
}
