package dev.template.api.common.jobs;

import org.jobrunr.jobs.lambdas.JobLambda;

/**
 * Enqueues background work (the {@code ShouldQueue} of this template). The job is enqueued after
 * the current transaction commits, so it never runs against data that was rolled back.
 *
 * <p>Write the lambda as a call on an injected bean: {@code jobs.enqueue(() -> mailJob.deliver(to, html))}.
 * JobRunr stores the bean type, method and arguments (keep them simple and serializable).
 */
public interface JobDispatcher {

    void enqueue(JobLambda job);
}
