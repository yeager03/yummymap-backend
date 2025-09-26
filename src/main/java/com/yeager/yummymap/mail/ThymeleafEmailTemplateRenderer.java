package com.yeager.yummymap.mail;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class ThymeleafEmailTemplateRenderer implements EmailTemplateRenderer {
    private final SpringTemplateEngine templateEngine;

    @Override
    public String render(String template, Map<String, Object> model) {
        Context context = new Context();

        model.forEach(context::setVariable);

        return templateEngine.process(template, context);
    }
}
