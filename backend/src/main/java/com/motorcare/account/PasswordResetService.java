package com.motorcare.account;

import com.motorcare.model.User;
import com.motorcare.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

@Service
public class PasswordResetService {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private final UserRepository users; private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder encoder; private final JavaMailSender mail;
    private final SecureRandom random = new SecureRandom();
    @Value("${motorcare.mail.from:no-reply@motorcare.local}") private String from;
    @Value("${motorcare.frontend.url:http://localhost:5173}") private String frontendUrl;
    public PasswordResetService(UserRepository users, PasswordResetTokenRepository tokens, PasswordEncoder encoder, JavaMailSender mail){this.users=users;this.tokens=tokens;this.encoder=encoder;this.mail=mail;}

    @Transactional
    public void request(String email) {
        tokens.deleteByExpiresAtBefore(Instant.now());
        User user=users.findByEmailIgnoreCase(email.trim()).orElse(null);
        if(user==null) return;
        tokens.deleteByUserId(user.getId());
        byte[] bytes=new byte[32]; random.nextBytes(bytes);
        String raw=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new PasswordResetToken(user, hash(raw), Instant.now().plusSeconds(900)));
        SimpleMailMessage message=new SimpleMailMessage(); message.setFrom(from); message.setTo(user.getEmail());
        message.setSubject("MotorCare AI password reset");
        message.setText("A password reset was requested for your MotorCare AI account.\n\nOpen this link within 15 minutes:\n"+frontendUrl+"/reset-password?token="+raw+"\n\nIf you did not request this, ignore this email.");
        try { mail.send(message); } catch (MailException ex) {
            // Do not expose account existence or SMTP details through the public endpoint.
            log.error("Password reset email delivery failed; check SMTP configuration", ex);
        }
    }

    @Transactional
    public boolean reset(String rawToken, String newPassword) {
        if(rawToken==null || rawToken.isBlank()) return false;
        PasswordResetToken token=tokens.findByTokenHashAndUsedFalse(hash(rawToken)).orElse(null);
        if(token==null || token.getExpiresAt().isBefore(Instant.now())) return false;
        User user=token.getUser(); user.setPassword(encoder.encode(newPassword)); users.save(user);
        token.setUsed(true); tokens.save(token); tokens.deleteByUserId(user.getId());
        return true;
    }
    private String hash(String raw){try{return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException("SHA-256 unavailable",e);}}
}
