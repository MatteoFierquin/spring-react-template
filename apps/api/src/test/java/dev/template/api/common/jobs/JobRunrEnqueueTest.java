package dev.template.api.common.jobs;

import static org.assertj.core.api.Assertions.assertThat;

import dev.template.api.common.mail.MailDeliveryJob;
import dev.template.api.support.IntegrationTest;
import org.jobrunr.scheduling.JobScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Tests run jobs inline ({@code app.jobs.mode=sync}). This checks the real JobRunr path: the lambda
 * is analyzed and its arguments serialized into Postgres.
 */
class JobRunrEnqueueTest extends IntegrationTest {

    @Autowired
    private JobScheduler scheduler;

    @Autowired
    private MailDeliveryJob mailJob;

    @Test
    void enqueuesIntoPostgres() {
        String to = "someone@example.com";
        scheduler.enqueue(() -> mailJob.deliver("from@example.com", to, "Subject", "<p>Hi</p>"));

        String json =
                jdbc.queryForObject("select jobasjson from jobrunr_jobs order by createdat desc limit 1", String.class);
        assertThat(json).contains("MailDeliveryJob", "deliver", "someone@example.com");
        jdbc.update("delete from jobrunr_jobs");
    }
}
