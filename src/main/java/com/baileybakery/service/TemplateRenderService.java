package com.baileybakery.service;

import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
public class TemplateRenderService {

    private final TemplateEngine templateEngine;

    public TemplateRenderService(TemplateEngine templateEngine) {
        this.templateEngine = templateEngine;
    }

    public String renderError(String userMessage) {
        Context context = new Context();
        context.setVariable("message", userMessage);
        return templateEngine.process("error :: " + userMessage, context);
    }

    public String renderOrderConfirmation(String orderId, String customerName) {
        Context context = new Context();
        context.setVariable("orderId", orderId);
        context.setVariable("customerName", customerName);
        return templateEngine.process("order-confirmation", context);
    }
}
