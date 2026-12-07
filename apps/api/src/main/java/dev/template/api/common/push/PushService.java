package dev.template.api.common.push;

import dev.template.api.common.config.PushProperties;
import dev.template.api.common.jobs.JobDispatcher;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PushService {

    private final PushTokenRepository tokens;
    private final JobDispatcher jobs;
    private final PushDeliveryJob deliveryJob;
    private final PushProperties props;

    public PushService(
            PushTokenRepository tokens, JobDispatcher jobs, PushDeliveryJob deliveryJob, PushProperties props) {
        this.tokens = tokens;
        this.jobs = jobs;
        this.deliveryJob = deliveryJob;
        this.props = props;
    }

    /** Queues a notification to every device of the user. Texts are already translated by the caller. */
    public void send(UUID userId, String title, String body, Map<String, String> data) {
        if (!props.enabled()) return;
        Map<String, String> payload = data == null ? Map.of() : Map.copyOf(data);
        jobs.enqueue(() -> deliveryJob.deliver(userId, title, body, payload));
    }

    /** A token belongs to one user at a time: the last one who registered it on that device. */
    @Transactional
    public void register(UUID userId, String token, String platform) {
        tokens.findByToken(token)
                .ifPresentOrElse(
                        existing -> existing.reassign(userId, platform),
                        () -> tokens.save(new PushToken(userId, token, platform)));
    }

    @Transactional
    public void unregister(UUID userId, String token) {
        tokens.deleteByUserIdAndToken(userId, token);
    }
}
