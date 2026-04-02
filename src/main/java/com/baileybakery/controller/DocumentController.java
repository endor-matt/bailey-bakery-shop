package com.baileybakery.controller;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.File;

@RestController
public class DocumentController {

    @GetMapping("/designs/download")
    public ResponseEntity<Resource> download(@RequestParam String path) {
        File file = new File("/app/uploads/designs/" + path);
        return ResponseEntity.ok().body(new FileSystemResource(file));
    }
}
