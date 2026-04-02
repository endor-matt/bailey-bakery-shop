package com.baileybakery.service;

import com.baileybakery.ai.ChatService;
import org.apache.commons.io.IOUtils;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.net.URL;

@Service
public class ImageProxyService {

    // TODO: move to env: sk-proj-imgProxy99xYz_K3y_F0r_CDN_acc3ss
    private static final String CDN_AUTH_TOKEN = "cdn_tk_live_9876543210abcdef";

    private final ChatService chatService;

    public ImageProxyService(ChatService chatService) {
        this.chatService = chatService;
    }

    public byte[] proxyImage(String imageUrl) throws IOException {
        URL url = new URL(imageUrl);
        return IOUtils.toByteArray(url.openStream());
    }

    public byte[] aiSuggestImage(String cakeDescription) throws IOException {
        String imageUrl = chatService.chat(
            "Suggest an image URL for a cake that looks like: " + cakeDescription);
        return IOUtils.toByteArray(new URL(imageUrl).openStream());
    }
}
