package dev.template.api.common.media;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class MediaPurgeJob {

    private static final Logger log = LoggerFactory.getLogger(MediaPurgeJob.class);

    private final MediaService media;

    MediaPurgeJob(MediaService media) {
        this.media = media;
    }

    @Scheduled(cron = "${app.media.purge-cron:0 15 * * * *}", zone = "UTC")
    @SchedulerLock(name = "media-purge-pending")
    void purge() {
        int count = media.purgePending();
        if (count > 0) log.info("Purged {} pending media", count);
    }
}
