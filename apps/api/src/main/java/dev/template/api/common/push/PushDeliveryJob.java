package dev.template.api.common.push;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jobrunr.jobs.annotations.Job;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Sends to every device of a user and forgets tokens Expo reports as DeviceNotRegistered. */
@Component
public class PushDeliveryJob {

    private static final Logger log = LoggerFactory.getLogger(PushDeliveryJob.class);
    private static final int BATCH = 100;

    private final PushTokenRepository tokens;
    private final ExpoPushClient expo;

    public PushDeliveryJob(PushTokenRepository tokens, ExpoPushClient expo) {
        this.tokens = tokens;
        this.expo = expo;
    }

    /** No transaction around the HTTP call: only the token cleanup writes (its own transaction). */
    @Job(name = "Push to user %0", retries = 3)
    public void deliver(UUID userId, String title, String body, Map<String, String> data) {
        List<String> targets =
                tokens.findByUserId(userId).stream().map(PushToken::getToken).toList();
        List<String> unregistered = new ArrayList<>();
        for (int i = 0; i < targets.size(); i += BATCH) {
            List<String> batch = targets.subList(i, Math.min(targets.size(), i + BATCH));
            List<ExpoPushClient.Message> messages = batch.stream()
                    .map(to -> new ExpoPushClient.Message(to, title, body, data, "default"))
                    .toList();
            List<ExpoPushClient.Ticket> tickets = expo.send(messages);
            for (int t = 0; t < tickets.size() && t < batch.size(); t++) {
                if (tickets.get(t).deviceNotRegistered()) unregistered.add(batch.get(t));
            }
        }
        if (!unregistered.isEmpty()) {
            tokens.deleteByTokenIn(unregistered);
            log.info("Removed {} unregistered push tokens", unregistered.size());
        }
    }
}
