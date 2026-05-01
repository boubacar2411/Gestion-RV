package com.app.facturation.service;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {
    private final JavaMailSender mailSender;

    public MailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendActivationEmail(String toEmail, String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("no-reply@facturation-multiservice.com");
        message.setTo(toEmail);
        message.setSubject("Activation de votre compte Facturation");
        message.setText("Bienvenue ! Cliquez sur le lien pour activer votre compte :\n" +
                "http://localhost:8080/activate?token=" + token);
        mailSender.send(message);
    }
}
