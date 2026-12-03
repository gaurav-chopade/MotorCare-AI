package com.motorcare.account;

import com.motorcare.model.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "password_reset_tokens", indexes = @Index(name = "idx_password_reset_expiry", columnList = "expiresAt"))
public class PasswordResetToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "user_id") private User user;
    @Column(nullable = false, unique = true, length = 64) private String tokenHash;
    @Column(nullable = false) private Instant expiresAt;
    @Column(nullable = false) private boolean used = false;
    protected PasswordResetToken() {}
    public PasswordResetToken(User user, String tokenHash, Instant expiresAt) { this.user=user; this.tokenHash=tokenHash; this.expiresAt=expiresAt; }
    public Long getId(){return id;} public User getUser(){return user;} public String getTokenHash(){return tokenHash;}
    public Instant getExpiresAt(){return expiresAt;} public boolean isUsed(){return used;} public void setUsed(boolean used){this.used=used;}
}
