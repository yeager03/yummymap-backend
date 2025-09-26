package com.yeager.yummymap.mail;

import java.util.Map;

public interface EmailTemplateRenderer {
    String render(String template, Map<String, Object> model);
}
