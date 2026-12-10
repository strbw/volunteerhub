package com.volunteerhub.service;

import com.volunteerhub.config.AppConfig;

import java.util.Properties;
import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

/** Gửi email. Không cấu hình SMTP_HOST = chế độ DEV: nội dung thư được in ra Console (chỉ dùng khi phát triển). */
public final class MailService {
    private MailService() { }

    public static void send(String to, String subject, String body) {
        String host = AppConfig.get("SMTP_HOST", "");
        if (host.isEmpty()) {
            System.out.println("[MAIL-DEV] To: " + to + "\n[MAIL-DEV] Subject: " + subject + "\n[MAIL-DEV]\n" + body);
            return;
        }
        final String user = AppConfig.get("SMTP_USER", "");
        final String pass = AppConfig.get("SMTP_PASSWORD", "");
        final String from = AppConfig.get("SMTP_FROM", user);
        Properties p = new Properties();
        p.put("mail.smtp.host", host);
        p.put("mail.smtp.port", AppConfig.get("SMTP_PORT", "587"));
        p.put("mail.smtp.auth", "true");
        p.put("mail.smtp.starttls.enable", "true");
        p.put("mail.smtp.connectiontimeout", "10000");
        p.put("mail.smtp.timeout", "10000");
        // gửi ở luồng riêng: người dùng không phải chờ và không đoán được email có tồn tại hay không qua thời gian phản hồi
        new Thread(() -> {
            try {
                Session s = Session.getInstance(p, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(user, pass);
                    }
                });
                MimeMessage m = new MimeMessage(s);
                m.setFrom(new InternetAddress(from));
                m.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
                m.setSubject(subject, "UTF-8");
                m.setText(body, "UTF-8");
                Transport.send(m);
            } catch (Exception e) {
                System.err.println("[MAIL] Gửi thư thất bại: " + e.getMessage());
            }
        }, "mail-sender").start();
    }
}
