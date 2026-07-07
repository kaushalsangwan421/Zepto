package com.zepto.qc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point. @EnableAsync backs the thread-pool used for fan-out work
 * (nearby-store search, notification dispatch). @EnableScheduling backs the
 * WeeklyReplenishStrategy's cron-like trigger.
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class QuickCommerceApplication {
    public static void main(String[] args) {
        SpringApplication.run(QuickCommerceApplication.class, args);
    }
}
