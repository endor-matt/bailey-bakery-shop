package com.baileybakery.controller;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.MalformedURLException;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
public class InvoiceController {

    private static final Path INVOICE_DIR = Paths.get("/app/invoices").normalize();

    @GetMapping("/invoices/{filename}")
    public ResponseEntity<Resource> getInvoice(@PathVariable String filename)
            throws MalformedURLException {
        // Resolve the requested filename against the allowed base directory and
        // normalize to collapse any ".." or "." segments introduced by the caller.
        Path resolved = INVOICE_DIR.resolve(filename).normalize();

        // Enforce that the resolved path is strictly inside the invoice directory.
        // If an attacker supplies a traversal sequence (e.g. "../../etc/passwd"),
        // normalize() collapses it and startsWith() rejects the result.
        if (!resolved.startsWith(INVOICE_DIR)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        return ResponseEntity.ok().body(new UrlResource(resolved.toUri()));
    }
}
