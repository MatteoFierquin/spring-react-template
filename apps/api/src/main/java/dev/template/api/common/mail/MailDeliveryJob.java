package dev.template.api.common.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.jobrunr.jobs.annotations.Job;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/** Runs in a JobRunr worker (retried on failure). */
@Component
public class MailDeliveryJob {

    private final JavaMailSender sender;

    public MailDeliveryJob(JavaMailSender sender) {
        this.sender = sender;
    }

    @Job(name = "Send email to %1", retries = 5)
    public void deliver(String from, String to, String subject, String html) throws MessagingException {
        MimeMessage message = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
        helper.setFrom(from);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(html, true);
        sender.send(message);
    }
}
