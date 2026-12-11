package com.ims.notification.provider;

public interface EmailNotificationProvider {

    void send(
        String recipient,
        String subject,
        String body
    );
}