package dev.template.api.auth;

import dev.template.api.common.config.AppProperties;
import dev.template.api.common.config.AuthProperties;
import dev.template.api.common.mail.MailService;
import dev.template.api.user.User;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Auth emails. Links point to apps/web, which deep-links back to the mobile app when needed. */
@Component
public class AuthMails {

    private final MailService mail;
    private final AppProperties app;
    private final AuthProperties auth;

    public AuthMails(MailService mail, AppProperties app, AuthProperties auth) {
        this.mail = mail;
        this.app = app;
        this.auth = auth;
    }

    public void verifyEmail(User user, String token) {
        mail.send(
                user.getEmail(),
                user.getLocale(),
                "verify.subject",
                "verify-email",
                Map.of("name", user.getName(), "link", link("/verify-email", token)));
    }

    public void resetPassword(User user, String token) {
        mail.send(
                user.getEmail(),
                user.getLocale(),
                "reset.subject",
                "reset-password",
                Map.of(
                        "name", user.getName(),
                        "link", link("/reset-password", token),
                        "minutes", auth.passwordResetTtl().toMinutes()));
    }

    public void welcome(User user) {
        mail.send(
                user.getEmail(),
                user.getLocale(),
                "welcome.subject",
                "welcome",
                Map.of("name", user.getName(), "link", app.webUrl()));
    }

    private String link(String path, String token) {
        return app.webUrl() + path + "?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
    }
}
