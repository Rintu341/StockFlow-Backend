package org.sujan.stockflow_backend.mail;

public record EmailMessage(String to, String subject, String text, String html) {
}