package com.example.login.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    public void sendPasswordResetEmail(String toEmail, String resetLink) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Reset your Food Rescue password");
        message.setText(
                "We received a request to reset your Food Rescue account password.\n\n" +
                        "Click the link below to choose a new password. This link expires in 30 minutes:\n" +
                        resetLink + "\n\n" +
                        "If you didn't request this, you can safely ignore this email."
        );
        mailSender.send(message);
    }
}
