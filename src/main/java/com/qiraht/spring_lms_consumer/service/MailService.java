package com.qiraht.spring_lms_consumer.service;

import com.qiraht.spring_lms_consumer.dto.CsvFile;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class MailService {

    private final JavaMailSender mailSender;

    public void sendReport(String to, String subject, String text, List<CsvFile> attachments) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(parseSingleRecipient(to));
            helper.setSubject(subject);
            helper.setText(text);
            for (CsvFile file : attachments) {
                helper.addAttachment(file.filename(), new ByteArrayResource(file.content()));
            }
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new IllegalStateException("Failed to build/send progress report email to " + to, e);
        }
    }

    static InternetAddress parseSingleRecipient(String to) {
        if (!StringUtils.hasText(to)) {
            throw new IllegalArgumentException("Recipient email is required");
        }
        InternetAddress[] parsed;
        try {
            parsed = InternetAddress.parse(to);
        } catch (AddressException e) {
            throw new IllegalArgumentException("Invalid recipient email: " + to, e);
        }
        if (parsed.length != 1) {
            throw new IllegalArgumentException("Single recipient required, found " + parsed.length);
        }
        try {
            parsed[0].validate();
        } catch (AddressException e) {
            throw new IllegalArgumentException("Invalid recipient email address: " + to, e);
        }
        return parsed[0];
    }
}
