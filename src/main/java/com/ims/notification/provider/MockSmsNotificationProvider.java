package com.ims.notification.provider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class MockSmsNotificationProvider
        implements SmsNotificationProvider {

    private static final Logger log =
        LoggerFactory.getLogger(
            MockSmsNotificationProvider.class
        );

    @Override
    public void send(
            String mobileNumber,
            String message) {

        String maskedNumber =
            mobileNumber == null || mobileNumber.length() < 4
                ? "****"
                : "****" + mobileNumber.substring(
                    mobileNumber.length() - 4
                );

        log.info(
            "[MOCK SMS] recipient={}, messageLength={}",
            maskedNumber,
            message == null ? 0 : message.length()
        );

        // No actual SMS gateway is called.
    }
}