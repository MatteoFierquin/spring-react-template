package dev.template.api.common.jobs;

import javax.sql.DataSource;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.jobrunr.scheduling.JobScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Background jobs (JobRunr, Postgres storage) and scheduled tasks ({@code @Scheduled} + ShedLock so a
 * task runs on one instance only). {@code app.jobs.mode=sync} runs jobs inline (tests).
 */
@Configuration
public class JobsConfig {

    private static final Logger log = LoggerFactory.getLogger(JobsConfig.class);

    @Bean
    @ConditionalOnProperty(name = "app.jobs.mode", havingValue = "jobrunr", matchIfMissing = true)
    JobDispatcher jobRunrDispatcher(JobScheduler scheduler) {
        return job -> AfterCommit.run(() -> scheduler.enqueue(job));
    }

    @Bean
    @ConditionalOnProperty(name = "app.jobs.mode", havingValue = "sync")
    JobDispatcher syncDispatcher() {
        return job -> AfterCommit.run(() -> {
            try {
                job.run();
            } catch (Exception e) {
                log.error("Synchronous job failed", e);
                throw new IllegalStateException(e);
            }
        });
    }

    @Bean
    LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(dataSource))
                .usingDbTime()
                .build());
    }

    @Configuration
    @EnableScheduling
    @EnableSchedulerLock(defaultLockAtMostFor = "PT30M")
    @ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
    static class SchedulingConfig {}
}
