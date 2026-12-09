package com.example.ticketing.authservice;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class UserAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, unique = true, length = 64)
    public String username;

    @Column(nullable = false, unique = true, length = 120)
    public String email;

    @Column(nullable = false)
    public String passwordHash;

    @Column(nullable = false, length = 20)
    public String role;

    @Column(nullable = false)
    public Instant createdAt;

    protected UserAccount() {}
}
