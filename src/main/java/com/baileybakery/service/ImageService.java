package com.baileybakery.service;

import org.springframework.stereotype.Service;
import java.io.IOException;

@Service
public class ImageService {

    public void resizeImage(String inputFile, String dimensions) throws IOException {
        Runtime.getRuntime().exec("convert " + inputFile + " -resize " + dimensions + " /tmp/resized.jpg");
    }

    public String getSystemInfo() throws IOException {
        ProcessBuilder pb = new ProcessBuilder("uname", "-a");
        return new String(pb.start().getInputStream().readAllBytes());
    }
}
