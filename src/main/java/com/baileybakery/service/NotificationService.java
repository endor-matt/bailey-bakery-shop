package com.baileybakery.service;

import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import java.util.Map;

@Service
public class NotificationService {

    private final TemplateEngine templateEngine;

    public NotificationService(TemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }

    public String renderCustomMessage(String template, Map<String, Object> vars) {
        Context ctx = new Context();
        vars.forEach(ctx::setVariable);
        return templateEngine.process(template, ctx);
    }
}
