package com.indocampas.indoestate.otp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import jakarta.mail.internet.MimeMessage;

@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final ObjectProvider<JavaMailSender> senderProvider;
    private final String username;
    private final String from;
    private final boolean logCode;

    public MailService(ObjectProvider<JavaMailSender> senderProvider,
            @Value("${spring.mail.username:}") String username,
            @Value("${app.mail.from:}") String from,
            @Value("${app.otp.log-code:false}") boolean logCode) {
        this.senderProvider = senderProvider;
        this.username = username == null ? "" : username.trim();
        this.from = from == null ? "" : from.trim();
        this.logCode = logCode;
    }

    public void sendOtp(String to, String code, String heading, int ttlMinutes) {
        JavaMailSender sender = senderProvider.getIfAvailable();
        boolean configured = sender != null && !username.isEmpty();
        if (!configured) {
            if (logCode) {
                log.warn("SMTP not configured - DEV OTP for {} is {}", to, code);
                return;
            }
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Email service is not configured on the server.");
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from.isEmpty() ? username : from, "Indo Estate");
            helper.setTo(to);
            helper.setSubject(code + " is your Indo Campas verification code");
            helper.setText(
                    "Your Indo Estate verification code is " + code + ". It expires in " + ttlMinutes
                            + " minutes. If you did not request it, ignore this email.",
                    html(code, heading, ttlMinutes));
            sender.send(message);
        } catch (Exception e) {
            log.error("Could not send OTP e-mail to {}", to, e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not send the verification email. Check the address and try again.");
        }
    }

    private static String html(String code, String heading, int ttlMinutes) {
        return """
                <div style="font-family:Arial,sans-serif;max-width:480px;margin:auto;border:1px solid #dde8da;border-radius:16px;overflow:hidden">
                  <div style="background:#1e9c2f;color:#fff;padding:18px 24px;font-size:18px;font-weight:bold">Indo Campas Real Estate</div>
                  <div style="padding:24px;color:#14261a">
                    <p style="margin:0 0 8px;font-size:15px">%s</p>
                    <p style="margin:0 0 16px;font-size:13px;color:#6b7c70">Enter this code in the app. It expires in %d minutes.</p>
                    <div style="font-size:34px;letter-spacing:10px;font-weight:bold;text-align:center;background:#eaf7e8;border-radius:12px;padding:16px">%s</div>
                    <p style="margin:18px 0 0;font-size:12px;color:#6b7c70">Never share this code with anyone. If you did not request it, you can ignore this email.</p>
                  </div>
                </div>
                """
                .formatted(heading, ttlMinutes, code);
    }
}
