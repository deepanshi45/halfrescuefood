package com.example.login.service;

import com.example.login.model.Admin;
import com.example.login.model.PasswordResetToken;
import com.example.login.model.User;
import com.example.login.repository.AdminRepository;
import com.example.login.repository.PasswordResetTokenRepository;
import com.example.login.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PasswordResetService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AdminRepository adminRepository;

    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${app.password-reset.token-expiry-minutes:30}")
    private long tokenExpiryMinutes;

    /**
     * Starts the reset flow. Deliberately does NOT reveal whether the email
     * exists — the caller should always show a generic "if that account
     * exists, an email was sent" message, to avoid leaking which emails are
     * registered.
     */
    @Transactional
    public void initiateReset(String email) {
        boolean exists = userRepository.findByEmail(email).isPresent()
                || adminRepository.findByEmail(email).isPresent();

        if (!exists) {
            return; // silently no-op — caller shows a generic message either way
        }

        // Clear any previous unused tokens for this email before issuing a new one
        tokenRepository.deleteByEmail(email);

        String token = UUID.randomUUID().toString();
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .email(email)
                .token(token)
                .expiryDate(LocalDateTime.now().plusMinutes(tokenExpiryMinutes))
                .used(false)
                .build();
        tokenRepository.save(resetToken);

        String resetLink = baseUrl + "/reset-password?token=" + token;
        emailService.sendPasswordResetEmail(email, resetLink);
    }

    /**
     * Validates a token without consuming it (used to decide whether to show
     * the reset-password form or an "invalid/expired link" message).
     */
    public PasswordResetToken validateToken(String token) {
        PasswordResetToken resetToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Invalid or unrecognized reset link."));

        if (resetToken.isUsed()) {
            throw new RuntimeException("This reset link has already been used.");
        }
        if (resetToken.isExpired()) {
            throw new RuntimeException("This reset link has expired. Please request a new one.");
        }
        return resetToken;
    }

    /**
     * Validates the token, updates whichever account (User or Admin) owns
     * the token's email with a freshly BCrypt-encoded password, and marks
     * the token used so it can't be replayed.
     */
    @Transactional
    public void resetPassword(String token, String newPassword) {
        PasswordResetToken resetToken = validateToken(token);
        String email = resetToken.getEmail();
        String encodedPassword = passwordEncoder.encode(newPassword);

        var userOpt = userRepository.findByEmail(email);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            user.setPassword(encodedPassword);
            userRepository.save(user);
        } else {
            Admin admin = adminRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Account associated with this link no longer exists."));
            admin.setPassword(encodedPassword);
            adminRepository.save(admin);
        }

        resetToken.setUsed(true);
        tokenRepository.save(resetToken);
    }
}
