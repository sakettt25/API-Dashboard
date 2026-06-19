package com.apimonitor.service;

import com.apimonitor.entity.MonitoredApi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jobrunr.scheduling.JobScheduler;
import org.springframework.stereotype.Service;

/**
 * Service responsible for managing JobRunr recurring jobs.
 * Each monitored API gets its own recurring job with a unique ID.
 *
 * Job ID format: "api-monitor-{apiId}" (e.g., "api-monitor-42")
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class JobService {

    private final JobScheduler jobScheduler;
    private final MonitoringService monitoringService;

    /**
     * Schedule or update a recurring job for the given API.
     * If a job with the same ID already exists, it will be replaced.
     */
    public void scheduleOrUpdateJob(MonitoredApi api) {
        String jobId = buildJobId(api.getId());
        String cronExpression = buildCronExpression(api.getIntervalMinutes());

        log.info("Scheduling recurring job '{}' with cron '{}' for API '{}'",
                jobId, cronExpression, api.getName());

        jobScheduler.scheduleRecurrently(
                jobId,
                cronExpression,
                () -> monitoringService.executeCheck(api.getId())
        );
    }

    /**
     * Delete the recurring job for the given API ID.
     */
    public void deleteJob(Long apiId) {
        String jobId = buildJobId(apiId);
        log.info("Deleting recurring job '{}'", jobId);

        try {
            jobScheduler.deleteRecurringJob(jobId);
        } catch (Exception e) {
            log.warn("Failed to delete job '{}': {}", jobId, e.getMessage());
        }
    }

    /**
     * Build a unique job ID from the API ID.
     */
    private String buildJobId(Long apiId) {
        return "api-monitor-" + apiId;
    }

    /**
     * Convert interval in minutes to a cron expression.
     * JobRunr uses standard UNIX cron format (5 fields).
     *
     * Examples:
     *   1 min  → "* * * * *"
     *   5 min  → "&#42;/5 * * * *"
     *   60 min → "0 * * * *"
     */
    private String buildCronExpression(int intervalMinutes) {
        if (intervalMinutes <= 0) {
            intervalMinutes = 5;
        }

        if (intervalMinutes >= 60) {
            int hours = intervalMinutes / 60;
            return "0 */" + hours + " * * *";
        }

        return "*/" + intervalMinutes + " * * * *";
    }
}
