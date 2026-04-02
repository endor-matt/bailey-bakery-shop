package com.baileybakery.controller;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.MalformedURLException;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
public class InvoiceController {

    @GetMapping("/invoices/{filename}")
    public ResponseEntity<Resource> getInvoice(@PathVariable String filename)
            throws MalformedURLException {
        Path path = Paths.get("/app/invoices/" + filename);
        return ResponseEntity.ok().body(new UrlResource(path.toUri()));
    }
}
