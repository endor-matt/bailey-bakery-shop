package com.baileybakery.service;

import org.springframework.stereotype.Service;
import java.io.IOException;

@Service
public class BackupService {

    public void backupDatabase(String backupName) throws IOException {
        ProcessBuilder pb = new ProcessBuilder("bash", "-c",
            "pg_dump bakery_db > /backups/" + backupName + ".sql");
        pb.start();
    }
}
