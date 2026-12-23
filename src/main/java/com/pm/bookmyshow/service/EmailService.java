package com.pm.bookmyshow.service;

import com.pm.bookmyshow.DTO.NotificationEventDTO;
import com.pm.bookmyshow.Exceptions.MailPreparationException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final NotificationEmailTemplate template;

    @Value("${notification.mail.from:${spring.mail.username:}}")
    private String from;

    public void sendEmail(NotificationEventDTO event) {
        NotificationEmailTemplate.RenderedEmail rendered = template.render(event);
        String recipient = event.getPayload().recipientEmail().trim();

        MimeMessage mail = mailSender.createMimeMessage();
        try {
            MimeMessageHelper helper = new MimeMessageHelper(mail, true, "UTF-8");
            if (from != null && !from.isBlank()) {
                helper.setFrom(from);
            }
            helper.setTo(recipient);
            helper.setSubject(rendered.subject());
            helper.setText(rendered.text(), rendered.html());
        } catch (MessagingException ex) {
            throw new MailPreparationException("Could not prepare notification email", ex);
        }

        mailSender.send(mail);
        log.info("Email sent successfully to {}", recipient);
    }
}
