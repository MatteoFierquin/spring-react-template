package dev.template.api.common.mail;

import java.util.Locale;
import org.springframework.context.MessageSource;

/** Passed to every JTE template as {@code t}: {@code ${t.get("reset.title")}}. */
public record MailI18n(MessageSource messages, Locale locale, String appName) {

    public String get(String key, Object... args) {
        Object[] withApp = new Object[args.length + 1];
        withApp[0] = appName;
        System.arraycopy(args, 0, withApp, 1, args.length);
        return messages.getMessage(key, withApp, key, locale);
    }

    public String lang() {
        return locale.getLanguage();
    }
}
