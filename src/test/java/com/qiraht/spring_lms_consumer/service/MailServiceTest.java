package com.qiraht.spring_lms_consumer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.qiraht.spring_lms_consumer.dto.CsvFile;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

class MailServiceTest {

    @Test
    void acceptsSingleValidAddress() {
        assertThat(MailService.parseSingleRecipient("ada@example.com").getAddress())
                .isEqualTo("ada@example.com");
    }

    @Test
    void rejectsInvalidSingleAddress() {
        assertThatThrownBy(() -> MailService.parseSingleRecipient("not-an-email"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid recipient email");
    }

    @Test
    void rejectsMultipleAddresses() {
        assertThatThrownBy(() -> MailService.parseSingleRecipient("a@example.com,b@example.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Single recipient required");
    }

    @Test
    void rejectsBlankAddress() {
        assertThatThrownBy(() -> MailService.parseSingleRecipient("  "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("required");
        assertThatThrownBy(() -> MailService.parseSingleRecipient(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("required");
    }

    @Test
    void invalidRecipientNeverReachesSmtp() throws MessagingException {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));

        MailService mailService = new MailService(mailSender);

        assertThatThrownBy(() -> mailService.sendReport(
                        "a@example.com,b@example.com", "s", "t", List.of(new CsvFile("f.csv", "x"))))
                .isInstanceOf(IllegalArgumentException.class);

        verify(mailSender, never()).send(org.mockito.ArgumentMatchers.any(MimeMessage.class));
    }
}
