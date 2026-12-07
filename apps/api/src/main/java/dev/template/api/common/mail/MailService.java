package dev.template.api.common.mail;

import dev.template.api.common.config.AppProperties;
import dev.template.api.common.jobs.JobDispatcher;
import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.output.StringOutput;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.stereotype.Service;

/**
 * Renders a JTE template ({@code src/main/jte/<name>.jte}) in the recipient's locale and queues the
 * delivery as a job. Email texts come from {@code mail/messages_<lang>.properties}; {0} is the app name.
 */
@Service
public class MailService {

    private final TemplateEngine templates = TemplateEngine.createPrecompiled(ContentType.Html);
    private final ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
    private final AppProperties app;
    private final JobDispatcher jobs;
    private final MailDeliveryJob deliveryJob;

    public MailService(AppProperties app, JobDispatcher jobs, MailDeliveryJob deliveryJob) {
        this.app = app;
        this.jobs = jobs;
        this.deliveryJob = deliveryJob;
        messages.setBasename("mail/messages");
        messages.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messages.setFallbackToSystemLocale(false);
    }

    /**
     * @param subjectKey message key of the subject
     * @param template template name without extension, e.g. {@code reset-password}
     * @param params template parameters (besides {@code t})
     */
    public void send(String to, String locale, String subjectKey, String template, Map<String, Object> params) {
        MailI18n t = new MailI18n(messages, Locale.forLanguageTag(locale == null ? "fr" : locale), app.name());
        Map<String, Object> model = new HashMap<>(params);
        model.put("t", t);
        StringOutput html = new StringOutput();
        templates.render(template + ".jte", model, html);
        String subject = t.get(subjectKey);
        String from = app.mail().from();
        String body = html.toString();
        jobs.enqueue(() -> deliveryJob.deliver(from, to, subject, body));
    }
}
