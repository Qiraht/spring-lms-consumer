package com.qiraht.spring_lms_consumer.service;

import com.qiraht.spring_lms_consumer.dto.CsvFile;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MailService {

    private final JavaMailSender mailSender;

    public void sendReport(String to, String subject, String text, List<CsvFile> attachments) {
        MimeMessage message = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(to);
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
}
