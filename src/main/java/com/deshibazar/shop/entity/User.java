package com.deshibazar.shop.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /** Lower case, starts with a letter, so it can never look like a phone number or an email. */
    @Column(nullable = false, unique = true, length = 40)
    private String username;

    /** Always stored in lower case. Null when the customer did not give one. */
    @Column(unique = true, length = 150)
    private String email;

    /** Null for a Google user who has not given a number yet. */
    @Column(unique = true, length = 20)
    private String phone;

    /** Null for a Google user who has not set a password. */
    @Column(length = 100)
    private String passwordHash;

    @Column(unique = true, length = 100)
    private String googleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected User() {
    }

    public User(String name, String username, String email, String phone, String passwordHash, Role role) {
        this.name = name;
        this.username = username;
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getGoogleId() { return googleId; }
    public void setGoogleId(String googleId) { this.googleId = googleId; }
    public Role getRole() { return role; }
    public Instant getCreatedAt() { return createdAt; }
}
