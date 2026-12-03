package com.motorcare.account;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Optional;
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken,Long> {
 Optional<PasswordResetToken> findByTokenHashAndUsedFalse(String tokenHash);
 void deleteByExpiresAtBefore(Instant now);
 void deleteByUserId(Long userId);
}
