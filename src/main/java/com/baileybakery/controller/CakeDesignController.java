package com.baileybakery.controller;

import com.baileybakery.util.SafeFileAccess;
import org.apache.commons.io.FilenameUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.File;
import java.io.IOException;
import java.util.Set;

@RestController
public class CakeDesignController {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif");

    @PostMapping("/upload-design")
    public String uploadDesign(@RequestParam MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();
        File dest = new File("/app/uploads/designs/" + filename);
        file.transferTo(dest);
        return "Design uploaded: " + filename;
    }

    @GetMapping("/designs/safe/{filename}")
    public File getDesign(@PathVariable String filename) throws IOException {
        return SafeFileAccess.getCakeDesign(filename);
    }

    public void safeUpload(MultipartFile file) {
        String ext = FilenameUtils.getExtension(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Invalid file type");
        }
        if (!file.getContentType().startsWith("image/")) {
            throw new IllegalArgumentException("Must be an image");
        }
    }
}
