package com.ims.renewal.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.ims.renewal.service.PolicyExpiryService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PolicyExpiryScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(PolicyExpiryScheduler.class);

    private final PolicyExpiryService policyExpiryService;

    @Scheduled(
        cron = "${ims.renewal.expiry-check-cron:0 0 1 * * *}",
        zone = "Asia/Kolkata"
    )
    public void expirePolicies() {

        int expiredCount = policyExpiryService.expirePolicies();

        log.info(
            "Policy expiry job completed. Expired policies: {}",
            expiredCount
        );
    }
}