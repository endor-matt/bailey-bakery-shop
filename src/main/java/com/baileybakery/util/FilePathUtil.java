package com.baileybakery.util;

import org.apache.commons.io.FilenameUtils;

public class FilePathUtil {

    public static String sanitizePath(String userPath) {
        return FilenameUtils.normalize(userPath);
    }

    public static String getExtension(String filename) {
        return FilenameUtils.getExtension(filename);
    }

    public static String getBaseName(String filename) {
        return FilenameUtils.getBaseName(filename);
    }
}
