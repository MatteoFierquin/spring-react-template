package dev.template.api.support;

import com.icegreen.greenmail.util.GreenMail;
import com.icegreen.greenmail.util.GreenMailUtil;
import jakarta.mail.internet.MimeMessage;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Mailbox {

    private static final Pattern TOKEN = Pattern.compile("token=([A-Za-z0-9_\\-]+)");

    private final GreenMail greenMail;

    public Mailbox(GreenMail greenMail) {
        this.greenMail = greenMail;
    }

    public void clear() {
        try {
            greenMail.purgeEmailFromAllMailboxes();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public List<MimeMessage> to(String recipient) {
        return Arrays.stream(greenMail.getReceivedMessages())
                .filter(m -> {
                    try {
                        return Arrays.stream(m.getAllRecipients())
                                .anyMatch(a -> a.toString().equals(recipient));
                    } catch (Exception e) {
                        return false;
                    }
                })
                .toList();
    }

    public MimeMessage last(String recipient) {
        List<MimeMessage> messages = to(recipient);
        if (messages.isEmpty()) throw new AssertionError("No email sent to " + recipient);
        return messages.getLast();
    }

    public String body(MimeMessage message) {
        return GreenMailUtil.getBody(message).replace("=\r\n", "").replace("=3D", "=");
    }

    /** The {@code token=...} of the last email sent to the recipient. */
    public String lastToken(String recipient) {
        Matcher matcher = TOKEN.matcher(body(last(recipient)));
        if (!matcher.find()) throw new AssertionError("No token in the last email to " + recipient);
        return matcher.group(1);
    }
}
