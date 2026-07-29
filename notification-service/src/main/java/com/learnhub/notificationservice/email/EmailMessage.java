package com.learnhub.notificationservice.email;

public record EmailMessage(String to, String subject, String htmlBody) {
}
