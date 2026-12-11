package com.ims.notification.provider;

public interface SmsNotificationProvider {

    void send(
        String mobileNumber,
        String message
    );
}