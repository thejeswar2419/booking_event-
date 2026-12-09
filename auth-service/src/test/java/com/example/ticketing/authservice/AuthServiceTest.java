package com.example.ticketing.authservice;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private static final String SECRET = "eventdesk-super-secret-jwt-key-2026-must-be-at-least-32-bytes";

    @Test
    void registerCreatesUserWithUserRoleAndReturnsJwt() {
        var repo = mock(UserAccountRepository.class);
        when(repo.existsByUsernameIgnoreCase("alice")).thenReturn(false);
        when(repo.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> {
            UserAccount u = inv.getArgument(0);
            u.id = 10L;
            return u;
        });

        var service = new AuthService(repo, new JwtService(SECRET, 3600000), "admin", "admin@eventdesk.local", "admin123");
        var res = service.register("alice", "alice@example.com", "secret123");

        assertEquals("alice", res.username());
        assertEquals("USER", res.role());
        assertNotNull(res.token());
        assertFalse(res.token().isBlank());
    }

    @Test
    void loginRejectsWrongPassword() {
        var repo = mock(UserAccountRepository.class);
        var service = new AuthService(repo, new JwtService(SECRET, 3600000), "admin", "admin@eventdesk.local", "admin123");

        when(repo.existsByUsernameIgnoreCase("bob")).thenReturn(false);
        when(repo.existsByEmailIgnoreCase("bob@example.com")).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> {
            UserAccount u = inv.getArgument(0);
            u.id = 11L;
            when(repo.findByUsernameIgnoreCase("bob")).thenReturn(Optional.of(u));
            return u;
        });

        service.register("bob", "bob@example.com", "correct123");
        assertThrows(ResponseStatusException.class, () -> service.login("bob", "wrongpass"));
        var ok = service.login("bob", "correct123");
        assertEquals("USER", ok.role());
    }
}
