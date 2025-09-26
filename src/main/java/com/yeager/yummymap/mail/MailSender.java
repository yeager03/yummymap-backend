package com.yeager.yummymap.mail;

public interface MailSender {
    void sendHtml(String to, String subject, String html);
}
