package com.ordertracking.auth.config;

import com.ordertracking.auth.entity.Role;
import com.ordertracking.auth.entity.User;
import com.ordertracking.auth.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserInitializerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void createsAdminWhenConfiguredAndMissing() {
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Admin@1234")).thenReturn("hashed");

        initializer("admin@example.com", "Admin@1234").run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals(Role.ADMIN, saved.getValue().getRole());
        assertEquals("admin@example.com", saved.getValue().getEmail());
        assertEquals("hashed", saved.getValue().getPassword());
    }

    @Test
    void skipsWhenAdminAlreadyExists() {
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(true);

        initializer("admin@example.com", "Admin@1234").run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void skipsWhenCredentialsAreNotConfigured() {
        initializer("", "").run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void skipsWhenPasswordIsWeak() {
        when(userRepository.existsByEmail("admin@example.com")).thenReturn(false);

        initializer("admin@example.com", "admin").run(null);

        verify(userRepository, never()).save(any());
    }

    private AdminUserInitializer initializer(String email, String password) {
        return new AdminUserInitializer(userRepository, passwordEncoder, "Platform Admin", email, password, "9000000000");
    }
}
