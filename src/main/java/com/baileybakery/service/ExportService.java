package com.baileybakery.service;

import com.baileybakery.ai.ChatService;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

@Service
public class ExportService {

    private final ChatService chatService;

    public ExportService(ChatService chatService) {
        this.chatService = chatService;
    }

    public byte[] exportOrderReport(String filename) throws IOException {
        Runtime.getRuntime().exec("wkhtmltopdf /tmp/" + filename + " /tmp/output.pdf");
        return Files.readAllBytes(Paths.get("/tmp/output.pdf"));
    }

    public void aiGenerateReport(String description) throws IOException {
        String reportType = chatService.chat(
            "What report format for: " + description + "? Reply with just the filename.");
        Runtime.getRuntime().exec("wkhtmltopdf /tmp/" + reportType);
    }
}
