package com.example.ticketing.authservice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class AuthService {
    private final UserAccountRepository repo;
    private final JwtService jwt;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String defaultAdminUsername;
    private final String defaultAdminEmail;
    private final String defaultAdminPassword;

    public record AuthResult(String token, Long id, String username, String email, String role) {}
    public record UserSummary(Long id, String username, String email, String role, Instant createdAt) {}

    public AuthService(
            UserAccountRepository repo,
            JwtService jwt,
            @Value("${auth.admin.username:admin}") String defaultAdminUsername,
            @Value("${auth.admin.email:admin@eventdesk.local}") String defaultAdminEmail,
            @Value("${auth.admin.password:admin123}") String defaultAdminPassword) {
        this.repo = repo;
        this.jwt = jwt;
        this.defaultAdminUsername = defaultAdminUsername;
        this.defaultAdminEmail = defaultAdminEmail;
        this.defaultAdminPassword = defaultAdminPassword;
    }

    public void ensureDefaultAdmin() {
        if (repo.existsByRole("ADMIN")) {
            return;
        }
        UserAccount admin = new UserAccount();
        admin.username = defaultAdminUsername;
        admin.email = defaultAdminEmail;
        admin.passwordHash = encoder.encode(defaultAdminPassword);
        admin.role = "ADMIN";
        admin.createdAt = Instant.now();
        repo.save(admin);
    }

    public AuthResult register(String username, String email, String password) {
        String cleanUsername = username.trim();
        String cleanEmail = email.trim().toLowerCase();
        if (repo.existsByUsernameIgnoreCase(cleanUsername)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
        }
        if (repo.existsByEmailIgnoreCase(cleanEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }
        UserAccount user = new UserAccount();
        user.username = cleanUsername;
        user.email = cleanEmail;
        user.passwordHash = encoder.encode(password);
        user.role = "USER";
        user.createdAt = Instant.now();
        user = repo.save(user);
        return new AuthResult(jwt.generateToken(user), user.id, user.username, user.email, user.role);
    }

    public AuthResult login(String identifier, String password) {
        String clean = identifier.trim();
        UserAccount user = repo.findByUsernameIgnoreCase(clean)
                .or(() -> repo.findByEmailIgnoreCase(clean))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        if (!encoder.matches(password, user.passwordHash)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        return new AuthResult(jwt.generateToken(user), user.id, user.username, user.email, user.role);
    }

    public UserSummary getUser(String username) {
        UserAccount user = repo.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return new UserSummary(user.id, user.username, user.email, user.role, user.createdAt);
    }

    public List<UserSummary> listUsers() {
        return repo.findAll().stream()
                .map(u -> new UserSummary(u.id, u.username, u.email, u.role, u.createdAt))
                .toList();
    }
}
