package com.apimonitor.config;

import com.apimonitor.repository.MonitoredApiRepository;
import com.apimonitor.service.JobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Initializer that re-schedules all active API monitoring jobs on application startup.
 * This ensures that recurring jobs survive application restarts.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JobRunrInitializer {

    private final MonitoredApiRepository apiRepository;
    private final JobService jobService;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        log.info("Re-scheduling all active monitoring jobs...");

        apiRepository.findByActiveTrue()
                .doOnNext(api -> {
                    log.debug("Scheduling job for API: {} (id={})", api.getName(), api.getId());
                    jobService.scheduleOrUpdateJob(api);
                })
                .doOnComplete(() -> log.info("All active monitoring jobs scheduled successfully"))
                .doOnError(err -> log.error("Error scheduling monitoring jobs: {}", err.getMessage()))
                .subscribe();
    }
}
