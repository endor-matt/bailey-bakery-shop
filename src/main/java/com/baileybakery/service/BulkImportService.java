package com.baileybakery.service;

import org.apache.commons.io.IOUtils;
import org.springframework.stereotype.Service;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Service
public class BulkImportService {

    public void extractZip(ZipInputStream zis) throws IOException {
        ZipEntry entry;
        while ((entry = zis.getNextEntry()) != null) {
            File file = new File("/app/imports/" + entry.getName());
            FileOutputStream fos = new FileOutputStream(file);
            IOUtils.copy(zis, fos);
            fos.close();
        }
    }
}
