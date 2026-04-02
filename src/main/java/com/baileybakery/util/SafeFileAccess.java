package com.baileybakery.util;

import java.io.File;
import java.io.IOException;

public class SafeFileAccess {

    public static File getCakeDesign(String filename) throws IOException {
        if (filename.contains("..") || filename.contains("/")) {
            throw new SecurityException("Invalid filename");
        }
        File base = new File("/app/uploads/designs");
        File target = new File(base, filename);
        if (!target.getCanonicalPath().startsWith(base.getCanonicalPath())) {
            throw new SecurityException("Path traversal attempt");
        }
        return target;
    }
}
